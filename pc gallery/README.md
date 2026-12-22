# PC 相册 · ComfyUI Gallery

现代化浅色相册（Apple 风，墨绿/暖陶点缀）：左侧统计栏 + 瀑布流，可按日期 / 模型 / 评分分组，
大图查看器右侧信息栏展示生图参数。数据与 ComfyUI 相册后台（**`comfyui-WYGZT` 插件的 `/houtai/*` 接口**）互通，支持 PC 与平板/手机浏览器。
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
连不上 `http://127.0.0.1:8188` 会自动切到演示数据，界面完整可玩（含分组、评分、收藏、多选合并、组视图、大图参数信息栏；演示数据覆盖 Moss/Krea2/Qwen2.1/其他与 meta 参数）。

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
| GET | `/houtai/assets/meta?id=` | 大图生图参数：`resources`（checkpoint/lora+权重）、`params`、`prompt`、`negative_prompt` |
| POST | `/houtai/assets/rating` | 评分 `{ids, rating}`（0 = 清除） |
| POST | `/houtai/assets/fav` | 收藏 `{ids, fav}` |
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

- **左侧统计栏**：总张数、已评分、平均分（按已评分计）、收藏数、版本组数；模型分布（Moss / Krea2 / Qwen2.1 / 其他）与评分分布（5 星 → 未评分）条形图。视图切换：全部 / 收藏 / 未评分 / 回收站（带计数）。
- **瀑布流**：响应式多列瀑布流，分批渲染（首批 360 张，滚动续载），几千张不卡；舒适 / 紧凑两种密度（记忆偏好）。
- **分组切换**：按日期（`created_at` 是 UTC，按 Asia/Shanghai 归日，组头含星期/张数/平均分）/ 按模型（文件名识别 `moss`、`krea2`、`qwen2.1` 的各种写法如 `Qwen-Image-2.1`、`Qwen2_1`，不分大小写，多关键词按先出现者归类，卡片带模型徽标）/ 按评分（5 星 → 未评分）。
- **搜索与排序**：按文件名搜索（`/` 快速聚焦）；最新 / 评分排序。分组、排序、密度偏好存 `localStorage`。
- **评分**：卡片点星评分（再点同星清除，0 = 清除），大图内也可评分，键盘 `0–5` 评分；写入 `POST /houtai/assets/rating`，与 APP 互通。
- **收藏**：卡片/大图心形收藏，走 `POST /houtai/assets/fav`；左侧「收藏」快速视图。
- **删除 / 回收站**：只移入 `output/_trash`，绝不真删；回收站视图可查看、移回原目录。
- **版本组**：封面卡带 `⊞ N 张` 折叠角标，点开进组视图（返回相册、解散组）；大图内可设封面 / 移出此组 / 解散组。多选合并：工具条「⊞ 多选合并」→ 勾选 ≥2 张（或全选当前视图）→「合并成组」，折叠为一张封面；合并已有版本组时成员一并并入（服务端展开）。
- **大图查看器**：左右切换（按钮/方向键/滑动）、Esc 关闭、双击放大、下滑关闭；右侧信息栏调 `GET /houtai/assets/meta?id=` 显示生图参数——基座模型完整文件名（`resources` 中 `type=checkpoint`）、LoRA 逐条名称 + 强度（两位小数 + 强度条）、Seed / Steps / CFG / Denoise / Sampler / Scheduler / 尺寸、正向提示词全文 + 复制按钮（复制成功有反馈）、负向提示词折叠 + 复制。窄屏（≤860px）信息栏移到图片下方。meta 加载失败或图片无参数时信息栏优雅降级提示，不影响看图。
- **离线演示**：连不上后端自动切演示数据（含 Qwen2.1 与 meta 参数），离线也能预览完整界面与信息栏；后端连通但相册为空时显示空状态。
- **PWA**：manifest + service worker，可添加到平板/手机主屏。

## 界面与设计

- 浅色 Apple 风：暖纸底 `#F5F3EF` + 白卡片，墨绿 `#1F5C46` 与暖陶 `#C4622D` 点缀，**无蓝色**；模型徽标 Moss=墨绿、Krea2=暖陶、Qwen2.1=橄榄金、其他=灰褐。字体栈含中文字体。
- 布局：顶栏（品牌/连接状态/刷新）+ 左侧统计栏（sticky）+ 主区（sticky 工具条：分组/排序/密度/搜索/多选合并，瀑布流分组列表）。≤1080px 统计栏移到主区上方，≤720px 导航与搜索换行适配手机。
- 大图查看器为深墨绿灰舞台 + 右侧白色信息卡；≤860px 改上下布局（图上、信息下，整页滚动）。
- 旧版拟物书架/书册与 Lucian UX/UI 组件（暗色主题、底部导航等）已在本次重构中移除，统一为浅色界面；评分、收藏、删除/回收站、版本组、多选等能力全部保留。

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
- **junction**：`custom_nodes\comfyui-WYGZT` 是 junction，指向 `comfyui-WYGZT\`；更新插件请改根目录 `comfyui-WYGZT` 源文件，重启 ComfyUI 生效。
- **源码不暴露**：`/gallery` 只放行 web/ 白名单 8 个文件，README、`*.py` 等一律 404。
- **大图查看器**：不做缩略图→大图位移动画（旧版 WAAPI 动画在部分设备停在首帧会把图片缩在左上角），点开即居中显示完整大图，切换只换 `src`；关闭时 `removeAttribute('src')`。

## 待办

- `/gallery` 加 302 尾斜杠重定向（可选）。
- 平板直接上传、批量评分/删除。
