# comfyui-WYGZT · ComfyUI 工作台相册插件

一个 ComfyUI 插件同时提供三套能力，是 Android APP 与 PC 相册共用的**唯一后端插件**：

| 能力 | 路由 | 主要使用方 |
|---|---|---|
| 后台资产/相册接口（查询、元数据、评分、收藏、删除/回收站、版本组） | `/houtai/*` | Android APP（`AssetApi`，Kotlin）、PC 相册架 |
| PC 相册架（拟物书架、摊开书册、大图查看器、评分/合并/回收站） | `/gallery`、`/gallery/*` | 电脑与平板浏览器（PWA） |
| ComfyUI 界面「相册」按钮（顶栏，点击新标签页打开 `/gallery`） | 前端扩展 `js/gallery_button.js`（`WEB_DIRECTORY = "./js"`） | ComfyUI 网页界面 |

- 版本：**2.0.0**（2026-12-20 合并自两个旧插件：
  `comfyui-WYGZT-houtai` + `comfyui-album-shelf`，旧源码归档在
  `D:\AI\comfy工作台\_archive\plugins-pre-merge-20261220\`）。
- 源码位置：`D:\AI\comfy工作台\comfyui-WYGZT\`
- 线上入口：`custom_nodes\comfyui-WYGZT` 是指向源码目录的 **junction**。
- 访问：
  - ComfyUI 界面顶栏「相册」按钮：点击新标签页打开同源 `/gallery`（另有顶栏 Extensions 菜单里的「相册」项，见下「界面相册按钮」）。
  - PC/平板相册：`http://127.0.0.1:8188/gallery`（局域网 `http://<本机IP>:8188/gallery`）
  - 后台接口：`http://127.0.0.1:8188/houtai/...`
  - 图片文件：ComfyUI 自带 `/view?filename=&subfolder=&type=`

---

## 目录结构

```
comfyui-WYGZT/
├── __init__.py            插件入口：加载即调用两个 register_routes，声明 WEB_DIRECTORY="./js"；__version__ = "2.0.0"
├── houtai_db.py           后台数据层（SQLite：comfyui.db + houtai.db）
├── houtai_server.py       /houtai/* 的 aiohttp 路由与 handler
├── gallery_server.py      /gallery 静态资源路由（白名单，见下）
├── js/                    ComfyUI 前端扩展目录（WEB_DIRECTORY，只放扩展文件，与 web/ 相册静态目录无关）
│   └── gallery_button.js  顶栏「相册」按钮：官方扩展点优先 + DOM 注入兜底，点击新标签页开 /gallery
├── web/                   PC 相册架插件版前端（由 pc gallery/tools 从 demo 生成）
│   ├── index.html / style.css / app.js
│   ├── manifest.webmanifest / sw.js
│   └── icon-192.png / icon-512.png / apple-touch-icon.png
├── tests/
│   └── smoke_routes.py    路由与只读接口冒烟测试（临时目录副本数据库，不动线上库）
└── README.md              本文件（插件唯一权威说明）
```

---

## 运行方式

### 1. 在线（ComfyUI 插件）

- `D:\AI\ComfyUI_portable_TE_v260619\ComfyUI\custom_nodes\comfyui-WYGZT`
  -> `D:\AI\comfy工作台\comfyui-WYGZT`（junction）。
- 启动 ComfyUI 时插件 `__init__.py` 自动注册全部路由，日志出现：

  ```
  [comfyui-WYGZT] v2.0.0 routes registered: /houtai/assets/*, /houtai/groups/*, /gallery, /gallery/*
  ```

  若日志出现 `routes not registered: ...`，说明注册失败，需要排查（常见原因：`aiohttp` 不可用、源码语法错误、`PromptServer.instance` 尚未就绪）。
- **改完插件代码或重新生成 web/ 后必须重启 ComfyUI 才会生效**（模块只在进程启动时导入）。
- 换机器：直接复制 `comfyui-WYGZT/` 到目标机 `custom_nodes/comfyui-WYGZT` 即可，不依赖 junction。
- 依赖：仅 `aiohttp`（ComfyUI 自带）。
- 支持热更新吗？不支持自动热重载；改前端静态文件后浏览器可能命中 Service Worker 缓存，强刷或改 `sw.js` 的 `CACHE` 版本号。

### 2. 单文件 demo（离线预览）

`D:\AI\comfy工作台\pc gallery\album-shelf-demo.html` 双击即可，连不上 `http://127.0.0.1:8188` 自动切演示数据。
`pc gallery\启动相册架.bat`（旧独立 http.server 8080）仅留档，不推荐。

---

## 后端数据层（houtai_db.py）

- **ComfyUI 数据库**（只读来源）：`ComfyUI\user\comfyui.db` 的 `assets` 表，
  通过 `app.database.db.get_db_path()` 定位；通过 `folder_paths` 定位 output/input/temp。
- **插件自有数据库**：同目录 `ComfyUI\user\houtai.db`，首次调用自动建表：
  - `houtai_meta(asset_id, rating, fav, ...)`：评分（1–5）、收藏等附加信息
  - `houtai_groups(id, name, cover_id, ...)`：合并版本组
  - `houtai_trash(asset_id, ...)`：回收站记录（物理文件移入 `output/_trash`）
- 资产标识 `id` 由来源（`output`/`input`/`temp`）+ 相对路径组合，`source` 默认 `output`。
- 删除 = 物理移动文件到 `output/_trash`，回收站视图以 `folder=_trash` 查询；恢复移回原目录。
- 版本组 = 同一提示词/工作流的 N 个版本归为一组，列表默认只露封面（`collapse=1`），成员封面排第一。

### /houtai 路由总表（15 条）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/houtai/assets/query` | 资产列表（**仅返回图片**，视频文件不读取、不进相册）。参数：`source`(默认 output)、`offset`、`limit`(1–200，默认 60)、`folder`、`q`、`group_id`、`collapse`(默认 1；`0/false` 不折叠)、`fav`(1/true)、`min_rating`(0–5)。响应 `{assets, has_more, total, has_index}`。 |
| GET | `/houtai/assets/meta?id=...` | 单张元数据：prompt、params、resources、`has_workflow` 等；`workflow=1` 附带工作流 JSON。 |
| GET | `/houtai/assets/folders?root=output&path=...` | 目录树（只统计图片文件） |
| POST | `/houtai/assets/move` | `{ids:[...], folder:"_trash"}` 移入回收站（或指定目录） |
| POST | `/houtai/assets/rating` | `{ids:[...], rating:0..5}` 评分（0 清除） |
| POST | `/houtai/assets/fav` | `{ids:[...], fav:true/false}` 收藏 |
| POST | `/houtai/assets/restore` | `{ids:[...]}` 从 `_trash` 恢复 |
| GET | `/houtai/groups` | 版本组列表 `{groups:[...]}` |
| POST | `/houtai/groups/create` | `{ids:[...], cover_id?}` 建组（未给 cover 取第一张） |
| POST | `/houtai/groups/update` | `{id, action:"delete"}` 解散 / `{id, name}` 改名 |
| GET | `/houtai/groups/members?id=...` | 组内成员 `{assets:[...]}`，封面排第一 |
| POST | `/houtai/groups/cover` | `{id, asset_id}` 设封面 |
| POST | `/houtai/groups/members-by-ids` | `{ids:[...]}` 按 id 批量取资产 `{assets:[...]}`（视频成员不会出现在相册里） |
| POST | `/houtai/groups/add` | `{id, ids:[...]}` 加入组 |
| POST | `/houtai/groups/remove` | `{ids:[...]}` 移出组；不足 2 张自动解散 |

统一约定：列表类 GET 响应带 `Cache-Control: no-store`；缺少 `ids`/`id` 的参数校验返回 `400 {"error":"ids_required" | "id_required"}`；内部异常 `500 {"error": ...}`。

### 分页注意（v2.0.0 已修复）

`query()` 用 `LIMIT limit+1` 多取一行判断 `has_more`；v2.0.0 之前在返回前**没有截断**，
`limit=3` 实际回 4 条，前端 `offset += limit` 翻页时每页重复上一页最后一条。
现已在过滤后截断 `items = items[:limit]`。`tests/smoke_routes.py` 中 `limit=3 返回恰 3 条` 为回归项。

`collapse=1` 分页仍有历史局限（`has_more` 按原始行数算而返回条数被折叠压缩），
PC 相册架统一用 `collapse=0` 拉全量后前端自行折叠；APP 仍用默认分页，如需改动请同时回归 APP。

### 只认图片（2026-12-20 晚新增规则）

- 相册接口统一只处理图片：`query()` 的扩展名条件只保留 `IMAGE_EXTENSIONS`（png/jpg/jpeg/webp/gif/bmp/tiff 等），
  `folders()` 只统计图片，`group_members()` 也按 `_media_kind(...) == "image"` 过滤。
  `.mp4/.webm/.mov/.mkv` 等视频即使存在于 output 目录，也不会被 `/houtai/assets/query`、目录树或版本组返回。
- 文件本身不会被删除或移动，只是不参与相册展示；扫描索引（`houtai.db`）保持原样。
- 实测（重启 ComfyUI 后）：`source=output&collapse=0` 全量翻页 20 页共 **1939 张，全部 `kind=image`，0 个视频扩展名**；`/gallery` 返回 200。
- APP 端 `RemoteAsset.isImage` / `showInAlbum` 同步加了视频排除兜底（即使服务端误报 `kind=image`，带视频 mime 或视频扩展名也不进相册）。

---

## PC 相册架（/gallery）

- 静态白名单 `gallery_server.py::ALLOWED`：`index.html, style.css, app.js, manifest.webmanifest, sw.js, icon-192.png, icon-512.png, apple-touch-icon.png`（共 8 个）。
  `app.js`/`style.css` 等按 `.js/.css/.png/.svg/.webmanifest` 推断 MIME；其余（含 `__init__.py`、`houtai_db.py`、README 等）一律 404，**不暴露源码**。
  前端扩展目录 `js/` **不进** `/gallery` 白名单（`/gallery/gallery_button.js` 为 404）；扩展文件由 ComfyUI 核心按 `WEB_DIRECTORY` 机制加载，与相册静态资源是两条独立通道。
- `/gallery` 与 `/gallery/` 都直接 200 返回 `web/index.html`；该页带 `<base href="/gallery/">`，相对资源不依赖尾斜杠。旧文档的「302 尾斜杠」可选项至今未做，不影响使用。
- **大图查看器（2026-12-20 晚修复）**：移除了打开大图时对 `#lbImg` 的 WAAPI 缩略图→大图位移动画（部分 Chrome/GPU 环境下动画会停在首帧，图片卡在左上角缩略图大小，无法正常查看）。
  现在点开即由 CSS flex 居中显示完整大图，关闭时取消残留动画并清空 `src`；双击放大、下滑关闭、左右切图保留。源码见 `pc gallery\album-shelf-demo.html` 第 1312–1336 行。
- 授权/登录：无内置鉴权，仅绑定/局域网可访问，不要直接暴露到公网。
- 前端**唯一源文件**是 `pc gallery\album-shelf-demo.html`；改完运行（任意目录可跑）：

  ```powershell
  cd "D:\AI\comfy工作台\pc gallery"
  D:\AI\ComfyUI_portable_TE_v260619\python_embeded\python.exe tools\gen_plugin.py   # 生成 comfyui-WYGZT/web/style.css + app.js
  D:\AI\ComfyUI_portable_TE_v260619\python_embeded\python.exe tools\gen_index.py    # 生成 comfyui-WYGZT/web/index.html
  ```

  生成后重启 ComfyUI；浏览器强刷。图标、manifest、sw.js 已是手工同步到 `web/` 的副本（图标来源 demo 目录）。
- 功能、界面组件（Lucian）、已知坑详见 `pc gallery\README.md` 与 `pc gallery\docs\2026-12-20-开发记录.md`。

---

## ComfyUI 界面「相册」按钮（js/gallery_button.js）

- 入口：`__init__.py` 声明 `WEB_DIRECTORY = "./js"`，ComfyUI 加载 `js/gallery_button.js` 后在界面顶栏出现中文「相册」按钮，点击 `window.open("/gallery", "_blank")` 新标签页打开同源相册。不引入外部资源、不发额外请求。
- 挂载策略（多重兜底，只出现一个可见按钮）：
  1. 官方扩展点 `actionBarButtons`（新版前端顶栏动作区，图标 + 「相册」文字）；
  2. 官方扩展点 `commands` + `menuCommands`：顶栏 Extensions 菜单里的「相册」项（与可见按钮并存，也可绑快捷键）；
  3. DOM 注入兜底：当前前端不支持 `actionBarButtons` 时（等 1.5s 仍检测不到官方按钮），把自绘按钮注入顶栏容器（`.comfyui-menu-right` 等，含旧版 `app.ui.menu`）；顶栏容器也找不到时退化为右上角悬浮按钮。检测到官方按钮出现时自绘按钮自动移除，防重复；被前端重渲染清掉时由 `MutationObserver` 补回。
- 样式只用 ComfyUI 主题 CSS 变量（`--fg-color`/`--comfy-menu-bg`/`--border-color` 等）+ 中性兜底色，跟随深/浅主题。
- 生效方式：改完重启 ComfyUI 后刷新页面；若按钮没出现，先看浏览器控制台有无扩展加载报错，再确认设置里该前端扩展（`comfyui-WYGZT.galleryButton`）未被禁用。

---

## 与 Android APP / PC 相册的协作边界

| 项目 | 位置 | 与插件关系 |
|---|---|---|
| Android APP | `D:\AI\comfy工作台\comfy-workbench-android\` | 唯一依赖 `/houtai` 根路径（`AssetApi.kt` 的 `ROOT = "/houtai"`，没有旧插件名硬编码）；插件改名/合并**不需要重编 APK**。APP 相册现已接入评分（`AssetApi.rate` → `/houtai/assets/rating`，详情页 1–5 星，写入共享库，PC 相册刷新即可见）。收藏/恢复仍只有 PC 网页在用（接口保留）。 |
| PC 相册 | `D:\AI\comfy工作台\pc gallery\` | 前端源码/demo/生成工具在此；运行时代码生成到本插件 `web/` 并由 `/gallery` 提供。 |
| 旧插件归档 | `D:\AI\comfy工作台\_archive\plugins-pre-merge-20261220\` | 只读留档，`custom_nodes` 已不再指向它们。 |

共享数据库：`ComfyUI\user\houtai.db`（组、评分、收藏、回收站）与 `ComfyUI\user\comfyui.db`（资产来源）。
任何一端写入，另一端刷新即可见。

---

## 测试（隔离，不动线上数据）

```powershell
D:\AI\ComfyUI_portable_TE_v260619\python_embeded\python.exe "D:\AI\comfy工作台\comfyui-WYGZT\tests\smoke_routes.py"
```

- 在进程内起临时 aiohttp 测试服务（随机端口），把 `user\comfyui.db` 与 `user\houtai.db` 复制到临时目录作为测试数据源；
  只做 GET 与「缺参 400」校验，**不触发任何写操作**，也不接触运行中的 8188。
- 2026-12-20 实测：**32 项全部 PASS**（18 条路由注册、版本 2.0.0、7 个静态资源 200、3 个源文件/文档 404、
  groups/query/folders/trash/meta/members/members-by-ids 只读 200、缺参 400、`limit=3` 恰返回 3）。
- 2026-12-20 晚增量：`houtai_db.py` 改为只认图片（见上），Android 单元测试 **400 项全过（0 失败 / 0 跳过）**，release APK 重新打包并覆盖 `comfy-workbench-2.2.0.apk`；ComfyUI 用 UTF-8 环境变量重启后 `/gallery`、`/gallery/app.js`、`/houtai/assets/query`、`/houtai/assets/rating` 均实测通过。
- 运行时打印 `routes not registered: cannot import name 'governance' ...` 属导入期尝试使用 PromptServer 失败的噪声（测试自己手动注册路由），不影响结果；真实 ComfyUI 中不会出现。
- `node --check web/app.js`、`node --check web/sw.js` 通过。
- 界面相册按钮：`node --check js/gallery_button.js` 语法检查；`python -m py_compile __init__.py` 检查 `WEB_DIRECTORY` 声明。真实 ComfyUI 里按钮是否挂上顶栏需重启后人工确认（前端版本不同走的兜底层不同，见上「界面相册按钮」）。

---

## 历史与变更（简）

- 旧 `comfyui-WYGZT-houtai`：v1.3.0–v1.4.1，自研替代 Waxa Studio，提供 `/houtai` 资产接口 + 版本组。
- 旧 `comfyui-album-shelf`：PC 相册静态插件，提供 `/gallery`，前端由 demo 生成，依赖旧 houtai 插件。
- **v2.0.0（2026-12-20）**：合并为 `comfyui-WYGZT`；旧两目录从 `custom_nodes` 移除，归档留存；工具生成路径统一指向本插件 `web/`；修复 `query()` 分页多返 1 条的缺陷；冒烟测试落地；相关文档闭环。
- **v2.0.0 增量（2026-12-20 晚）**：相册只返回/统计图片（视频不读取）；PC 大图查看器移除会卡首帧的 WAAPI 位移动画；Android 相册接入评分、LoRA 查看器按钮统一白底黑字、LoRA 发送/复制改用真实文件名（`folder/fileName去扩展名`）而非显示标题；Android 单测 400 项全过并重出 APK。
