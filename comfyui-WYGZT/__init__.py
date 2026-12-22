"""comfyui-WYGZT · ComfyUI 相册一体化插件（后台接口 + PC 相册 + 界面相册按钮）

一个插件、一次加载，注册两组路由并挂一个前端扩展：
  - houtai_server.register_routes   /houtai/*   资产 / 元数据 / 评分 / 分组 / 回收站接口（Android APP 与 PC 相册共用）
  - gallery_server.register_routes  /gallery     PC / 平板 / 手机浏览器访问的拟物书架相册（静态资源在 web/）
  - WEB_DIRECTORY = "./js"                       ComfyUI 界面顶栏「相册」按钮（js/gallery_button.js，
                                                 点击新标签页打开同源 /gallery；与 web/ 相册静态目录
                                                 是两回事，js/ 不进 /gallery 静态白名单）

数据：ComfyUI 自带 user/comfyui.db 只读；自有 user/houtai.db 读写。
部署：custom_nodes/comfyui-WYGZT（junction 指向工作台源码，改完重启 ComfyUI 生效）。
"""

from .gallery_server import register_routes as register_gallery_routes
from .houtai_server import register_routes as register_houtai_routes

__version__ = "2.0.0"

NODE_CLASS_MAPPINGS = {}
NODE_DISPLAY_NAME_MAPPINGS = {}

# ComfyUI 前端扩展目录（相对插件根）：只放扩展 JS，ComfyUI 会自动加载其中 .js。
# 注意与 web/（PC 相册静态资源，由 gallery_server 的 /gallery 白名单提供）区分，
# 不要把相册文件放进 js/，也不要把扩展文件放进 web/。
WEB_DIRECTORY = "./js"

__all__ = ["NODE_CLASS_MAPPINGS", "NODE_DISPLAY_NAME_MAPPINGS", "WEB_DIRECTORY"]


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
