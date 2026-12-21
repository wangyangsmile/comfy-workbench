"""comfyui-WYGZT · ComfyUI 相册一体化插件（后台接口 + PC 相册）

一个插件、一次加载，注册两组路由：
  - houtai_server.register_routes   /houtai/*   资产 / 元数据 / 评分 / 分组 / 回收站接口（Android APP 与 PC 相册共用）
  - gallery_server.register_routes  /gallery     PC / 平板 / 手机浏览器访问的拟物书架相册（静态资源在 web/）

数据：ComfyUI 自带 user/comfyui.db 只读；自有 user/houtai.db 读写。
部署：custom_nodes/comfyui-WYGZT（junction 指向工作台源码，改完重启 ComfyUI 生效）。
"""

from .gallery_server import register_routes as register_gallery_routes
from .houtai_server import register_routes as register_houtai_routes

__version__ = "2.0.0"

NODE_CLASS_MAPPINGS = {}
NODE_DISPLAY_NAME_MAPPINGS = {}
__all__ = ["NODE_CLASS_MAPPINGS", "NODE_DISPLAY_NAME_MAPPINGS"]


def _register_all() -> None:
    register_houtai_routes()
    register_gallery_routes()


try:
    _register_all()
    print(
        f"[comfyui-WYGZT] v{__version__} routes registered: "
        "/houtai/assets/*, /houtai/groups/*, /gallery, /gallery/*"
    )
except Exception as error:  # noqa: BLE001 - 不在 ComfyUI 内 import 时只打印原因，不阻断导入
    print(f"[comfyui-WYGZT] routes not registered: {error}")
