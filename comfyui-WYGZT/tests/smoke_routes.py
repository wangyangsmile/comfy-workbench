"""comfyui-WYGZT 路由冒烟测试（不改线上状态）。

用法（任意目录）:
    D:\\AI\\ComfyUI_portable_TE_v260619\\python_embeded\\python.exe tests\\smoke_routes.py

做的事：
  1. 在进程内用 aiohttp 起一个临时测试服务（随机空闲端口），不启动/不重启真实 ComfyUI；
  2. 用 importlib 按包加载本插件源码，手动调用 register_houtai_routes / register_gallery_routes；
  3. 把 ComfyUI 的 user/comfyui.db 与 user/houtai.db 复制到临时目录后作为数据源，
     所有数据库读写只落在副本上；
  4. 只做只读请求 + 缺参校验（不调用任何会改数据的 POST）。

环境变量 COMFYUI_ROOT 可覆盖 ComfyUI 根目录（默认 D:\\AI\\ComfyUI_portable_TE_v260619\\ComfyUI）。
"""
from __future__ import annotations

import asyncio
import importlib.util
import os
import shutil
import sys
import tempfile
import types
from pathlib import Path

PLUGIN_DIR = Path(__file__).resolve().parents[1]
COMFY_ROOT = Path(os.environ.get("COMFYUI_ROOT", r"D:\AI\ComfyUI_portable_TE_v260619\ComfyUI"))
EXPECTED_ROUTES = 18  # 15 houtai + 3 gallery


def install_comfy_stubs(db_path: str) -> None:
    """模拟 ComfyUI 的 folder_paths 与 app.database.db（指向临时副本）。"""
    fp = types.ModuleType("folder_paths")
    fp.get_output_directory = lambda: str(COMFY_ROOT / "output")
    fp.get_input_directory = lambda: str(COMFY_ROOT / "input")
    fp.get_temp_directory = lambda: str(COMFY_ROOT / "temp")
    sys.modules["folder_paths"] = fp

    app_mod = types.ModuleType("app")
    app_mod.__path__ = []  # type: ignore[attr-defined]
    database = types.ModuleType("app.database")
    database.__path__ = []  # type: ignore[attr-defined]
    dbm = types.ModuleType("app.database.db")
    dbm.get_db_path = lambda: db_path  # type: ignore[attr-defined]
    app_mod.database = database  # type: ignore[attr-defined]
    database.db = dbm  # type: ignore[attr-defined]
    sys.modules["app"] = app_mod
    sys.modules["app.database"] = database
    sys.modules["app.database.db"] = dbm


def load_plugin():
    name = "comfyui_wygzt_under_test"
    init = PLUGIN_DIR / "__init__.py"
    spec = importlib.util.spec_from_file_location(name, init, submodule_search_locations=[str(PLUGIN_DIR)])
    assert spec and spec.loader, "无法构造插件模块 spec"
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)  # __init__ 会尝试用 PromptServer 注册；无 server 时只打印失败，不阻断
    return module


async def run() -> int:
    from aiohttp import web
    from aiohttp.test_utils import TestClient, TestServer

    ok: list[str] = []
    fail: list[str] = []

    def check(name: str, cond: bool, extra: str = "") -> None:
        (ok if cond else fail).append(f"{name}{(' — ' + extra) if extra else ''}")

    module = load_plugin()
    routes = web.RouteTableDef()
    module.register_houtai_routes(routes)
    module.register_gallery_routes(routes)
    registered = len(getattr(routes, "_items", []))
    check("路由总数 18（15 houtai + 3 gallery）", registered == EXPECTED_ROUTES, f"实际 {registered}")
    check("插件版本 __version__", bool(getattr(module, "__version__", "")), str(getattr(module, "__version__", "")))

    app = web.Application()
    app.add_routes(routes)
    client = TestClient(TestServer(app))
    await client.start_server()
    try:
        # ---------- /gallery 静态资源品牌 ----------
        for path, ctype_part, marker in [
            ("/gallery", "text/html", "相册架"),
            ("/gallery/", "text/html", "相册架"),
            ("/gallery/index.html", "text/html", "<base href=\"/gallery/\">"),
            ("/gallery/style.css", "text/css", ".spread-book"),
            ("/gallery/app.js", "javascript", "albumShelf"),
            ("/gallery/sw.js", "javascript", "album-shelf-v2"),
            ("/gallery/manifest.webmanifest", "json", "相册架"),
        ]:
            r = await client.get(path)
            body = await r.text()
            ct = r.headers.get("Content-Type", "")
            check(f"GET {path}", r.status == 200 and ctype_part in ct and marker in body,
                  f"status={r.status} ct={ct}")
        for icon in ("icon-192.png", "icon-512.png", "apple-touch-icon.png"):
            r = await client.get(f"/gallery/{icon}")
            check(f"GET /gallery/{icon}", r.status == 200 and "image/png" in r.headers.get("Content-Type", ""),
                  f"status={r.status}")
        for blocked in ("gallery_server.py", "houtai_server.py", "__init__.py", "houtai_db.py", "README.md"):
            r = await client.get(f"/gallery/{blocked}")
            await r.read()
            check(f"源码不被静态路由暴露 /gallery/{blocked}", r.status == 404, f"status={r.status}")

        # ---------- /houtai 只读接口（数据库 = 临时副本）----------
        r = await client.get("/houtai/groups")
        data = await r.json()
        groups = data.get("groups", [])
        check("GET /houtai/groups", r.status == 200 and isinstance(groups, list), f"status={r.status} 组数={len(groups) if isinstance(groups, list) else '?'}")

        r = await client.get("/houtai/assets/query?source=output&collapse=0&limit=3&offset=0")
        data = await r.json()
        assets = data.get("assets", [])
        total = data.get("total")
        check("GET /houtai/assets/query source=output&collapse=0&limit=3",
              r.status == 200 and isinstance(assets, list) and len(assets) <= 3 and isinstance(total, int),
              f"status={r.status} total={total} 返回={len(assets) if isinstance(assets, list) else '?'}")
        check("query 响应字段", all(k in data for k in ("assets", "has_more", "total", "has_index")), str(sorted(data.keys())))
        check("query 结果只含 output 来源", all(a.get("source") == "output" for a in assets if isinstance(a, dict)))

        r = await client.get("/houtai/assets/query?source=output&limit=2&folder=_trash")
        trash = await r.json()
        trash_assets = trash.get("assets", [])
        check("GET /houtai/assets/query folder=_trash",
              r.status == 200 and isinstance(trash_assets, list),
              f"status={r.status} 回收站样本={len(trash_assets) if isinstance(trash_assets, list) else '?'}")

        r = await client.get("/houtai/assets/folders?root=output&path=")
        folders = await r.json()
        check("GET /houtai/assets/folders", r.status == 200 and isinstance(folders, dict), f"status={r.status}")

        if assets and isinstance(assets[0], dict) and assets[0].get("id"):
            aid = assets[0]["id"]
            r = await client.get(f"/houtai/assets/meta?id={aid}")
            meta = await r.json()
            check("GET /houtai/assets/meta?id=<首张>",
                  r.status == 200 and meta.get("id") == aid and "prompt" in meta and "params" in meta and "resources" in meta,
                  f"status={r.status} 有prompt={bool(meta.get('prompt'))} has_workflow={meta.get('has_workflow')}")
            if groups:
                gid = groups[0].get("id")
                r = await client.get(f"/houtai/groups/members?id={gid}")
                members = await r.json()
                check("GET /houtai/groups/members?id=<首组>", r.status == 200 and isinstance(members.get("assets"), list),
                      f"status={r.status} 成员={len(members.get('assets', [])) if isinstance(members.get('assets'), list) else '?'}")
                r = await client.post("/houtai/groups/members-by-ids", json={"ids": [aid]})
                byids = await r.json()
                check("POST /houtai/groups/members-by-ids", r.status == 200 and isinstance(byids.get("assets"), list),
                      f"status={r.status}")

        # ---------- 缺参校验（不写库）----------
        for path, label in [("/houtai/assets/move", "move ids_required"), ("/houtai/assets/rating", "rating ids_required"),
                            ("/houtai/assets/fav", "fav ids_required"), ("/houtai/assets/restore", "restore ids_required")]:
            r = await client.post(path, json={})
            data = await r.json()
            check(f"POST {path} 缺 ids → 400", r.status == 400 and data.get("error") == "ids_required", f"status={r.status} {data}")
        r = await client.get("/houtai/assets/meta")
        check("GET /houtai/assets/meta 缺 id → 400", r.status == 400, f"status={r.status}")
        r = await client.get("/houtai/groups/members")
        check("GET /houtai/groups/members 缺 id → 400", r.status == 400, f"status={r.status}")
    finally:
        await client.close()

    print(f"\n[PASS] {len(ok)} 项")
    for line in ok:
        print("  ✓ " + line)
    if fail:
        print(f"\n[FAIL] {len(fail)} 项")
        for line in fail:
            print("  ✗ " + line)
        return 1
    print("\n全部通过")
    return 0


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    src_user = COMFY_ROOT / "user"
    if not (PLUGIN_DIR / "__init__.py").is_file():
        print("找不到插件 __init__.py:", PLUGIN_DIR)
        return 2
    with tempfile.TemporaryDirectory(prefix="wygzt_smoke_") as tmp:
        tmp_path = Path(tmp)
        for name in ("comfyui.db", "houtai.db"):
            src = src_user / name
            if not src.is_file():
                print("缺少数据库:", src)
                return 2
            shutil.copy2(src, tmp_path / name)
        install_comfy_stubs(str(tmp_path / "comfyui.db"))
        return asyncio.run(run())


if __name__ == "__main__":
    raise SystemExit(main())
