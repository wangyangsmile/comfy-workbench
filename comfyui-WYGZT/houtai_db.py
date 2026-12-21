"""comfyui-WYGZT · 后台数据层（/houtai/* 由 houtai_server.py 暴露）

数据分两处，互不污染：
  1) ComfyUI 自带 user/comfyui.db —— 只读，取 assets / asset_contents（图片清单）
  2) 自研 user/houtai.db —— 读写，存 houtai_meta（评分/分组归属）与 houtai_groups（分组表）

完全不读 waxa 的任何表、不建 waxa 的索引。评分和照片分组不会因为 waxa 更新而失效。

对外给 houtai_server.py 提供：
    query(...)            资产分页（与 waxa 响应格式一致）
    meta(asset_id)        单条参数（PNG tEXt 解析，不依赖 PIL）
    set_group / groups_*                 照片版本组合并
    folders / move        目录树与移动
"""

from __future__ import annotations

import ast
import json
import os
import re
import sqlite3
import struct
import zlib
from datetime import datetime, timezone
from typing import Any
from urllib.parse import quote

MEDIA_EXTENSIONS = {
    ".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".avif",
    ".mp4", ".webm", ".mov", ".mkv",
}
IMAGE_EXTENSIONS = {".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".avif"}
VIDEO_EXTENSIONS = {".mp4", ".webm", ".mov", ".mkv"}
TRASH_FOLDER = "_trash"


# ---------------------------------------------------------------- DB helpers


def assets_db_path() -> str:
    from app.database.db import get_db_path

    return get_db_path()


def _roots() -> dict[str, str]:
    import folder_paths

    def norm(value: str | None) -> str:
        if not value:
            return ""
        value = os.path.abspath(value)
        return value if value.endswith(os.sep) else value + os.sep

    return {
        "output": norm(folder_paths.get_output_directory()),
        "input": norm(folder_paths.get_input_directory()),
        "temp": norm(folder_paths.get_temp_directory()),
    }


def _connect() -> sqlite3.Connection:
    """ComfyUI 自带库：只读。"""
    con = sqlite3.connect(f"file:{assets_db_path()}?mode=ro", uri=True, timeout=15)
    con.row_factory = sqlite3.Row
    return con


def _houtai_db_path() -> str:
    return os.path.join(os.path.dirname(os.path.abspath(assets_db_path())), "houtai.db")


def _own() -> sqlite3.Connection:
    """自研库：读写。首次自动建表。"""
    con = sqlite3.connect(_houtai_db_path(), timeout=15)
    con.row_factory = sqlite3.Row
    con.execute(
        """create table if not exists houtai_meta (
               asset_id text primary key,
               rating integer not null default 0,
               fav integer not null default 0,
               group_id text not null default '',
               group_name text not null default ''
           )"""
    )
    cols = {str(r["name"]) for r in con.execute("pragma table_info(houtai_meta)")}
    if "fav" not in cols:
        try:
            con.execute("alter table houtai_meta add column fav integer not null default 0")
        except sqlite3.OperationalError:
            pass
    con.execute(
        """create table if not exists houtai_groups (
               id text primary key,
               name text not null,
               cover_id text not null default '',
               created_at text not null
           )"""
    )
    con.execute(
        """create table if not exists houtai_trash (
               asset_id text primary key,
               folder text not null default '',
               trashed_at text not null
           )"""
    )
    con.commit()
    return con


def _own_meta(con: sqlite3.Connection) -> dict[str, dict[str, Any]]:
    return {
        str(r["asset_id"]): {
            "rating": int(r["rating"] or 0),
            "fav": bool(r["fav"]),
            "group_id": str(r["group_id"] or ""),
            "group_name": str(r["group_name"] or ""),
        }
        for r in con.execute("select * from houtai_meta")
    }


def _group_maps(con: sqlite3.Connection) -> tuple[dict[str, str], dict[str, str], dict[str, int]]:
    """组名 / 封面 id / 成员数。每次查询现算，避免 App 或手工改库后不一致。"""
    names: dict[str, str] = {}
    covers: dict[str, str] = {}
    for r in con.execute("select id, name, cover_id from houtai_groups"):
        gid = str(r["id"])
        names[gid] = str(r["name"] or "")
        covers[gid] = str(r["cover_id"] or "")
    counts: dict[str, int] = {}
    for r in con.execute(
        "select group_id, count(*) as c from houtai_meta where group_id != '' group by group_id"
    ):
        counts[str(r["group_id"])] = int(r["c"])
    return names, covers, counts


def _split_root(path: str) -> tuple[str, str]:
    target = os.path.abspath(path)
    for name, prefix in _roots().items():
        if not prefix:
            continue
        base = os.path.abspath(prefix)
        try:
            if os.path.commonpath([base, target]) == base:
                return name, os.path.relpath(target, base).replace("\\", "/")
        except ValueError:
            continue
    return "output", os.path.basename(path)


def _media_kind(path: str, mime: str) -> str:
    ext = os.path.splitext(path)[1].lower()
    if ext in VIDEO_EXTENSIONS or mime.startswith("video/"):
        return "video"
    return "image"


def _esc(value: str) -> str:
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")


def _rel(value: str | None) -> str:
    text = (value or "").replace("\\", "/").strip().strip("/")
    stack: list[str] = []
    for part in text.split("/"):
        if not part or part == ".":
            continue
        if part == "..":
            if stack:
                stack.pop()
            continue
        if part.lower() == TRASH_FOLDER:
            continue
        stack.append(part)
    return "/".join(stack)


def _move_rel(value: str | None) -> str:
    """移动目的地：与 _rel 不同，保留 _trash（回收站是真实存在的目标目录）。"""
    text = (value or "").replace("\\", "/").strip().strip("/")
    stack: list[str] = []
    for part in text.split("/"):
        if not part or part == ".":
            continue
        if part == "..":
            if stack:
                stack.pop()
            continue
        stack.append(part)
    return "/".join(stack)


def _item(
    row: sqlite3.Row,
    extras: dict[str, dict[str, Any]],
    names: dict[str, str],
    covers: dict[str, str],
    counts: dict[str, int],
) -> dict[str, Any]:
    source, relative = _split_root(row["path"] or "")
    subfolder, _, filename = relative.rpartition("/")
    mime = row["mime_type"] or ""
    own = extras.get(str(row["id"]), {})
    gid = str(own.get("group_id", "") or "")
    return {
        "id": row["id"],
        "name": row["name"],
        "kind": _media_kind(row["path"] or "", mime),
        "source": source,
        "filename": filename or (row["name"] or ""),
        "subfolder": subfolder,
        "mime_type": mime or None,
        "size": row["size_bytes"] or 0,
        "created_at": row["created_at"],
        "rating": int(own.get("rating", 0) or 0),
        "fav": bool(own.get("fav", False)),
        "url": "/view?filename={}&subfolder={}&type={}".format(
            quote(filename or "", safe=""), quote(subfolder or "", safe=""), quote(source or "", safe="")
        ),
        "group_id": gid,
        "group_name": names.get(gid, str(own.get("group_name", "") or "")),
        "is_cover": bool(gid) and covers.get(gid, "") == str(row["id"]),
        "group_count": counts.get(gid, 0),
        "tags": [],
        "has_metadata": bool(row["system_metadata"]),
    }


def query(
    offset: int = 0,
    limit: int = 60,
    folder: str | None = None,
    q: str = "",
    group_id: str = "",
    collapse: bool = True,
    fav: bool = False,
    min_rating: int = 0,
    source: str = "output",
) -> dict[str, Any]:
    """资产分页。

    collapse=True（相册默认）：版本组只返回封面那一张（带 group_count / is_cover），
    组内其他张从主列表隐藏；collapse=False 返回全部原始条目。
    """
    limit = max(1, min(200, limit))
    offset = max(0, offset)
    where = ["ac.is_missing = 0"]
    params: list[Any] = []

    # 相册只收图片：视频文件（mp4/webm/mov/mkv）即使躺在 output 目录里也不读取、不返回。
    ext_clauses = " or ".join(["lower(ac.path) like ?" for _ in IMAGE_EXTENSIONS])
    where.append("(" + ext_clauses + ")")
    params.extend("%" + e for e in sorted(IMAGE_EXTENSIONS))

    # v2.2.0：相册只展示 output 来源，input/temp 等其他目录一律排除（与 folder 过滤一样按绝对路径前缀截取）。
    source_name = (source or "output").strip().lower()
    source_root = _roots().get(source_name, "")
    if not source_root:
        return {"assets": [], "has_more": False, "total": 0, "has_index": False}
    where.append("substr(ac.path, 1, ?) = ?")
    params.extend([len(source_root), source_root])

    if folder:
        rel = _move_rel(folder)  # r1.4.2：保留 _trash，回收站目录才能按前缀过滤
        base = os.path.abspath(_roots().get("output", ""))
        target = os.path.abspath(os.path.join(base, *rel.split("/")))
        if rel and os.path.commonpath([base, target]) == base:
            # r1.4.2：用前缀截取而不是 LIKE——Windows 下 DB 里是反斜杠路径，
            # 且 LIKE 的 ESCAPE 会把反斜杠当转义符，导致 _trash 永远匹配不到。
            prefix = target + os.sep
            where.append("substr(ac.path, 1, ?) = ?")
            params.extend([len(prefix), prefix])

    if q:
        pat = "%" + _esc(q) + "%"
        where.append("(a.name like ? escape '\\' or ac.path like ? escape '\\')")
        params.extend([pat, pat])

    sql_where = " and ".join(where)
    con = _connect()
    own = _own()
    try:
        extras = _own_meta(own)
        names, covers, counts = _group_maps(own)
        rows = con.execute(
            f"""select a.id, a.name, a.mime_type, a.system_metadata, ac.path,
                       ac.size_bytes, ac.mtime_ns, a.created_at
                from assets a join asset_contents ac on ac.id = a.content_id
                where {sql_where}
                order by ac.mtime_ns desc, a.id asc
                limit {limit + 1} offset {offset}""",
            params,
        ).fetchall()
        items = [_item(r, extras, names, covers, counts) for r in rows]
        # 自有字段筛选在 Python 侧做（不写 ComfyUI 库，无法 SQL 过滤）
        if min_rating > 0:
            items = [i for i in items if i["rating"] >= min_rating]
        if fav:
            items = [i for i in items if i["fav"]]
        if group_id:
            items = [i for i in items if i["group_id"] == group_id]
        elif collapse and not fav and min_rating <= 0:
            # 版本组只在相册里露封面一张
            items = [i for i in items if not i["group_id"] or i["is_cover"]]
        # SQL 多取 1 行只用于判断 has_more；返回给调用方前必须截回 limit，
        # 否则 collapse=0 时会多回一条，前端按 offset += limit 翻页就会重复取到上一页最后一条。
        items = items[:limit]
        has_more = len(rows) > limit
        total = None
        if offset == 0 and not group_id and not fav and min_rating <= 0:
            total = con.execute(
                f"""select count(*) from assets a join asset_contents ac on ac.id=a.content_id
                    where {sql_where}""",
                params,
            ).fetchone()[0]
        return {
            "assets": items,
            "has_more": has_more,
            "total": total,
            "has_index": False,
        }
    finally:
        con.close()
        own.close()


def by_id(asset_id: str) -> dict[str, Any] | None:
    con, own = _connect(), _own()
    try:
        row = con.execute(
            """select a.id, a.name, a.mime_type, a.system_metadata, ac.path,
                      ac.size_bytes, ac.mtime_ns, a.created_at
               from assets a join asset_contents ac on ac.id=a.content_id where a.id=?""",
            (asset_id,),
        ).fetchone()
        if not row:
            return None
        names, covers, counts = _group_maps(own)
        return _item(row, _own_meta(own), names, covers, counts)
    finally:
        con.close()
        own.close()


def find_ids(ids: list[str]) -> list[dict[str, Any]]:
    """按 id 取资产（组内成员用），保持传入顺序。"""
    out = []
    for aid in ids:
        item = by_id(aid)
        if item:
            out.append(item)
    return out


def group_members(group_id: str) -> list[dict[str, Any]]:
    """版本组全部成员（封面排第一，其余按合并时的选择顺序）。"""
    own = _own()
    try:
        ids = [
            str(r["asset_id"])
            for r in own.execute(
                "select asset_id from houtai_meta where group_id=? order by rowid", (group_id,)
            )
        ]
        if not ids:
            return []
        extras = _own_meta(own)
        names, covers, counts = _group_maps(own)
    finally:
        own.close()
    cover = covers.get(group_id, "")
    ordered = sorted(ids, key=lambda i: (0 if i == cover else 1, ids.index(i)))
    con = _connect()
    try:
        marks = ",".join("?" for _ in ordered)
        rows = {
            str(r["id"]): r
            for r in con.execute(
                f"""select a.id, a.name, a.mime_type, a.system_metadata, ac.path,
                           ac.size_bytes, ac.mtime_ns, a.created_at
                    from assets a join asset_contents ac on ac.id=a.content_id
                    where a.id in ({marks})""",
                ordered,
            )
        }
        # 组内也只收图片：视频即使被并进过版本组，也不出现在相册的版本条/大图里。
        members = [
            _item(rows[aid], extras, names, covers, counts)
            for aid in ordered
            if aid in rows
            and _media_kind(rows[aid]["path"] or "", rows[aid]["mime_type"] or "") == "image"
        ]
        return members
    finally:
        con.close()


def _reconcile_group(con: sqlite3.Connection, gid: str) -> None:
    """版本组最少 2 张；不足 2 张自动解散，封面走了自动把第一张提为封面。"""
    if not gid:
        return
    row = con.execute("select cover_id from houtai_groups where id=?", (gid,)).fetchone()
    members = [
        str(r["asset_id"])
        for r in con.execute(
            "select asset_id from houtai_meta where group_id=? order by rowid", (gid,)
        )
    ]
    if len(members) < 2:
        for aid in members:
            con.execute(
                "update houtai_meta set group_id='', group_name='' where asset_id=?", (aid,)
            )
        con.execute("delete from houtai_groups where id=?", (gid,))
        return
    cover = str(row["cover_id"] or "") if row else ""
    if cover not in members:
        con.execute("update houtai_groups set cover_id=? where id=?", (members[0], gid))


def set_group(ids: list[str], group_id: str, group_name: str) -> int:
    con = _own()
    try:
        changed = 0
        stale: set[str] = set()
        for aid in ids:
            cur = con.execute("select group_id from houtai_meta where asset_id=?", (aid,)).fetchone()
            old = str(cur["group_id"] or "") if cur else ""
            if old and old != group_id:
                stale.add(old)
            if old == group_id:
                continue
            con.execute(
                """insert into houtai_meta(asset_id,group_id,group_name) values(?,?,?)
                   on conflict(asset_id) do update set
                     group_id=excluded.group_id, group_name=excluded.group_name""",
                (aid, group_id, group_name),
            )
            changed += 1
        for gid in stale:
            _reconcile_group(con, gid)
        _reconcile_group(con, group_id)
        con.commit()
        return changed
    finally:
        con.close()


def detach_group(ids: list[str]) -> int:
    con = _own()
    try:
        changed = 0
        touched: set[str] = set()
        for aid in ids:
            cur = con.execute("select group_id from houtai_meta where asset_id=?", (aid,)).fetchone()
            gid = str(cur["group_id"] or "") if cur else ""
            if not gid:
                continue
            con.execute(
                "update houtai_meta set group_id='', group_name='' where asset_id=?", (aid,)
            )
            touched.add(gid)
            changed += 1
        for gid in touched:
            _reconcile_group(con, gid)
        con.commit()
        return changed
    finally:
        con.close()


def list_groups() -> list[dict[str, Any]]:
    con = _own()
    try:
        _names, _covers, counts = _group_maps(con)
        return [
            {"id": str(r["id"]), "name": str(r["name"]),
             "cover_id": str(r["cover_id"] or ""),
             "count": counts.get(str(r["id"]), 0),
             "created_at": str(r["created_at"])}
            for r in con.execute("select * from houtai_groups order by created_at desc")
        ]
    finally:
        con.close()


def expand_group_ids(ids: list[str]) -> list[str]:
    """合并版本组时展开选择：选中项若属于版本组，把该组全部成员一并纳入。"""
    con = _own()
    try:
        out: list[str] = []
        seen: set[str] = set()
        groups_done: set[str] = set()
        for aid in ids:
            if aid in seen:
                continue
            seen.add(aid)
            out.append(aid)
            row = con.execute(
                "select group_id from houtai_meta where asset_id=?", (aid,)
            ).fetchone()
            gid = str(row["group_id"] or "") if row else ""
            if not gid or gid in groups_done:
                continue
            groups_done.add(gid)
            for r in con.execute(
                "select asset_id from houtai_meta where group_id=? order by rowid", (gid,)
            ):
                mid = str(r["asset_id"])
                if mid not in seen:
                    seen.add(mid)
                    out.append(mid)
        return out
    finally:
        con.close()


def create_group(name: str, cover_id: str = "") -> dict[str, Any]:
    import datetime
    import uuid

    gid = uuid.uuid4().hex
    con = _own()
    try:
        con.execute(
            "insert into houtai_groups(id,name,cover_id,created_at) values(?,?,?,?)",
            (gid, (name or "").strip(), cover_id, datetime.datetime.now().isoformat(sep=" ")),
        )
        con.commit()
    finally:
        con.close()
    return {"id": gid, "name": (name or "").strip(), "cover_id": cover_id}


def set_cover(group_id: str, asset_id: str) -> int:
    con = _own()
    try:
        belongs = con.execute(
            "select 1 from houtai_meta where asset_id=? and group_id=?", (asset_id, group_id)
        ).fetchone()
        if not belongs:
            return 0
        con.execute("update houtai_groups set cover_id=? where id=?", (asset_id, group_id))
        con.commit()
        return 1
    finally:
        con.close()


def rename_group(gid: str, name: str) -> int:
    con = _own()
    try:
        cur = con.execute("update houtai_groups set name=? where id=?", (name.strip(), gid))
        con.execute("update houtai_meta set group_name=? where group_id=?", (name.strip(), gid))
        con.commit()
        return max(0, cur.rowcount)
    finally:
        con.close()


def delete_group(gid: str) -> int:
    con = _own()
    try:
        count = con.execute("select count(*) from houtai_meta where group_id=?", (gid,)).fetchone()[0]
        con.execute("update houtai_meta set group_id='', group_name='' where group_id=?", (gid,))
        con.execute("delete from houtai_groups where id=?", (gid,))
        con.commit()
        return int(count)
    finally:
        con.close()


def move(ids: list[str], folder: str) -> dict[str, Any]:
    """移动文件（回收站 / 回到原目录），只动 output 根下的文件。"""
    con = sqlite3.connect(assets_db_path(), timeout=15)
    con.row_factory = sqlite3.Row
    moved, failed, errors = 0, 0, []
    moved_ids: list[str] = []
    orig_rel: dict[str, str] = {}
    try:
        marks = ",".join("?" for _ in ids) if ids else "''"
        paths = {
            str(r["id"]): str(r["path"])
            for r in con.execute(
                f"""select a.id, ac.path from assets a join asset_contents ac on ac.id=a.content_id
                    where a.id in ({marks})""",
                ids,
            )
        } if ids else {}
        base = os.path.abspath(_roots().get("output", ""))
        rel = _move_rel(folder)
        into_trash = rel.split("/")[0].lower() == TRASH_FOLDER if rel else False
        dest_dir = os.path.abspath(os.path.join(base, *rel.split("/"))) if rel else base
        if os.path.commonpath([base, dest_dir]) != base:
            return {"moved": 0, "failed": len(ids), "errors": [{"error": "invalid_folder"}]}
        os.makedirs(dest_dir, exist_ok=True)
        for aid in ids:
            src = paths.get(aid)
            if not src or not os.path.isfile(src):
                failed += 1
                continue
            try:
                orig_rel[aid] = os.path.relpath(src, base).replace("\\", "/")
            except ValueError:
                orig_rel[aid] = os.path.basename(src)
            try:
                dest = os.path.join(dest_dir, os.path.basename(src))
                if os.path.abspath(dest) == os.path.abspath(src):
                    moved += 1
                    moved_ids.append(aid)
                    continue
                counter = 1
                stem, ext = os.path.splitext(os.path.basename(src))
                while os.path.exists(dest):
                    dest = os.path.join(dest_dir, f"{stem}-{counter}{ext}")
                    counter += 1
                os.replace(src, dest)
                con.execute(
                    "update asset_contents set path=?, mtime_ns=? where id=(select content_id from assets where id=?)",
                    (dest, os.stat(dest).st_mtime_ns, aid),
                )
                moved += 1
                moved_ids.append(aid)
            except OSError as exc:
                failed += 1
                errors.append({"id": aid, "error": str(exc)})
        con.commit()
        if moved_ids:
            _record_trash(moved_ids, orig_rel, into_trash)
        if into_trash and moved_ids:
            _trash_cleanup(moved_ids)
        return {"moved": moved, "failed": failed, "errors": errors}
    finally:
        con.close()


def _record_trash(ids: list[str], orig_rel: dict[str, str], into_trash: bool) -> None:
    """移入回收站记下原目录；离开回收站清掉记录。"""
    own = _own()
    try:
        now = datetime.now(timezone.utc).isoformat(timespec="seconds")
        for aid in ids:
            rel = orig_rel.get(aid, "")
            parts = [p for p in rel.split("/") if p]
            was_in_trash = len(parts) > 1 and parts[0].lower() == TRASH_FOLDER
            if into_trash and not was_in_trash:
                folder = "/".join(parts[:-1])
                own.execute(
                    "insert or replace into houtai_trash(asset_id, folder, trashed_at) values (?,?,?)",
                    (aid, folder, now),
                )
            elif not into_trash and was_in_trash:
                own.execute("delete from houtai_trash where asset_id=?", (aid,))
        own.commit()
    finally:
        own.close()


def set_rating(ids: list[str], rating: int) -> int:
    rating = max(0, min(5, int(rating)))
    own = _own()
    try:
        changed = 0
        for aid in ids:
            own.execute(
                """insert into houtai_meta(asset_id, rating) values (?, ?)
                   on conflict(asset_id) do update set rating=excluded.rating""",
                (str(aid), rating),
            )
            changed += 1
        own.commit()
        return changed
    finally:
        own.close()


def set_fav(ids: list[str], fav: bool) -> int:
    own = _own()
    try:
        changed = 0
        for aid in ids:
            own.execute(
                """insert into houtai_meta(asset_id, fav) values (?, ?)
                   on conflict(asset_id) do update set fav=excluded.fav""",
                (str(aid), 1 if fav else 0),
            )
            changed += 1
        own.commit()
        return changed
    finally:
        own.close()


def restore(ids: list[str]) -> dict[str, Any]:
    """回收站条目回到进回收站前的目录。"""
    own = _own()
    try:
        folders_by_id: dict[str, list[str]] = {}
        for aid in ids:
            row = own.execute("select folder from houtai_trash where asset_id=?", (str(aid),)).fetchone()
            target = str(row["folder"] or "") if row else ""
            folders_by_id.setdefault(target, []).append(str(aid))
    finally:
        own.close()
    moved = failed = 0
    errors: list[dict[str, Any]] = []
    for folder, group_ids in folders_by_id.items():
        res = move(group_ids, folder)
        moved += int(res.get("moved", 0))
        failed += int(res.get("failed", 0))
        errors.extend(res.get("errors") or [])
    return {"moved": moved, "failed": failed, "errors": errors}


def _trash_cleanup(ids: list[str]) -> None:
    """移入待删除的图从版本组摘掉；组不足 2 张解散，封面走了自动补位。"""
    con = _own()
    try:
        touched: set[str] = set()
        for aid in ids:
            row = con.execute("select group_id from houtai_meta where asset_id=?", (aid,)).fetchone()
            gid = str(row["group_id"] or "") if row else ""
            if not gid:
                continue
            con.execute(
                "update houtai_meta set group_id='', group_name='' where asset_id=?", (aid,)
            )
            touched.add(gid)
        for gid in touched:
            _reconcile_group(con, gid)
        con.commit()
    finally:
        con.close()


def folders(root: str = "output", path: str = "") -> dict[str, Any]:
    roots = _roots()
    name = (root or "output").strip().lower()
    if name not in roots:
        return {"root": name, "path": path, "parent": "", "files": 0, "folders": [], "error": "unknown_root"}
    base = os.path.abspath(roots[name])
    rel = _rel(path)
    target = os.path.abspath(os.path.join(base, *rel.split("/")))
    if os.path.commonpath([base, target]) != base:
        return {"root": name, "path": rel, "parent": "", "files": 0, "folders": [], "error": "outside_root"}
    items: list[dict[str, Any]] = []
    direct = 0
    try:
        with os.scandir(target) as it:
            for entry in it:
                try:
                    if entry.is_dir():
                        if entry.name.startswith("."):
                            continue
                        child = f"{rel}/{entry.name}".strip("/")
                        children = files_inside = 0
                        with os.scandir(entry.path) as inner:
                            for sub in inner:
                                if sub.is_dir():
                                    children += 1
                                elif os.path.splitext(sub.name)[1].lower() in IMAGE_EXTENSIONS:
                                    files_inside += 1
                        items.append({"name": entry.name, "path": child,
                                      "files": files_inside, "has_children": children > 0})
                    elif os.path.splitext(entry.name)[1].lower() in IMAGE_EXTENSIONS:
                        direct += 1
                except OSError:
                    continue
    except OSError:
        return {"root": name, "path": rel, "parent": "", "files": 0, "folders": [], "error": "not_found"}
    items.sort(key=lambda x: x["name"].lower())
    return {"root": name, "path": rel, "parent": rel.rpartition("/")[0],
            "files": direct, "folders": items}


# --------------------------------------------------------------- PNG 参数解析

PNG_SIG = b"\x89PNG\r\n\x1a\n"


def _decode(raw: bytes) -> str:
    for enc in ("utf-8", "gb18030", "latin-1"):
        try:
            return raw.decode(enc)
        except UnicodeDecodeError:
            continue
    return ""


def _png_texts(path: str) -> dict[str, str]:
    if not path.lower().endswith(".png"):
        return {}
    with open(path, "rb") as fh:
        data = fh.read()
    if not data.startswith(PNG_SIG):
        return {}
    out: dict[str, str] = {}
    i = 8
    n = len(data)
    while i + 12 <= n:
        ln = struct.unpack(">I", data[i:i + 4])[0]
        typ = data[i + 4:i + 8]
        body = data[i + 8:i + 8 + ln]
        i += 12 + ln
        if typ == b"IEND":
            break
        try:
            if typ == b"tEXt":
                key, _, value = body.partition(b"\x00")
                out[key.decode("latin-1")] = _decode(value)
            elif typ == b"zTXt":
                key, _, rest = body.partition(b"\x00")
                out[key.decode("latin-1")] = _decode(zlib.decompress(rest[1:]))
            elif typ == b"iTXt":
                key, _, rest = body.partition(b"\x00")
                flag = rest[0] if rest else 0
                rest = rest[2:]
                _, _, rest = rest.partition(b"\x00")
                _, _, text = rest.partition(b"\x00")
                out[key.decode("latin-1")] = _decode(zlib.decompress(text) if flag else text)
        except Exception:
            continue
    return out


_LORA_TAG_RE = re.compile(r"<lora:[^>]*>", re.IGNORECASE)


def _as_link(value: Any) -> str | None:
    """ComfyUI prompt 图里的连线：["节点id", 输出槽位]。"""
    if isinstance(value, (list, tuple)) and len(value) == 2:
        head, tail = value
        if isinstance(tail, int) and not isinstance(tail, bool):
            if isinstance(head, str):
                return head
            if isinstance(head, int) and not isinstance(head, bool):
                return str(head)
    return None


def _to_float(value: Any) -> float | None:
    if isinstance(value, bool):
        return None
    if isinstance(value, (int, float)):
        return float(value)
    if isinstance(value, str):
        try:
            return float(value.strip())
        except ValueError:
            return None
    return None


def _clean_prompt(text: str) -> str:
    """去掉 LoRA 注入标签（<lora:name:1.0>）与拼接残余的分隔符，保留段落结构。"""
    if not text:
        return ""
    t = _LORA_TAG_RE.sub("", text).replace("\r\n", "\n").replace("\r", "\n")
    lines = [ln.strip().strip(",，").strip() for ln in t.split("\n")]
    lines = [ln for ln in lines if ln]
    out = "\n".join(lines)
    out = re.sub(r"[ \t]{2,}", " ", out)
    return out.strip()


class _PromptGraph:
    """API 格式 prompt 图（PNG tEXt「prompt」）。支持节点连线、文本拼接与条件透传。"""

    def __init__(self, graph: dict[str, Any]):
        self.nodes: dict[str, dict[str, Any]] = {}
        for k, v in graph.items():
            if isinstance(v, dict):
                self.nodes[str(k)] = v

    def ordered_ids(self) -> list[str]:
        return sorted(self.nodes, key=lambda x: (0, int(x)) if x.isdigit() else (1, x))

    def _text_from(self, value: Any, seen: frozenset[str], depth: int) -> str:
        if isinstance(value, str):
            return value.strip()
        nid = _as_link(value)
        if not nid:
            return ""
        return self.node_text(nid, seen, depth)

    def node_text(self, nid: str, seen: frozenset[str] = frozenset(), depth: int = 0) -> str:
        if depth > 32 or nid in seen:
            return ""
        node = self.nodes.get(nid)
        if not node:
            return ""
        seen = seen | {nid}
        ins = node.get("inputs") or {}
        if not isinstance(ins, dict):
            return ""
        # 文本拼接节点（Text Concatenate / StringConcatenate …）
        if "text_a" in ins or "text_b" in ins:
            a = self._text_from(ins.get("text_a"), seen, depth + 1)
            b = self._text_from(ins.get("text_b"), seen, depth + 1)
            delim = ins.get("delimiter")
            if not isinstance(delim, str):
                delim = " "
            return delim.join(p for p in (a, b) if p)
        # SDXL 双文本编码
        if "text_g" in ins or "text_l" in ins:
            parts = []
            for key in ("text_g", "text_l"):
                if key in ins:
                    v = self._text_from(ins[key], seen, depth + 1)
                    if v and v not in parts:
                        parts.append(v)
            if parts:
                return "\n".join(parts)
        for key in ("text", "string", "prompt"):
            if key not in ins:
                continue
            val = ins[key]
            if isinstance(val, str):
                if val.strip():
                    return val.strip()
            else:
                sub = self._text_from(val, seen, depth + 1)
                if sub:
                    return sub
        # 条件透传节点（ControlNetApply / ConditioningZeroOut / Combine …）
        parts = []
        for key in ("conditioning", "conditioning_0", "conditioning_1", "conditioning_2",
                    "conditioning_to", "conditioning_from", "conditioning_to_0", "conditioning_to_1",
                    "positive", "negative"):
            if key not in ins:
                continue
            sub = self._text_from(ins[key], seen, depth + 1)
            if sub and sub not in parts:
                parts.append(sub)
        return "\n".join(parts)


def _find_sampler(g: _PromptGraph) -> dict[str, Any] | None:
    candidates: list[tuple[str, dict[str, Any]]] = []
    for nid in g.ordered_ids():
        node = g.nodes[nid]
        ins = node.get("inputs") or {}
        if not isinstance(ins, dict):
            continue
        if "positive" in ins and "negative" in ins and any(
            k in ins for k in ("seed", "noise_seed", "steps")
        ):
            candidates.append((nid, node))
    return candidates[0][1] if candidates else None


def _find_size(g: _PromptGraph, value: Any, depth: int = 0) -> tuple[int, int] | None:
    if depth > 8:
        return None
    nid = _as_link(value)
    if not nid:
        return None
    node = g.nodes.get(nid)
    if not node:
        return None
    ins = node.get("inputs") or {}
    w, h = ins.get("width"), ins.get("height")
    if isinstance(w, (int, float)) and isinstance(h, (int, float)):
        return int(w), int(h)
    for key in ("samples", "latent_image", "latent", "image"):
        if key in ins:
            found = _find_size(g, ins[key], depth + 1)
            if found:
                return found
    return None


def _extract_params(g: _PromptGraph, sampler: dict[str, Any]) -> dict[str, Any]:
    params: dict[str, Any] = {}
    ins = sampler.get("inputs") or {}
    seed_val = ins.get("seed", ins.get("noise_seed"))
    seed_num = _to_float(seed_val)
    if seed_num is not None:
        params["seed"] = int(seed_num)
    steps = _to_float(ins.get("steps"))
    if steps is not None:
        params["steps"] = int(steps)
    for key in ("cfg", "denoise"):
        v = _to_float(ins.get(key))
        if v is not None:
            params[key] = v
    for key in ("sampler_name", "scheduler"):
        v = ins.get(key)
        if isinstance(v, str) and v.strip():
            params[key] = v.strip()
    for holder in (ins.get("latent_image"), ins.get("latent")):
        wh = _find_size(g, holder)
        if wh:
            params["width"], params["height"] = wh
            break
    if "width" not in params or "height" not in params:
        for nid in g.ordered_ids():
            ni = g.nodes[nid].get("inputs") or {}
            w, h = ni.get("width"), ni.get("height")
            if isinstance(w, (int, float)) and isinstance(h, (int, float)):
                params.setdefault("width", int(w))
                params.setdefault("height", int(h))
                break
    return params


def _parse_lora_entries(raw: Any) -> list[dict[str, Any]]:
    """LoraManager 的 loras 输入：list、Python 字面量字符串或 JSON 字符串。"""
    if isinstance(raw, list):
        return [e for e in raw if isinstance(e, dict)]
    if not isinstance(raw, str) or not raw.strip():
        return []
    text = raw.strip()
    data: Any = None
    try:
        data = json.loads(text)
    except Exception:
        try:
            data = ast.literal_eval(text)
        except Exception:
            data = None
    if isinstance(data, list):
        return [e for e in data if isinstance(e, dict)]
    if isinstance(data, dict):
        return [v for v in data.values() if isinstance(v, dict)]
    return []


def _truthy(value: Any) -> bool:
    if isinstance(value, bool):
        return value
    if isinstance(value, (int, float)):
        return value != 0
    if isinstance(value, str):
        return value.strip().lower() not in {"false", "0", "no", "off", ""}
    return True


CHECKPOINT_KEYS = ("ckpt_name", "unet_name", "model_name", "gguf_name", "diffusion_model", "model_path")
BAD_BASE_WORDS = ("clip", "vae", "lora", "controlnet", "upscale", "style", "ipadapter", "taesd", "gligen")


def _extract_resources(g: _PromptGraph) -> tuple[list[dict[str, Any]], list[dict[str, Any]]]:
    checkpoints: list[dict[str, Any]] = []
    loras: list[dict[str, Any]] = []
    seen_ckpt: set[str] = set()
    seen_lora: set[str] = set()

    def norm(name: str) -> str:
        return name.strip().replace("\\", "/")

    def add_lora(name: Any, weight: float | None) -> None:
        if not isinstance(name, str):
            return
        n = norm(name)
        if not n or n.lower() in {"none", "null"}:
            return
        key = n.lower()
        if key in seen_lora:
            return
        seen_lora.add(key)
        loras.append({"type": "lora", "name": n, "weight": weight})

    def add_ckpt(name: Any) -> None:
        if not isinstance(name, str):
            return
        n = norm(name)
        if not n or n.lower() in {"none", "null"}:
            return
        key = n.lower()
        if key in seen_ckpt:
            return
        seen_ckpt.add(key)
        checkpoints.append({"type": "checkpoint", "name": n, "weight": None})

    for nid in g.ordered_ids():
        node = g.nodes[nid]
        cls = str(node.get("class_type", "")).strip()
        low = cls.lower()
        ins = node.get("inputs") or {}
        if not isinstance(ins, dict):
            continue

        # —— LoRA 节点（LoraLoader / LoraLoaderModelOnly / LoraManager / rgthree …）——
        if "lora" in low or "loramanager" in low:
            if "loras" in ins:
                for e in _parse_lora_entries(ins.get("loras")):
                    if not _truthy(e.get("active", e.get("enabled", e.get("on", True)))):
                        continue
                    name = e.get("name") or e.get("lora_name") or e.get("lora")
                    weight = None
                    for wk in ("strength", "strength_model", "weight", "model_strength", "lora_strength"):
                        if wk in e:
                            weight = _to_float(e.get(wk))
                            if weight is not None:
                                break
                    add_lora(name, weight)
            if isinstance(ins.get("lora_name"), str) and ins["lora_name"].strip():
                weight = _to_float(ins.get("strength_model"))
                if weight is None:
                    weight = _to_float(ins.get("strength"))
                add_lora(ins["lora_name"], weight)
            # rgthree Power Lora Loader：inputs.lora_1 = {on, lora, strength}
            for val in ins.values():
                if isinstance(val, dict) and ("lora" in val or "name" in val) and (
                    "strength" in val or "on" in val
                ):
                    if not _truthy(val.get("on", val.get("active", True))):
                        continue
                    add_lora(val.get("lora") or val.get("name"), _to_float(val.get("strength", val.get("strength_model"))))
            # 兜底：text 里的 <lora:name:weight> 标签
            text = ins.get("text")
            if isinstance(text, str) and "<lora:" in text:
                for m in re.finditer(r"<lora:([^:>]+)(?::([^>]*))?>", text, re.IGNORECASE):
                    add_lora(m.group(1), _to_float(m.group(2)) if m.group(2) else None)
            continue

        # —— 基座模型（CheckpointLoaderSimple / UNETLoader / GGUF …）——
        if any(bad in low for bad in BAD_BASE_WORDS):
            continue
        if "loader" in low or "unet" in low or "checkpoint" in low or "diffusion" in low:
            for key in CHECKPOINT_KEYS:
                val = ins.get(key)
                if isinstance(val, str) and val.strip():
                    add_ckpt(val)
                    break
    return checkpoints, loras


def meta(asset_id: str, workflow: bool = False) -> dict[str, Any]:
    result: dict[str, Any] = {
        "id": asset_id, "prompt": None, "negative_prompt": None,
        "title": "", "resources": [], "params": {}, "has_workflow": False,
    }
    con = _connect()
    try:
        row = con.execute(
            "select ac.path from assets a join asset_contents ac on ac.id=a.content_id where a.id=?",
            (asset_id,),
        ).fetchone()
    finally:
        con.close()
    if not row:
        return result
    path = str(row["path"])
    result["title"] = os.path.splitext(os.path.basename(path))[0]
    texts = _png_texts(path)
    raw = texts.get("prompt", "")
    graph = None
    if raw:
        try:
            graph = json.loads(raw)
        except ValueError:
            graph = None
    if not isinstance(graph, dict) or not graph:
        return result

    result["has_workflow"] = True
    g = _PromptGraph(graph)
    sampler = _find_sampler(g)
    if sampler is not None:
        ins = sampler.get("inputs") or {}
        pos = _clean_prompt(g.node_text(_as_link(ins.get("positive")) or ""))
        neg = _clean_prompt(g.node_text(_as_link(ins.get("negative")) or ""))
        if pos:
            result["prompt"] = pos
        if neg and neg != pos:
            result["negative_prompt"] = neg
        result["params"] = _extract_params(g, sampler)
    else:
        # 没有标准 KSampler（SamplerCustom 等）：退回扫描文本编码节点
        positives: list[str] = []
        for nid in g.ordered_ids():
            node = g.nodes[nid]
            cls = str(node.get("class_type", ""))
            if "TextEncode" not in cls and "CLIPTextEncode" not in cls:
                continue
            text = _clean_prompt(g.node_text(nid))
            if text and text not in positives:
                positives.append(text)
        if positives:
            result["prompt"] = "\n".join(positives)
        params: dict[str, Any] = {}
        for nid in g.ordered_ids():
            inputs = g.nodes[nid].get("inputs") or {}
            if not isinstance(inputs, dict):
                continue
            for key in ("seed", "noise_seed", "steps", "cfg", "sampler_name",
                        "scheduler", "width", "height", "denoise"):
                if key in inputs and isinstance(inputs[key], (int, float, str)) and not isinstance(inputs[key], bool):
                    params[key] = inputs[key]
        result["params"] = params

    checkpoints, loras = _extract_resources(g)
    result["resources"] = checkpoints + loras
    if workflow:
        result["workflow"] = texts.get("workflow")
    return result
