"""comfyui-WYGZT-houtai · ComfyUI 后台相册插件

自研，完全不依赖 ComfyUI-Waxa-Studio。数据取自 ComfyUI 自带 user/comfyui.db，
评分与照片分组存在 assets.user_metadata 的自有键里，服务重启、waxa 更新都不受影响。

接口：
    GET  /houtai/assets/query    列表（q / folder / rating / group_id / offset / limit）
    GET  /houtai/assets/meta     参数（从 PNG tEXt 解析，不依赖 PIL）
    GET  /houtai/assets/folders  目录树（root=output&path=...）
    POST /houtai/assets/move     移动（回收站 / 回原目录）
    POST /houtai/assets/rating   评分（ids + rating 0-5）
    GET  /houtai/groups          分组列表
    POST /houtai/groups/create   建组并加入成员
    POST /houtai/groups/update   改名 / 删组
    GET  /houtai/groups/members  组内照片
    POST /houtai/groups/add      加成员
    POST /houtai/groups/remove   移除成员（不删文件）
"""

from .houtai_server import register_routes

__version__ = "1.0.0"

NODE_CLASS_MAPPINGS = {}
NODE_DISPLAY_NAME_MAPPINGS = {}

__all__ = ["NODE_CLASS_MAPPINGS", "NODE_DISPLAY_NAME_MAPPINGS"]

try:
    register_routes()
    print("[WYGZT-houtai] routes registered: /houtai/assets/*, /houtai/groups/*")
except Exception as error:  # noqa: BLE001 - 不在 ComfyUI 内 import 时静默
    print(f"[WYGZT-houtai] routes not registered: {error}")
