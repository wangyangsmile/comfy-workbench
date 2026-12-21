"""comfyui-album-shelf · 拟物化书架相册（挂在 ComfyUI 的 /gallery）

不改动现有 comfyui-WYGZT-houtai 插件；数据全部走 /houtai/* 接口，
本插件只负责把相册网页作为 ComfyUI 的一个路由提供出去：
    GET /gallery          -> 书架页
    GET /gallery/*        -> 静态资源（manifest / sw / icons）

这样 PC 用 http://127.0.0.1:8188/gallery，局域网用 http://<PC IP>:8188/gallery，
无需另起服务，端口与 ComfyUI 一致。
"""

from .gallery_server import register_routes

__version__ = "1.0.0"
NODE_CLASS_MAPPINGS = {}
NODE_DISPLAY_NAME_MAPPINGS = {}
__all__ = ["NODE_CLASS_MAPPINGS", "NODE_DISPLAY_NAME_MAPPINGS"]

try:
    register_routes()
    print("[album-shelf] routes registered: /gallery, /gallery/*")
except Exception as error:  # noqa: BLE001 - 不在 ComfyUI 内 import 时静默
    print(f"[album-shelf] routes not registered: {error}")
