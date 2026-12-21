# comfyui-WYGZT-houtai

自研 ComfyUI 后台相册插件，替代 ComfyUI-Waxa-Studio 给 Android App（`com.mie.kreaworkbench.direct`）提供图库能力。

## 为什么自研

Waxa 是外部插件，更新可能改接口导致 App 相册失效。本插件只依赖 ComfyUI 自带的 `user/comfyui.db`（assets / asset_contents），版本组归属写在自己的 `user/houtai.db`，与 waxa 完全解耦。

## 数据分层

| 数据 | 位置 | 读写 |
| --- | --- | --- |
| 图片清单（id / 路径 / 时间 / 尺寸） | `user/comfyui.db` | **只读** |
| 版本组归属（组 id / 组名） | `user/houtai.db` → `houtai_meta` | 读写 |
| 分组表（名称 / 封面 / 时间） | `user/houtai.db` → `houtai_groups` | 读写 |
| 生成参数（prompt / seed / LoRA） | 图片 PNG 的 tEXt 块 | 只读，纯标准库解析 |

## 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/houtai/assets/query` | 资产分页；参数 `folder` / `q` / `group_id` / `offset` / `limit`。**默认折叠版本组**：只返回封面一张（带 `group_count` / `is_cover`），组内其他张隐藏；`folder=_trash` 时按前缀返回回收站文件；`group_id=…` 时返回指定组全部成员 |
| GET | `/houtai/assets/meta?id=…` | 生成参数（PNG tEXt 解析，含 UNETLoader / LoraManager / 文本拼接连线）；可选 `workflow=1` 带原始画布 |
| GET | `/houtai/assets/folders?root=output&path=…` | 子文件夹列表（带媒体数） |
| POST | `/houtai/assets/move` | 移动文件，body `{ids, folder}`；`folder="_trash"` 移入回收站（v1.4.2 修复原先落到 output 根目录的问题），`folder=""` 移回根目录；移入 `_trash` 时自动从版本组摘除并补位/解散 |
| GET | `/houtai/groups` | 分组列表（带成员数 count） |
| POST | `/houtai/groups/create` | 合并版本组，body `{ids, cover_id}`（`name` 可省略，封面默认第一张）。若 `ids` 中有版本组封面，会把该组全部成员一起并入新组（支持两个多版本组再合并） |
| POST | `/houtai/groups/update` | 改名 / 删组，body `{id, name}` 或 `{id, action:"delete"}` |
| GET | `/houtai/groups/members?id=…` | 组内全部成员（封面排第一，带 `is_cover`） |
| POST | `/houtai/groups/cover` | 指定封面，body `{id, asset_id}` |
| POST | `/houtai/groups/add` | 加入成员，body `{id, ids}` |
| POST | `/houtai/groups/remove` | 移出成员（不删文件），body `{ids}`；剩余不足 2 张自动解散 |

图片下载走 ComfyUI 原生 `/view?filename=&subfolder=&type=`，不属于本插件。

## 版本组语义（v1.4.1）

- 相册多选 ≥2 张 → App 直接 `groups/create`（不命名、不确认），第一张为封面。
- 相册列表只显示封面一张（封面卡片带绿色「多版本 · N」标注）；点开看全部成员。
- 已有多版本组之间再合并：选中的组封面会展开成整组成员后再建新组，旧组自动解散。
- 组内至少 2 张；删除成员（移入 `_trash`）或移出成员后不足 2 张 → 自动解散，剩下那张变回普通单图；封面被删 → 自动把第一张提为封面。

## 版本组的存储

`houtai_meta` 表按 asset_id 存 `group_id` / `group_name`（旧的 `rating` 列仅保留结构，v1.4.2 起评分系统已移除）。ComfyUI 的 `comfyui.db` 全程只读，插件不修改其核心表结构，ComfyUI 升级不会冲突。

## 部署

目录放在 `ComfyUI/custom_nodes/comfyui-WYGZT-houtai`，重启 ComfyUI。启动日志出现：

```
[WYGZT-houtai] routes registered: /houtai/assets/*, /houtai/groups/*
```

即成功。App 端设置好服务器地址后，相册 tab 自动走新接口。
