"""comfyui-WYGZT · 后台 HTTP 路由（/houtai/*）

接口路径 /houtai/assets/*，响应格式与 waxa 对齐，Android APP 与 PC 相册共用。
另提供 rating / groups / fav / restore 等接口给评分、收藏、版本组、回收站使用。
"""

from __future__ import annotations

import asyncio
import json
import uuid
from typing import Any

from aiohttp import web

from . import houtai_db as db


def _q(request: web.Request) -> dict[str, str]:
    return dict(request.query)


def _int(value: Any, default: int, lo: int = 0, hi: int = 10_000) -> int:
    try:
        return max(lo, min(hi, int(value)))
    except (TypeError, ValueError):
        return default


async def query_assets(request: web.Request) -> web.Response:
    q = _q(request)
    try:
        payload = await asyncio.to_thread(
            db.query,
            offset=_int(q.get("offset"), 0),
            limit=_int(q.get("limit"), 60, 1, 200),
            folder=q.get("folder"),
            q=q.get("q", ""),
            group_id=q.get("group_id", ""),
            collapse=q.get("collapse", "1") not in {"0", "false", "False"},
            fav=q.get("fav") in {"1", "true", "True"},
            min_rating=_int(q.get("min_rating"), 0, 0, 5),
            source=q.get("source") or "output",
        )
        return web.json_response(payload, headers={"Cache-Control": "no-store"})
    except Exception as exc:  # noqa: BLE001
        return web.json_response({"error": str(exc), "assets": [], "has_more": False}, status=500)


async def asset_meta(request: web.Request) -> web.Response:
    q = _q(request)
    asset_id = (q.get("id") or "").strip()
    if not asset_id:
        return web.json_response({"error": "id_required"}, status=400)
    try:
        payload = await asyncio.to_thread(db.meta, asset_id, q.get("workflow") in {"1", "true"})
        return web.json_response(payload, headers={"Cache-Control": "no-store"})
    except Exception as exc:  # noqa: BLE001
        return web.json_response({"error": str(exc)}, status=500)


async def asset_folders(request: web.Request) -> web.Response:
    q = _q(request)
    payload = await asyncio.to_thread(db.folders, q.get("root", "output"), q.get("path", ""))
    return web.json_response(payload, headers={"Cache-Control": "no-store"})


async def asset_move(request: web.Request) -> web.Response:
    try:
        body = await request.json()
        ids = [str(x) for x in (body.get("ids") or []) if str(x).strip()]
        folder = str(body.get("folder") or "")
        if not ids:
            return web.json_response({"error": "ids_required"}, status=400)
        result = await asyncio.to_thread(db.move, ids, folder)
        return web.json_response(result)
    except Exception as exc:  # noqa: BLE001
        return web.json_response({"error": str(exc)}, status=400)


def _ids_body(body: dict[str, Any]) -> list[str]:
    return [str(x) for x in (body.get("ids") or []) if str(x).strip()]


async def asset_rating(request: web.Request) -> web.Response:
    try:
        body = await request.json()
        ids = _ids_body(body)
        if not ids:
            return web.json_response({"error": "ids_required"}, status=400)
        rating = _int(body.get("rating"), 0, 0, 5)
        changed = await asyncio.to_thread(db.set_rating, ids, rating)
        return web.json_response({"changed": changed, "rating": rating})
    except Exception as exc:  # noqa: BLE001
        return web.json_response({"error": str(exc)}, status=400)


async def asset_fav(request: web.Request) -> web.Response:
    try:
        body = await request.json()
        ids = _ids_body(body)
        if not ids:
            return web.json_response({"error": "ids_required"}, status=400)
        fav = bool(body.get("fav"))
        changed = await asyncio.to_thread(db.set_fav, ids, fav)
        return web.json_response({"changed": changed, "fav": fav})
    except Exception as exc:  # noqa: BLE001
        return web.json_response({"error": str(exc)}, status=400)


async def asset_restore(request: web.Request) -> web.Response:
    try:
        body = await request.json()
        ids = _ids_body(body)
        if not ids:
            return web.json_response({"error": "ids_required"}, status=400)
        result = await asyncio.to_thread(db.restore, ids)
        return web.json_response(result)
    except Exception as exc:  # noqa: BLE001
        return web.json_response({"error": str(exc)}, status=400)


async def group_list(request: web.Request) -> web.Response:
    groups = await asyncio.to_thread(db.list_groups)
    return web.json_response({"groups": groups})


async def group_create(request: web.Request) -> web.Response:
    """合并为一个版本组：不要求命名；封面默认第一张。"""
    try:
        body = await request.json()
    except Exception:
        body = {}
    name = str(body.get("name") or "").strip()
    ids = [str(x) for x in (body.get("ids") or []) if str(x).strip()]
    if not ids:
        return web.json_response({"error": "ids_required"}, status=400)
    cover_id = str(body.get("cover_id") or "").strip() or ids[0]
    # 合并两个已有的版本组时，把各自组内成员全部并入新组
    all_ids = await asyncio.to_thread(db.expand_group_ids, ids)
    group = await asyncio.to_thread(db.create_group, name, cover_id)
    await asyncio.to_thread(db.set_group, all_ids, group["id"], name)
    return web.json_response(group)


async def group_update(request: web.Request) -> web.Response:
    body = await request.json()
    gid = str(body.get("id") or "").strip()
    if not gid:
        return web.json_response({"error": "id_required"}, status=400)
    action = str(body.get("action") or "rename")
    if action == "delete":
        removed = await asyncio.to_thread(db.delete_group, gid)
        return web.json_response({"removed": removed})
    name = str(body.get("name") or "").strip()
    if not name:
        return web.json_response({"error": "name_required"}, status=400)
    changed = await asyncio.to_thread(db.rename_group, gid, name)
    return web.json_response({"changed": changed})


async def group_members(request: web.Request) -> web.Response:
    group_id = (request.query.get("id") or "").strip()
    if not group_id:
        return web.json_response({"error": "id_required"}, status=400)
    items = await asyncio.to_thread(db.group_members, group_id)
    return web.json_response({"assets": items, "has_more": False, "total": len(items)})


async def group_cover(request: web.Request) -> web.Response:
    """把组内某一张设为封面（相册列表只显示封面）。"""
    try:
        body = await request.json()
    except Exception:
        return web.json_response({"error": "invalid_json"}, status=400)
    gid = str(body.get("id") or "").strip()
    asset_id = str(body.get("asset_id") or "").strip()
    if not gid or not asset_id:
        return web.json_response({"error": "id_required"}, status=400)
    changed = await asyncio.to_thread(db.set_cover, gid, asset_id)
    return web.json_response({"changed": changed})


async def group_add(request: web.Request) -> web.Response:
    body = await request.json()
    gid = str(body.get("id") or "").strip()
    ids = [str(x) for x in (body.get("ids") or []) if str(x).strip()]
    groups = await asyncio.to_thread(db.list_groups)
    name = next((g["name"] for g in groups if g["id"] == gid), "")
    if not name:
        return web.json_response({"error": "group_not_found"}, status=400)
    changed = await asyncio.to_thread(db.set_group, ids, gid, name)
    return web.json_response({"changed": changed})


async def group_remove(request: web.Request) -> web.Response:
    body = await request.json()
    ids = [str(x) for x in (body.get("ids") or []) if str(x).strip()]
    changed = await asyncio.to_thread(db.detach_group, ids)
    return web.json_response({"changed": changed})


async def group_members_by_ids(request: web.Request) -> web.Response:
    body = await request.json()
    ids = [str(x) for x in (body.get("ids") or []) if str(x).strip()]
    items = await asyncio.to_thread(db.find_ids, ids)
    return web.json_response({"assets": items})


def register_routes(routes=None) -> None:
    if routes is None:
        from server import PromptServer

        instance = getattr(PromptServer, "instance", None)
        if instance is None:
            raise RuntimeError("PromptServer.instance unavailable")
        routes = getattr(instance, "routes", None)
        if routes is None:
            raise RuntimeError("PromptServer.routes unavailable")
    routes.get("/houtai/assets/query")(query_assets)
    routes.get("/houtai/assets/meta")(asset_meta)
    routes.get("/houtai/assets/folders")(asset_folders)
    routes.post("/houtai/assets/move")(asset_move)
    routes.post("/houtai/assets/rating")(asset_rating)
    routes.post("/houtai/assets/fav")(asset_fav)
    routes.post("/houtai/assets/restore")(asset_restore)
    routes.get("/houtai/groups")(group_list)
    routes.post("/houtai/groups/create")(group_create)
    routes.post("/houtai/groups/update")(group_update)
    routes.get("/houtai/groups/members")(group_members)
    routes.post("/houtai/groups/cover")(group_cover)
    routes.post("/houtai/groups/members-by-ids")(group_members_by_ids)
    routes.post("/houtai/groups/add")(group_add)
    routes.post("/houtai/groups/remove")(group_remove)
