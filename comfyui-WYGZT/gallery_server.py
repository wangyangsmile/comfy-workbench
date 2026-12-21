"""comfyui-WYGZT · PC 相册静态路由（/gallery）

把插件根目录 web/ 下的前端资源作为 /gallery 路由挂到 ComfyUI（aiohttp）。
前端数据全部走同源的 /houtai/* 接口（由本插件 houtai_server.py 提供）。
"""

from __future__ import annotations

import mimetypes
from pathlib import Path

from aiohttp import web

WEB_DIR = Path(__file__).parent / "web"

# 避免用户从 /gallery/ 猜到插件源码
ALLOWED = {"index.html", "manifest.webmanifest", "sw.js", "app.js", "style.css",
           "icon-192.png", "icon-512.png", "apple-touch-icon.png"}


async def gallery_index(request: web.Request) -> web.Response:
    return web.FileResponse(WEB_DIR / "index.html", headers={"Cache-Control": "no-cache"})


async def gallery_static(request: web.Request) -> web.Response:
    name = request.match_info.get("name", "")
    if name not in ALLOWED:
        raise web.HTTPNotFound()
    target = WEB_DIR / name
    if not target.is_file():
        raise web.HTTPNotFound()
    ctype = mimetypes.guess_type(name)[0] or "application/octet-stream"
    return web.FileResponse(target, headers={"Cache-Control": "no-cache", "Content-Type": ctype})


def register_routes(routes=None) -> None:
    if routes is None:
        from server import PromptServer
        instance = getattr(PromptServer, "instance", None)
        if instance is None:
            raise RuntimeError("PromptServer.instance unavailable")
        routes = getattr(instance, "routes", None)
        if routes is None:
            raise RuntimeError("PromptServer.routes unavailable")
    routes.get("/gallery")(gallery_index)
    routes.get("/gallery/")(gallery_index)
    routes.get("/gallery/{name}")(gallery_static)
