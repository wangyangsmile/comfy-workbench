# 相册架 · ComfyUI Album Shelf（PC Gallery）

按日期分册的拟物化书架相册，数据与 ComfyUI 相册后台（**`comfyui-WYGZT` 插件的 `/houtai/*` 接口**）互通，支持 PC 与平板/手机浏览器。
主要入口：`http://127.0.0.1:8188/gallery`（局域网 `http://<本机IP>:8188/gallery`）。

> 2026-12-20 更新：本目录只保留 PC 相册的**前端源码、demo、生成工具与文档**；
> 运行时插件源码已合并进工作台根目录 `comfyui-WYGZT/`（v2.0.0），由它同时提供 `/houtai/*` 与 `/gallery`。

---

## 目录结构

```
pc gallery/
├── README.md                      本说明
├── album-shelf-demo.html          单文件 demo，也是唯一前端源文件
├── index.html                     跳转入口（打开到 album-shelf-demo.html）
├── manifest.webmanifest / sw.js   单文件 demo 的 PWA 套件
├── icon-192.png / icon-512.png / apple-touch-icon.png
├── 启动相册架.bat                 早期独立 http.server 启动脚本（仅留档）
├── tools/
│   ├── gen_plugin.py              从 demo 生成 comfyui-WYGZT/web/style.css + app.js
│   └── gen_index.py               从 demo 生成 comfyui-WYGZT/web/index.html
└── docs/
    └── 2026-12-20-开发记录.md      开发记录（阶段 1–13）
```

插件版前端生成物在 `D:\AI\comfy工作台\comfyui-WYGZT\web\`：
`index.html / style.css / app.js / manifest.webmanifest / sw.js / icon-192.png / icon-512.png / apple-touch-icon.png`。

---

## 运行方式

### 1. ComfyUI 插件（推荐）

线上 `custom_nodes` 用 **junction** 指向合并后的插件源码：

```
D:\AI\ComfyUI_portable_TE_v260619\ComfyUI\custom_nodes\comfyui-WYGZT
  -> D:\AI\comfy工作台\comfyui-WYGZT
```

- 插件 `comfyui-WYGZT` 同时提供 `/houtai/*` 接口（数据层 `houtai.db` + `comfyui.db`）与 `/gallery` 静态页。
- 改完生成文件或插件代码后需要**重启 ComfyUI** 才会生效；浏览器可能要强刷（Service Worker 缓存）。
- 换机器：直接复制整个 `comfyui-WYGZT/` 到目标机 `custom_nodes/comfyui-WYGZT`，不依赖 junction。
- 依赖：`aiohttp`（ComfyUI 自带）。
- 访问：PC `http://127.0.0.1:8188/gallery`，平板/手机用局域网 IP。
- 旧插件 `comfyui-WYGZT-houtai`、`comfyui-album-shelf`（junction）已下线，源码归档在 `D:\AI\comfy工作台\_archive\plugins-pre-merge-20261220\`。

### 2. 单文件 demo（离线预览）

直接双击 `album-shelf-demo.html`，或起任意静态服务。
连不上 `http://127.0.0.1:8188` 会自动切到演示数据，界面完整可玩（含多选合并、组视图等）。

### 3. 独立服务（旧方案，仅留档）

`启动相册架.bat` 会 `python -m http.server 8080` 把本目录当静态站提供。
数据仍要跨域访问 ComfyUI（默认 `http://127.0.0.1:8188`）。现在统一用插件 `/gallery`，这个脚本不再维护。

---

## 与 APP 的互通约定

网页相册与 Android APP **共用同一个插件与数据库**：`ComfyUI/user/houtai.db`（`houtai_groups` + `houtai_meta` + `houtai_trash`）以及同一套 `/houtai/*` 接口。因此：

- APP 已合并的版本组，网页直接读到（按封面折叠成一张，绿色 `⊞ N 张` 角标）。
- 网页合并的组，APP 刷新后同样能看到。
- 评分：PC 网页与 Android APP 相册都已接入（同一个 `POST /houtai/assets/rating` 写 `houtai_meta.rating`，任一端评分另一端刷新即可见，0 = 清除评分）。收藏：仅 PC 网页端使用（`/houtai/assets/fav`，APP 暂未调用）。
- 删除：两端都移入 `output/_trash`（APP 常量 `TRASH_FOLDER = "_trash"`）。
- 网页主列表不显示已移入 `_trash` 的图；回收站是单独视图（`folder=_trash`）。

### 用到的后台接口（comfyui-WYGZT 插件）

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | `/houtai/assets/query?source=output&collapse=0&limit=&offset=` | 拉全量资产（`collapse=0` 见下方注意） |
| GET | `/houtai/assets/meta?id=` | 大图元数据/提示词/参数/工作流 |
| POST | `/houtai/assets/rating` | 评分 `{ids, rating}` |
| POST | `/houtai/assets/move` | 移入 `_trash` `{ids, folder:"_trash"}` |
| POST | `/houtai/assets/restore` | 从 `_trash` 移回 `{ids}` |
| POST | `/houtai/groups/create` | 多选合并成组 `{ids, cover_id}`（第一张为封面） |
| GET | `/houtai/groups/members?id=` | 组内成员（封面排第一） |
| POST | `/houtai/groups/cover` | 设封面 `{id, asset_id}` |
| POST | `/houtai/groups/remove` | 移出组 `{ids}`；不足 2 张自动解散 |
| POST | `/houtai/groups/update` | `{id, action:"delete"}` 解散组 / `{id, name}` 改名 |
| GET | `/houtai/groups` | 组列表 |

图片访问走 ComfyUI 的 `/view?filename=&subfolder=&type=`。
完整路由表（15 条 `/houtai/*`）见 `..\comfyui-WYGZT\README.md`。

---

## 功能清单

- **书架**：按日期（Asia/Shanghai）分册，竖立书脊，册厚随图片数变化；月份间有挡板；每列填满。
- **书册**：摊开双页（PC/横屏平板）或单页（竖屏/手机）；点击箭头/左右滑动/键盘方向键翻页；每页 6 张（3 列 × 2 行竖版卡片）。
- **大图查看器**：点图打开，可翻页、可评分。
- **大图修复（2026-12-20 晚）**：打开不再做缩略图→大图的 WAAPI 位移动画（部分 Chrome/GPU 下动画停在首帧会把图片缩在左上角导致无法查看）；改为 CSS flex 居中直接显示完整大图，双击放大、下滑关闭、左右切图、评分均保留。已用无头 Chrome 实测打开 2026-12-15 册第 6 张：图片 464×660 居中显示、无残留动画、底部文件名/评分面板正常。
- **评分**：1–5 星，网页写入后台。
- **删除 / 回收站**：移入 `output/_trash`，回收站内可查看、可移回。
- **多选合并组**：书册头部「⊞ 多选合并」→ 勾选 ≥2 张 → 「合并成组」。折叠成一张封面，带 `⊞ N 张` 角标。
- **组视图**：点封面进入，返回按钮 `← 返回相册`；大图页可「设为封面 / 移出此组 / 解散组」。
- **PWA**：manifest + service worker，可添加到平板/手机主屏。
- **现代界面（Lucian UX/UI 组件）**：亮/暗主题切换（跟随系统 + 手动，`localStorage` 记忆）；首屏骨架扫光；照片卡与大图放大/收回过渡；大图内 1–5 星评分（悬停预览、键盘 0–5/方向键/Home/End）；Toast 堆叠提示（悬停暂停、滑动关闭）；移动端（≤720px）底部导航浮泡切换书架/回收站；书页翻页带折页动画。

---

## 界面与设计（Lucian UX/UI Prompt）

- Skill 来源：`https://uxui.skyagentai.xyz/` → `Seokwoooo/lucian-uxui`，安装位置 `C:\Users\wangy\.workbuddy\skills\lucian-uxui`（`SKILL.md`、`references/porting.md`、`scripts/lucian-uxui.mjs`；CLI `info` 查看版本/元素数，`get <id...>` 取组件源码，`search <词>` 搜索）。
- 已移植组件（代码中保留每个元素首行的 `Lucian UX/UI Prompt #ID · MIT License ...` 注释，样式作用域保持 `.uNNN`）：

| 元素 | 用途 | 适配说明 | 链接 |
|---|---|---|---|
| `#416` Tabs | 顶栏分段标签（书架 / 回收站） | 改为两段，接 `setSeg()` / `openTrash()` / `showShelf()` | https://lucianlabs.dev/uxui-prompt/#416 |
| `#041` Notched bottom tab bar | 移动端底部导航 | 两项（书架 / 回收站），≤720px 显示，接 `navSelect()` | https://lucianlabs.dev/uxui-prompt/#041 |
| `#016` Star rating | 大图面板内评分 | 适配尺寸与中文文案（点击星星评分/较差/一般/不错/很好/极佳），写 `/houtai/assets/rating` | https://lucianlabs.dev/uxui-prompt/#016 |
| `#435` Toast notifications | 全局提示 | 去掉 Undo，保留堆叠/悬停暂停/滑动关闭/进度条 | https://lucianlabs.dev/uxui-prompt/#435 |
| `#439` Skeleton card | 首屏加载骨架 | 书架骨架 + 照片图区扫光，图片加载完淡出 | https://lucianlabs.dev/uxui-prompt/#439 |
| `#061` Thumbnail-to-lightbox zoom | 大图查看器 | 缩略图位置放大/收回；双击缩放、下滑关闭、键盘/滑动切图 | https://lucianlabs.dev/uxui-prompt/#061 |

- 新增 `--ux-*` 主题令牌（亮 `#F4F2EE` / 暗 `#07080D`，`prefers-color-scheme` + `[data-theme]`），字体栈含中文字体。
- 移动端断点：`≤900px` 或竖屏 → 书册单页（只显示右页），`≤720px` → 隐藏顶栏分段标签、显示底部导航，书册每页 6 张（3 列 × 2 行）；手机翻页箭头与页码移到书页下方，避开底部浮泡与照片右上角删除键。

---

## 改版流程（重要）

`album-shelf-demo.html` 是**唯一前端源文件**。改完它之后同步到合并插件的 `web/`：

```powershell
cd "D:\AI\comfy工作台\pc gallery"
D:\AI\ComfyUI_portable_TE_v260619\python_embeded\python.exe tools\gen_plugin.py   # 生成 ..\comfyui-WYGZT\web\style.css + app.js
D:\AI\ComfyUI_portable_TE_v260619\python_embeded\python.exe tools\gen_index.py    # 生成 ..\comfyui-WYGZT\web\index.html
```

脚本用 `__file__` 定位（`OUT = ROOT.parent / "comfyui-WYGZT" / "web"`），任意工作目录都能跑。
生成后**重启 ComfyUI** 生效；浏览器如果还显示旧版，强刷或改 `web\sw.js` 的 `CACHE` 版本号。

---

## 注意 / 已知坑

- **不要用 `collapse=1` 分页拉全量**：服务端 `has_more` 按原始行数算，但返回条数被折叠压缩，`offset+=limit` 会漏数据（实测 4184 张只拉到 1766 张）。所以统一 `collapse=0` 拉全量，前端按 `group_id / is_cover` 自行折叠（只显示封面）。组内成员从本地全量筛，秒开。
- **v2.0.0 修过一个分页重叠 bug**：`query()` 曾把 `LIMIT limit+1` 探针行一并返回（`limit=3` 回 4 条），导致 `offset += limit` 时每页重复上一页末尾一张；已在服务端截断为 `limit` 条，见 `comfyui-WYGZT\tests\smoke_routes.py` 的 `limit=3 恰返回 3` 断言。重启 ComfyUI 后生效。
- **`created_at` 是 UTC**：分日期必须按 `Asia/Shanghai` 转，否则归错册。
- **`/gallery` 不带尾斜杠**：插件版 `index.html` 已加 `<base href="/gallery/">` 修复相对路径，`/gallery` 与 `/gallery/` 都直接 200；`/gallery` → `/gallery/` 的 302 重定向仍未做（纯属可选优化，不影响使用）。
- **类名**：摊开书册用 `.spread-book`，书架书用 `.book`，别改回同名，否则会互相覆盖。
- **junction**：`custom_nodes\comfyui-WYGZT` 是 junction，指向 `comfyui-WYGZT\`；更新插件请改根目录 `comfyui-WYGZT` 源文件，重启 ComfyUI 生效。
- **源码不暴露**：`/gallery` 只放行 web/ 白名单 8 个文件，README、`*.py` 等一律 404。
- **大图卡左上角（已修）**：`openLightbox` 以前调用 `animateLbOpen`（WAAPI `fill: forwards`）。在用户截图里图片被冻结在缩略图首帧位置，而箭头/评分面板已在最终位置。现已删除 `animateLbOpen`、`LB_FROM_RECT` 相关位移动画，`openLightbox`/`resetLightbox` 打开时取消 `#lbImg` 残留动画并清空 fig 的 transform/opacity，关闭时 removeAttribute('src')。改前端源后记得重跑 `tools/gen_plugin.py`。

## 待办

- `/gallery` 加 302 尾斜杠重定向（可选）。
- 书架搜索、平板直接上传、批量评分/删除。
