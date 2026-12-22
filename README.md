# comfy-workbench-android 项目交接说明（唯一权威文档）

> 最后更新：2026-12-20 · 当前版本 **v2.2.0 / versionCode 220** · 分支 `Comfy`（**始终未 push 到 fork**）
> 历史：v1.0（Comfy）= Apple 浅色改版：生成页提示词框多行 + 工作流下拉（选择/增加/修改）+ 参数设置 / LoRA 设置双卡 + 图像区 3dp 绿色进度线 + LoRA 单行（开关/缩略图/文件名/强度/删除）+ 黑蓝图标；版本号按用户指定为 1.0（从 1.4.2 降号），后续 2.0/2.0.1/2.1.2/2.1.3/2.2.0 演进见 §3.14 起与 §9。
> 工作区已于 2026-12-15 改名为 `comfy工作台` 并移动到 `D:\AI\comfy工作台`。
> 目的：另一个 agent 打开这一份文件，就能接着改，不用重新通读代码和历史聊天。

---

## 0. 30 秒速览

| 项 | 值 |
| --- | --- |
| 最新安装包 | `D:\AI\comfy工作台\comfy-workbench-2.2.0.apk`（16 MB，debug 证书签名，可与官方版共存需先卸载官方 0.6.0） |
| 源码目录 | `D:\AI\comfy工作台\comfy-workbench-android`（Kotlin + Jetpack Compose，单模块 `:app`） |
| 最新构建产物 | `comfy-workbench-android/app/build/outputs/apk/release/comfy-workbench-release.apk`（2026-12-20 实测 metadata：`versionCode 220 / versionName 2.2.0`，applicationId `com.mie.kreaworkbench.direct`） |
| 包名 / applicationId | `com.mie.kreaworkbench` / `com.mie.kreaworkbench.direct` |
| 上游基线 | `main` = `026593d` = `upstream/main`（官方 v0.6.0，GPL-3.0）；`origin` = 自己的 fork `wangyangsmile/comfy-workbench-android` |
| 单测 | **58 个测试类 / 397 例全绿**（`testDebugUnitTest`，2026-12-20 实测 failures=0 errors=0 skipped=0；纯 JVM，无设备） |
| 本机 ComfyUI | `http://127.0.0.1:8188` 运行中（2026-12-20 22:02 重启后加载统一插件，队列空闲）；程序路径 `D:\AI\ComfyUI_portable_TE_v260619\ComfyUI` |
| 相册插件（唯一） | `custom_nodes\comfyui-WYGZT`（junction → `D:\AI\comfy工作台\comfyui-WYGZT`，**v2.0.0**）：同时提供 `/houtai/*`（15 条，APP 与 PC 共用）、PC 相册 `/gallery` 与 ComfyUI 界面顶栏「相册」按钮（前端扩展 `js/gallery_button.js`，点击新标签页打开 `/gallery`）；旧 `comfyui-WYGZT-houtai`（实体目录）与 `comfyui-album-shelf`（junction）已合并下线，旧源码归档 `_archive\plugins-pre-merge-20261220\`。详见 `comfyui-WYGZT\README.md` 与 `pc gallery\README.md` |
| 设计参考 | 工作区根目录 `apple-design.md`、`apple-ref.jpg`、`ui-reset-mockup.html`（v3，当前 UI 严格按它对齐） |
| 记忆文件 | `.workbuddy/memory/2026-11-25.md`、`.workbuddy/memory/2026-12-15.md` |

**旧版 APK 和旧文档已全部清除，工作区只保留最新 `comfy-workbench-2.2.0.apk`；文档分工：本文件=工作台/APP 交接总览，`comfyui-WYGZT\README.md`=插件权威说明，`pc gallery\README.md`=PC 相册前端说明，`pc gallery\docs\2026-12-20-开发记录.md`=阶段 1–13 开发记录（阶段 13 = 2026-12-20 晚间一批修复/增强）。**

> 迁移残留：旧路径 `C:\Users\wangy\WorkBuddy\2026-11-25-14-21-24` 已清空，但目录句柄还被当前 WorkBuddy 进程占用，暂时删不掉；**关闭 WorkBuddy 后手动删掉这个空目录即可**（里面已无任何文件）。

---

## 1. 工作区文件说明

```
D:\AI\comfy工作台\
├─ README.md                        ← 本文件（唯一权威交接说明）
├─ comfy-workbench-2.2.0.apk        ← 当前最新安装包（唯一保留）
├─ comfy-workbench-android\         ← 源码（git 仓库，分支 Comfy）
├─ comfyui-WYGZT\                   ← 唯一 ComfyUI 插件源码（v2.0.0：__init__.py / houtai_db.py / houtai_server.py / gallery_server.py / js/（界面相册按钮扩展）/ web/ / tests/ / README.md）
├─ pc gallery\                      ← PC 相册前端源：album-shelf-demo.html（唯一源）、tools\gen_plugin.py + gen_index.py（生成到 comfyui-WYGZT\web\）、docs\、README.md
├─ _archive\plugins-pre-merge-20261220\ ← 合并前旧插件只读归档（comfyui-WYGZT-houtai + comfyui-album-shelf）
├─ 功能思维导图.html
├─ refs\                            ← 参考素材
├─ apple-design.md / apple-ref.jpg  ← Apple 设计规范参考（已读入设计决策，别改）
├─ design-claude.md / design-fujifilm.md / ui-themes-demo.html / ui-themes-v2.html ← 品牌主题设计参考
├─ ui-reset-mockup.html             ← UI 重置效果图 v3（当前界面基准，别改）
├─ _logs\                           ← ComfyUI 重启日志（comfyui-restart-*.log）
└─ .workbuddy\memory\               ← 会话记忆（按日期）
```

旧文档 `comfy-workbench-改造说明.md`、`comfy-workbench-android-评估报告.md`、`LoRA动态增删调-可行性分析.md` 的内容已全部合并进本文件，原文件已删除，不要再找。

---

## 2. 构建 / 测试 / 出包

### 2.1 命令（Git Bash）

```bash
cd "/d/AI/comfy工作台/comfy-workbench-android"

# 一条命令：单测 + 出 release 包（改完代码就用这条）
D=/c/Users/wangy/.gradle/wrapper/dists/gradle-9.3.1-all/6flhw97necxxm2i5hwyvw3gnl/gradle-9.3.1
"$D/bin/gradle.bat" testDebugUnitTest assembleRelease --console=plain

# 只编代码不打包（最快，~1 分钟）
"$D/bin/gradle.bat" compileDebugKotlin --console=plain

# 出包后复制为工作区最新版（改版本号后文件名要跟着换）
cp app/build/outputs/apk/release/comfy-workbench-release.apk ../comfy-workbench-2.2.0.apk   # 文件名随版本号改
# 校验版本
grep -A3 '"versionCode"' app/build/outputs/apk/release/output-metadata.json
```

> `./gradlew.bat` 有时会尝试下载而失败，直接用本机缓存的那份 Gradle（路径见上）最稳。
> **没有 `testReleaseUnitTest` 任务**（AGP 9 只为 debug 变体建单测），只能跑 `testDebugUnitTest`。

### 2.2 实测耗时（同一台机器，依赖已缓存）

| 场景 | 耗时 |
| --- | --- |
| 首次全量（含下载 ~380 MB 依赖） | 18 分 03 秒 |
| 改 Kotlin 代码 / 版本号（单测+出包） | 2–3.5 分钟 |
| 只改 `res/` 资源 | ~1 分钟 |
| 只 `compileDebugKotlin` | ~40–60 秒 |

**判据：碰 Kotlin 就 2–4 分钟；只改文案就 1 分钟。**

### 2.3 环境约束（踩空过的）

| 项 | 值 / 注意 |
| --- | --- |
| JDK | Microsoft OpenJDK 17.0.20（AGP 9.1.1 要求 17+） |
| Gradle | 9.3.1（wrapper 已锁） |
| Android SDK | `C:\Users\wangy\WorkBuddy\2026-08-25-16-19-33\android-sdk`；`local.properties` 指向它（**被 gitignore，新克隆要自己建**） |
| SDK 包 | `platforms;android-37.0`（**包名带 `.0`**，不是 `android-37`）+ `build-tools;36.0.0` |
| AGP / SDK | AGP 9.1.1 + compileSdk/targetSdk 37 + minSdk 26；AGP 9 内建 Kotlin，工程里**没有** `kotlin-android` 插件，不是漏了 |
| 关键依赖 | Compose BOM 2025.10.01、material3 1.5.0-alpha09、haze 2.0.1、OkHttp 4.12、Coil 2.7.0、media3 1.8.0、datastore 1.1.7、icons-lucide 1.1.0 |
| 中文路径 | 工程在 `D:\AI\comfy工作台`，**AGP 默认拒绝非 ASCII 路径**：`gradle.properties` 已加 `android.overridePathCheck=true`（勿删）；同时 `org.gradle.jvmargs` 的 `-Dfile.encoding` 必须是 **GBK**（不能改回 UTF-8，否则单测 55 个类全部 `ClassNotFoundException`，原因见 §8.1）。在别处调用用 `gradle.bat -p "D:/AI/comfy工作台/comfy-workbench-android" <任务>` |

### 2.4 升版本号

`app/build.gradle.kts` 里改 `versionCode`（+1）和 `versionName`。**文件注释里有历史乱码（非 UTF-8 字节），用 Python 二进制读写改**（`io.open(...,'rb')` + `bytes.replace`），不要用普通文本编辑器整体重存。改完把 APK 复制为 `../comfy-workbench-<新版本>.apk`，旧 APK 按用户要求**删除不保留**。

---

## 3. 功能现状与演进（当前 v2.2.0；3.1–3.7 为 v1.3.x 时点历史）

> **先看这里（2026-12-20 晚核实）**
> - **插件数量**：`custom_nodes` 里本项目只有 **1 个**插件 **`comfyui-WYGZT`**（v2.0.0，junction → `comfyui-WYGZT\`），同时提供 `/houtai/*`（15 条）与 PC `/gallery`（3 条）。旧 `comfyui-WYGZT-houtai` 与 `comfyui-album-shelf` 已合并下线并归档。2026-12-20 22:02 已重启 ComfyUI（队列空闲时），日志 `[comfyui-WYGZT] v2.0.0 routes registered: /houtai/assets/*, /houtai/groups/*, /gallery, /gallery/*`；23:01 因 `houtai_db.py` 改动再次重启（UTF-8 环境变量、队列空闲、原参数），线上实测 `/gallery` 200、`/gallery/app.js` 200（无 `animateLbOpen`）、`/gallery/houtai_db.py` 404、`/houtai/groups` 200、`query` 只返回图片（`source=output&collapse=0` 20 页 1939 张全为 `kind=image`、0 视频）。
> - **Android APP v2.2.0**（基线提交 `c6c2ad2`；2026-12-20 晚本次修改本地提交 `2428bdf`，工作树 clean，见 §3.17 / §9）：
>   - 底部导航 3 项：`DockTabOrder = [GALLERY, T2I, SETTINGS]`（相册 / 生成 / 设置）；「工作流（流）」入口在生成页顶部，不再占底栏。
>   - 外观只有两行：界面风格（Apple=GLASS / Claude / Fujifilm；`ThemeKind.CLASSIC` 仅作旧存储值兼容，无 UI 入口）+ 语言。
>   - 生成页：提示词框内四工具钮（全屏 / 清空粘贴 / 参数 / LoRA）+ 向上箭头发送胶囊；工作流入口居中、预览最大化；图生图/放大器补回输入与按钮；LoRA 栈可编辑（AusBoss / LoraManager 双方言）。
>   - 相册（只含 `output` 的**图片**，视频不读取不显示）：经插件 `/houtai/*`；按日分组瀑布流 + 日期折叠；多选三按钮（合并版本 / 下载到手机 / 移入待删除）贴底；版本组只露封面（绿标「多版本 · N」）、大图页版本条 + 心形设封面；待删除抽屉逐张移回；**APP 端大图页已恢复 1–5 星评分（2026-12-20 晚，`AssetApi.rate` → `/houtai/assets/rating`，与 PC 相册共用 `houtai.db`）**；仍无相册搜索、无文件夹浏览（收藏/搜索接口仍只在插件端/PC 用）。
>   - LoRA 库：查看器操作按钮统一白底黑字；发送到 LoRA 栈/复制语法改用真实文件名 `folder/文件名去扩展名`，不再发显示标题。
>   - 单测 `400 例全绿（0 失败 / 0 跳过，2026-12-20 晚实测）`；最新 APK `comfy-workbench-2.2.0.apk`（16,270,309 字节，已重出覆盖）。
> - 下文 §3.1–§3.7 是 v1.3.x 时点记录，很多已被 §3.8 之后与 §9 演进覆盖（如 4 tab、单 Apple 外观、Waxa），**只作历史参考**；插件接口契约以 §5.2 与 `comfyui-WYGZT\README.md` 为准。

### 3.1 底部导航（v1.3.0 时点：4 个 tab，`ui/components/Chrome.kt::BottomDock`；当前为 3 个，见上）

生成 / 工作流·库 / 设置 / 相册。54dp 高白底胶囊条（浅色 `immersiveGlass` 纯白），选中项 94% 白药丸 + 墨字，未选 titanium，图标 19dp/文字 9.5sp。**「模型」tab、提示词库、内置工作流、高级抽卡已全部删除**（模型/采样并入生成页齿轮弹层）。

### 3.2 生成页（`ui/screens/custom/CustomScreen.kt`）

- **页头**：仅「生成」26sp 大标题 + 右上 40dp 刷新玻璃圆钮。**没有**「ComfyUI · 已连接」小字（r1.3.0 删）。
- **预览卡**（`GenStage`）：白卡 `weight(1f)` 占满剩余高度；卡内圆角 12 预览 `Box` 再 `weight(1f)`。
  - 最近 12 张成品可左右翻页（`HorizontalPager`），右上角 `n / N` 半透明角标；点第几页就从第几张打开大图（`onPreviewClick: (Int) -> Unit` → `AppNav` `openViewer(ids, page)`）。
  - 生成中底部 3dp 细进度条（有进度定长填充，否则 `LinearProgressIndicator` 不定长）。
  - 参考图/视频槽 `RefSlotRow` 仅图生图工作流有，在预览区左下角。
  - 卡下 meta 行：`HH:mm · W × H · N 张` ｜ `seed`。
- **卡下方**：加载提示 / 文本结果 `TextResultCards` / 负向词 `CollapsibleCard`，整体封顶 240dp 内部滚动，不挤占预览。
- **底栏两行**（`ChromeFade` 包住）：
  1. `PromptPill` 独占全宽（46dp 高圆角 23 白底胶囊，右端 `Maximize2` 开全屏编辑 `promptExpanded`）；有多个提示词槽时右下角小字「其他提示词（N）」→ `promptOpen` 弹层。
  2. `[50dp 粘贴圆钮] 8dp [GenerateCapsule weight(1f)] 8dp [50dp 设置齿轮]`，三块等高 50dp、两端对齐。
  - 间距规范：提示词→生成行 10dp；生成行→导航条 10dp（`padding(bottom = LocalExtraBottom.current - 14.dp)`，其中 `LocalExtraBottom = 88dp + navBottom`，dock 顶距屏底 64dp+nav）；左右外边距统一 13dp（与 `BottomDock` 一致）。
  - **没有**基座模型快捷胶囊、**没有** `modelSheet`（r1.3.0 删，模型切换在齿轮弹层 ②）。
  - 粘贴钮 = 清空主提示词槽并写入剪贴板文本（`clearAndPaste`）。
  - 生成按钮 `GenerateCapsule`（`ui/screens/gen/GenWidgets.kt`）：墨色渐变 `#222228→#111114`、50dp 高圆角 26、`Sparkles`、禁用 `#A7A8AE`；生成中显示状态/副行/进度；长按或排队时点按弹取消确认。
- 失败任务在底栏显示醒目错误条（可点开 `ErrorDetailDialog`，原文折叠）。

### 3.3 齿轮弹层（`paramsOpen`，实色 `GlassBottomSheet`）

标题「更多设置」+ `SheetCloseButton`（30dp 玻璃圆钮 X）；分组小标签 `SheetGroupLabel(text)`（**无序号**，r1.3.0 删掉 1–5 黑底白字圆），每组内嵌 `GlassCard(padding=12)`：

1. **即时预览** 开关（`vm.setLivePreview`）
2. **模型**：`modelHead`（tier<4：扩散/CLIP/VAE/LoRA 开关）→ `loraExtra` → `modelTail`；缓存陈旧/加载/空态提示
3. **LoRA 栈**（`stackNodes.isNotEmpty()` 才显示）：`LoraStackSection`（增删/调序/强度/搜索式目录树选择）
4. **尺寸和张数**：`sizes` 的 `SpecRow` + `BatchPicker(showTen=false)` + 超限/总数提示；有 `kwb_gen` 的 int/float 视频参数卡
5. **其他内容**：采样参数 `paramSpecs` → 种子 → 高级折叠 → 「恢复默认」行（点击先 `confirmRestore` 确认）

### 3.4 设置 → 外观与语言（`SettingsPages.kt::AppearancePage`，`ui/theme/ThemeStyle.kt`）

- 只剩两行：**界面风格**（唯一 chip：**Apple**，`style_glass` 值已改为 `Apple`）和 **语言**（跟随系统 / 中文 / English，切换需重启确认）。
- **经典主题的 UI 设置已全部删除**（主题/动态取色/纯黑深色行都不再显示）；**模糊效果开关整行删除**（`AppearanceRow` 枚举只剩 `STYLE`、`LANGUAGE`；`appearanceRows()` 恒返回这两项）。
- 代码里的 `ThemeKind` / `resolveThemeKind` / `isClassic()` **保留**做旧存储值兼容；若老用户存过 `classic`，点一下 Apple chip 会写回 `glass`。
- 深色主题**暂不继续改造**（用户：暂时不加深色主体）。
- 存储与缓存 → `CacheManagementSheet`（清缓存会同时清掉相册缩略图缓存）。

### 3.5 相册 tab（v1.3.0 时点，走 Waxa 资产接口——已过时，现走 `/houtai`）

- 页头：小字 `ComfyUI · output` + 26sp 标题；右侧 40dp 玻璃圆钮：待删除（`Trash2`，仅 `READY` 时显示）/ 多选 / 刷新。
- **按日期分组瀑布流**（`LazyVerticalStaggeredGrid` 2 列，13dp 边距/8dp 间距/圆角 16）：`StaggeredGridItemSpan.FullLine` 日期标题——今天 / 昨天 / 本地化日期（`FormatStyle.MEDIUM`），无时间归「更早」；按 `createdAt` 本地时区 `yyyy-MM-dd` 判组。
- **本地缩略图缓存**（r1.3.0，a 线，不改插件）：`util/GalleryThumbCache.kt`，`filesDir/gallery_thumbs/<MD5(id|size|filename)>.jpg`（最长边 360px，JPEG 82）。`AssetGalleryModel.thumbModel()` 有本地返回 `File`，否则返回网络 URL；`AssetCell`/`TrashCell` 的 AsyncImage `onSuccess` → `drawable.toBitmap()` → `vm.cacheThumb()` 落盘，`thumbEpoch` 触发重组切到本地文件。请求必须 `.allowHardware(false)`。`CacheManager.clearAll()` 一并清空目录，`usedBytes()` 计入其大小。
- **多选**：点图/长按进入选择；底部工具条：左「下载到手机」（`downloadSelected` → `Pictures/ComfyWorkbench`，`util/Album.kt`），右「移入待删除 · N」（`moveSelectedToTrash`，确认后 `POST /houtai/assets/move folder=_trash`；历史上为 `/waxa/assets/move`）。
- **待删除抽屉**（r1.3.0）：页头 `Trash2` 圆钮 → `vm.openTrash()`（`api.page(0, 200, folder = "_trash")`）；`TrashPane` 两列网格，每格底部「移回」胶囊 → `vm.restoreFromTrash()`。
  - 原目录记录在 `SharedPreferences("gallery_trash_origin")`（`id → 原 subfolder`）：App 内移入时写入，移回时作为 `folder` 传回；外部移入的没有记录，回落为「原 subfolder 去掉 `_trash` 段」（通常空串 = output 根目录；自研后台 `folder=""` 即根目录）。
  - 移回成功即从抽屉摘除并删 origin 记录；`BackHandler` 同时处理 `trashMode`。
- 分页：每页 60（`GALLERY_PAGE_SIZE`），服务端不隐藏 `_trash`，主列表客户端过滤 `inTrash`；整页被滤空时 `loadMore` 最多连翻 3 页。

### 3.6 大图页（`AssetViewerScreen.kt` + `RemoteZoomImage.kt`）

- 打开时快照列表；`HorizontalPager` 左右滑；`RemoteZoomImage` 双指缩放/放大拖动/双击，单指未放大时手势让给 pager。
- 顶栏（不压图）：返回 40dp 玻璃圆钮 + 居中 `当前 / 总数`。
- 图片放在圆角 22 的 stage 卡（air 渐变 / 深色暗渐变），四周 13dp 留白。
- `MetaStrip` 42dp 玻璃胶囊：基座 chip ｜ LoRA × n ｜ 提示词摘要（右对齐）｜ 30dp 复制圆钮；点击开 `MetaSheet` 完整参数（提示词/负向/基座/LoRA/采样参数）。
- 底部：左「下载到手机」= Jade `#1A9E6F` 底白字；右「移入待删除」= 玻璃胶囊 + `GlassDanger`(Ember)。
- **邻页预取**（r1.3.0）：`LaunchedEffect(pager.currentPage, list.size)` 预取 ±1 页 `ensureMeta`，并把 ±1 页图片 URL 用 `ctx.imageLoader.enqueue(ImageRequest(...).memoryCachePolicy(CachePolicy.DISABLED))` 只写入 Coil 磁盘缓存（不进内存，避免大图 OOM）。

### 3.7 核心定制：LoRA 栈可编辑（v0.6.0 起的基础能力，别改坏）

- 支持两种节点方言：**AusBoss**（`AUSBOSS_NODES_LoraLoader`，`loras` 是 JSON 字符串）与 **LoraManager**（`Lora Loader (LoraManager)`，`loras` 是对象 `{"__value__":[…]}`，并有派生字段 `text`）。
- 支持：开关行 / 改强度 / 增行（弹层搜索 + 目录树逐级展开）/ 删除 / 上下移 / 整组开关 / 提交时整串替换。
- 数据流：`CustomModel` 状态 → `persist()`（300ms debounce）写 `kwb_lora_stack` 到 `WorkflowStore.lastValues` → 点生成时 `submit()` 组装 `loraStacks` → `buildCustomBody` 带 `kwb_lora_stack` → `applyLoraStacks(wf, loraStacks)` 在 `applyLoraStates` **之后**写回每份图 JSON。
- **铁律**：方言只看现有值形态不看类名；非法原文 `parseStackRows` 返回 `null` 只读不覆盖；`loras` 被连线时只读；写回 `else -> continue` 不猜。
- 详细契约见 §5.1。

### 3.8 三套界面风格（Apple 默认 + 品牌主题 Claude / Fujifilm，v1.3.2 起）

> 设计稿：`ui-themes-v2.html`（同目录，双击可看）；规范：`design-claude.md` / `design-fujifilm.md`。
> 外观与语言页可选三种：Apple（默认 GLASS）/ Claude / Fujifilm，选中即刻生效（存 `uiStyle`）。

- **分层**：`ui/theme/Kit.kt` 是唯一 token 出口（`kitKind()/isClaude()/isFuji()/isBrandKit()`、`kitPaper/kitCard/kitSunk/kitInk/kitInk2/kitInk3/kitHairline/kitAccent/kitDanger/kitBody/kitBodyOn`、`kitCardShape/kitSheetShape`、`kitSerif/kitNumeric`）。
  `ui/components/KitUi.kt` 是品牌组件：`KitPageHeader`（宋体/黑体标题 + 眉题）、`KitCard`、`KitSectionLabel`、`KitButton`、`KitStamp`（Fuji 绿盒面张数戳 `12 EXP`）、`KitBlackPlate`（哑黑顶盖 + 滚花）、`KitKnurl`、`KitChip`、`KitIconKey`、`KitSpark`（Claude clay 星芒）、`kitAfFrame`（Fuji 绿色对焦框）、`kitBoxRule`（绿盒底双细线）、`kitSwitchColors()`。
- **分支策略**：`isClassic()` 仍表示「非 Apple」（CLAUDE/FUJI/旧 CLASSIC 都 true），因此老组件自动走无玻璃的实底 Material 路径；品牌差异必须另行用 `isBrandKit()/isClaude()/isFuji()` 判断，**别用 isClassic() 当品牌判断**。
- **Apple 版式零回归**：`BottomDock`（Claude 仅图标纸底条 52dp；Fuji 24dp 黑片边齿孔刻字 + 56dp 相纸条 + 红 ▲）、`immersiveGlass`（品牌直接给实面不模糊）、`GlassCard`（Claude 白卡 r16 / Fuji 哑光 r3）、`GlassAlertDialog`（Claude 白卡 r20 宋体标题 / Fuji 纸卡 r4 墨边）、`GlassBottomSheet`（Claude r22 纸面 / Fuji r14 相纸）、`GroupedList`（品牌一组一张 KitCard + 发丝线分割）、`glass*Colors`（开关/滑块/勾选/芯片按品牌）。
- **逐屏改造**：
  - 生成页 `CustomScreen`：品牌页头（Claude 宋体 29 + 圆角「流」键；Fuji 27 粗体 + `NN EXP` 戳 + 方框「流」键，v1.3.3 起原刷新钮已换成「流」入口）；预览卡（Claude 白卡 r16；Fuji 相纸框 + 绿对焦框 + 接触印样条 28dp 当前墨框）；meta 行衬线/等宽字体；底栏 `BrandBottomBar`（Claude 白卡 composer：放大/粘贴/设置圆键 + 墨黑发送胶囊 + 宋体状态行；Fuji 哑黑机身条：滚花 + 提示词 + 方键 + 绿盒面生成键 + 绿进度线）。错误条、其他提示词、进度都保留。
  - 参数弹层 `paramsOpen`：主题卡片/分组标签/开关自动跟随；标题 Claude 宋体、Fuji 粗体。
  - 外观与语言 `AppearancePage::BrandAppearance`：Claude 纯文字分段 + 样张卡（宋体当前风格名 + clay/墨/纸三圆点 + 说明，字体 `fontFamily=Serif`）；Fuji 胶片模拟刻度转盘（三档 + 红 ▼）+ 绿色盒面 CURRENT STYLE + `PAPER/BODY/GREEN` 色值规格表 + 语言机械键。Apple 保留原 FilterChip 版。**v1.3.3 修：Fuji 三档补上 `clickable { onPickStyle(kind) }` 与 40dp 热区，切到 Fuji 后能点回 Apple/Claude。**
  - 工作流/库 `LibraryScreen`：Claude 当前行 clay 星芒 +「当前」；Fuji 帧号 `01A…` + 当前行绿对焦框（浅绿底 + 绿边）+ `ON`。
  - 设置首页 `SettingsHome`：Fuji 顶部绿色盒面 `COMFYUI SERVER`（地址等宽 + ON/LIVE），其余入口在 KitCard；Claude 走 KitCard 分组 + 宋体标题。
  - 相册 `AssetGalleryScreen`：Claude 宋体标题/日期组头、圆钮下沉底、r12 格 + 墨色圆勾选、多选条=墨黑下载+白底移入；Fuji 刻字副标 + `NN EXP` 戳、r3 硬边格（1dp 墨边）、方块绿勾选、黑片条多选条（`N SEL` 绿戳 + 绿盒下载 + 描边移入）、待删除「移回」纸标签。
  - 大图 `AssetViewerScreen`：Claude 白卡装图 r16 + 内圆图 r10、宋体页码、白卡参数条（KitChip）、墨黑下载 + 白边移入；Fuji 相纸框 + 绿对焦框、`◀ 03 / 38` 等宽页码 + 红 ▲、哑黑 EVF 参数条、绿盒下载；`BrandMetaSheet` Claude=宋体提示词 + 衬线强度 + 账本键值卡，Fuji=`SPEC SHEET` 黑顶盖 + 刻字标签 / 等宽读数。Apple 保留原 MetaStrip / MetaSheet。
  - 首次引导 `OnboardingScreen::BrandOnboarding`：Claude 宋体问句 + 01/02 白卡 + 墨黑开始；Fuji 眉题 + 第 1 步哑黑顶盖卡 + 第 2 步纸卡 + 绿盒开始。
- **本次功能改动（用户指定）**：大图页点「移入待删除」**不再弹二次确认**，直接 `vm.moveOneToTrash(id)`（只有移到电脑 `output/_trash`，回收站可移回）；相册多选的「移入待删除 · N」仍保留一次确认。`viewer_delete_title` 字符串/确认框代码已从大图页删除。
- **底栏预留高度**（`AppNav::HomeLayer` 的 `dockBase`）：Fuji 104dp、Claude 76dp、Apple 88dp；`BrandBottomBar` 与相册工具条用 `LocalExtraBottom - 14dp` 定位。改 `BottomDock` 高度时务必同步。
- **根背景**：`AppNav` 对品牌主题铺 `Box(fillMaxSize().background(pageBackground()))`（纸面），**不挂照片壁纸 `ImmersiveBackdrop`、不走 AirBackdrop**。

### 3.9 v1.3.3 交互修正（真机反馈）

- **Fuji 主题切不回去**：`SettingsPages::BrandAppearance` 的 Fuji 刻度盘三档原先只画文字，既没有 `clickable` 也没有点击高度。现给每档 40dp 热区 + `onPickStyle(kind)`。
- **底栏三项**：`Chrome.kt` 新增 `DockTabOrder = [GALLERY, T2I, SETTINGS]`，Apple/Claude/Fuji 三套 dock 都遍历它；`WORKFLOWS` 保留在枚举里但不再进底栏，停在该页时底栏「生成」保持高亮（`dockTabSelected`）。
- **转场方向**：`AppNav::tabContentTransform` 改按 `dockTabPosition`（底栏视觉顺序）判左右，不再用枚举 ordinal——`GALLERY.ordinal=3`，按 ordinal 算方向会和视觉相反。
- **「流」入口**：`tab_library` 文案改「流」/Flow；`CustomScreen::GenStage` 顶部刷新钮换成 `GenFlowKey`（三主题各一形态，都显示「流」字），点击 `nav.tab = AppTab.WORKFLOWS`。`onRefresh` 参数已从 `CustomScreen`/`GenStage` 删除；`vm.refreshAll()` 方法仍在，但当前没有页头刷新入口，别再传 `onRefresh`。
- **预览不裁切**：`GenStage` 主预览（liveFrame 与成品 `AsyncImage`）由 `ContentScale.Crop` 改 `Fit`；接触印样条、参考图槽的缩略图仍是 `Crop`（缩略图需要填满）。大图页 `RemoteZoomImage` 未动。
- **版本**：`versionCode=136 / versionName=1.3.3`，构建与测试命令不变。

### 3.10 v1.4.0 自研后台插件与相册增强

- **摆脱 waxa**：相册不再依赖 ComfyUI-Waxa-Studio。自研插件现统一为 `D:\AI\ComfyUI_portable_TE_v260619\ComfyUI\custom_nodes\comfyui-WYGZT`（junction → 工作区 `comfyui-WYGZT\`，v2.0.0），接口在 `/houtai/*` 与 PC `/gallery`。**部署/改代码后必须重启 ComfyUI**，启动日志出现 `[comfyui-WYGZT] v2.0.0 routes registered: /houtai/assets/*, /houtai/groups/*, /gallery, /gallery/*` 才算成功（2026-12-20 已重启验证；历史上 2026-12-17 的旧插件部署未重启导致 404 的问题已不复存在）。
- **数据分层**：ComfyUI 自带 `user/comfyui.db` **只读**（assets / asset_contents）；自研 `user/houtai.db` 读写（`houtai_meta` 存评分/分组归属，`houtai_groups` 存分组表）；生成参数从 PNG 的 tEXt 块纯标准库解析（复用 `提示词展示/comfy_png_params.py` 逻辑，不依赖 PIL）。ComfyUI 升级不会冲突。
- **App 端**：`AssetApi` 全面切到 `/houtai/*`；`AssetApi.filteredPage()` 支持 folder/q/rating/group_id 过滤；新增 `folders()/setRating()/groups()/createGroup()/addToGroup()/removeFromGroup()`。
- **相册新功能**：`AssetGalleryScreen::GalleryNavBar` 提供文件夹逐级浏览（面包屑 + 快捷格）、评分筛选（循环 0→5→未评分）、分组列表、文件名搜索；多选工具条加 1/3/5 星快捷评分与「合并为一组」；`AssetViewerScreen` 顶栏加评分键和「移出组」（组内移除只摘关系不删文件）。
- **工作流管理**：`ImportedWorkflowMeta` 加 `group` 字段（持久化到 index.json）；`LibraryScreen` 加按名称/导入时间/分组排序、分组折叠、长按菜单「设置分组」。
- **生成页**：`GenFlowKey` 文案「流」→「工作流」，34dp 方钮放宽为 78×38dp 胶囊/方键。
- **版本**：`versionCode=137 / versionName=1.4.0`。

### 3.11 v1.4.1 修复参数回退 / 版本组重做

- **参数回退修复**：v1.4.0 自研插件的 `houtai_db.meta()` 只认 `CheckpointLoader` 与简单 `LoraLoader`，而主力工作流是 `UNETLoader` + `Lora Loader (LoraManager)`（`loras` 为 Python 字面量字符串）+ `Text Concatenate` 拼接提示词，导致相册/大图页基座、LoRA、强度全空。重写解析：`_PromptGraph` 跟连线递归取文本（文本拼接、条件透传、去 `<lora:…>` 标签），KSampler 正/负 conditioning 反查正负提示词与 seed/steps/cfg/尺寸；`_extract_resources` 识别 Checkpoint/UNET/GGUF 与 LoraManager/rgthree/经典 LoRA 节点并统一 `\` → `/`。App `MetaStrip` 基座名改用 `AssetResource.displayName`。
- **删除文件夹浏览**：按用户反馈「点击无法查看里面的图，该功能删除」，移除 `GalleryNavBar` 的文件夹面包屑/按钮/快捷格与 `AssetGalleryModel.folderPath/folders/openFolder/goUp`。新工具条 `GalleryToolsBar` 只保留评分筛选与搜索；服务端评分 `1..5` 改为「至少 N 星」（`>=`）。
- **多选工具条不再重叠**：根因是 `AnimatedVisibility` 内容直接并列两个 `Row`（它像 Box 叠放），评分/合并条压在下载/待删除上。改为 `Column(spacedBy(6))`：第一行快捷条（1/3/5 星 + 「合并版本」），第二行原下载/待删除工具条（三套主题不变）。
- **版本组按正确语义重做**：相册多选 ≥2 张 → 点「合并版本」→ 无命名/无确认，第一张作封面；列表只显示封面一张，封面底部绿色标注 `多版本 · N`。点开封面 → 大图页 `groupMode`：上方大预览，下方 `VersionStrip` 缩略图条（左右滑动或点缩略图切换），顶栏心型按钮设为封面（红色实心=当前封面），底部「移入待删除」把当前图移入 `_trash`。服务端：`query` 默认折叠版本组（`is_cover` / `group_count`）；新增 `POST /houtai/groups/cover`、`GET /houtai/groups/members` 返回全部成员（封面排第一）；移入 `_trash` / 移出组后成员不足 2 张自动解散，封面走了自动把第一张提为封面。
- **插件**：当时在旧 `comfyui-WYGZT-houtai` 的 `houtai_db.py`、`houtai_server.py` 已更新（2026-12-20 起并入 `comfyui-WYGZT`）；**需重启 ComfyUI 生效**。清掉了此前测试留在 `user/houtai.db` 的测试分组。
- **版本**：`versionCode=138 / versionName=1.4.1`；APK `D:\AI\comfy工作台\comfy-workbench-1.4.1.apk`。

### 3.12 v1.4.2 修复删除落点 / 移除评分与搜索 / 多版本组再合并

- **删除没进 `_trash`（严重 bug）**：`houtai_db.py::move()` 用了 `_rel(folder)`，而 `_rel` 会把路径里的 `_trash` 段丢掉 → `folder="_trash"` 变成空串 → 文件被挪到 `output` 根目录。新增 `_move_rel()`（保留 `_trash`）用于 `move`；同时修复 `query(folder=…)`：改用前缀 `substr(ac.path,1,?)=?` 匹配（Windows DB 路径是反斜杠，旧 LIKE + ESCAPE 反斜杠永远匹配不到 `_trash`）。回收站抽屉与新删除现在都落在 `output/_trash`，移回逻辑保持不变。
- **删除评分系统（仅 App 端）**：App 端移除 `AssetGalleryModel` 的 `ratingFilter / rateOne / rateSelected`、相册工具条的 1/3/5 星快捷评分、大图页顶栏评分星、`AssetApi.setRating`、`RemoteAsset.rating`；**插件端仍保留 `/houtai/assets/rating`**（供后来加入的 PC 相册架做 1–5 星评分）、`query` 的 `min_rating` 与响应 `rating` 字段（`houtai_meta.rating` 由 PC 网页读写；当前 APP 不调用）。
- **两个多版本组继续合并**：服务端 `group_create` 先用 `expand_group_ids()` 把选中的组封面展开成整组成员，再建新组并迁移全部成员，旧组自动解散。App 端无需改动（仍传选中的封面 id）。
- **取消相册搜索**：移除 `GalleryToolsBar`（搜索框/搜索按钮）、`searchQuery / setSearch / submitSearch`、`AssetApi.filteredPage` 的 rating/q 参数（只保留 limit/offset）。相册顶部恢复为仅页头按钮。
- **版本**：`versionCode=139 / versionName=1.4.2`；APK `comfy-workbench-1.4.2.apk`。

### 3.13 v1.0（Comfy 分支）Apple 浅色改版

- **分支**：从 `feat/lora-stack`（`93f3b2a`）新建本地分支 `Comfy`，未 push。
- **黑蓝自适应图标**：`res/drawable/ic_launcher_foreground.xml` 重写为深蓝圆角瓷砖（`#101C36→#05080F` + `#3B82FF` 细描边）+ 蓝色渐变 C 环 + 四角星，`ic_launcher_monochrome.xml` 同步为同形单色；`values/colors.xml` 的 `ic_launcher_background` 由 `#FFFFFF` 改为 `#070B13`。注意：带 `<aapt:attr>` 的 `<path>` 不能再写同名的 `android:fillColor` 属性，否则 `mergeResources` 报 `Cannot find attribute fillColor`。
- **生成页 Apple 分支重排**（`CustomScreen.kt`）：提示词改为 `ApplePromptBox`（`BasicTextField` 2–4 行 + 工作流名下拉 + 38dp 墨色发送圆钮；`generating` 时圆钮内为白色方块、长按弹取消确认、点按暂停/继续；`submitting` 时显示 `...`）。工作流下拉复用 `WorkflowStore.workflows`，条目含当前勾选、增加工作流（跳转 `AppTab.WORKFLOWS`）、修改工作流（`Overlay.WorkflowCustomize(id, Source.MODE_EDIT)`），切换用 `nav.pickWorkflow(id)`；`AppNav.kt` 的 `TabPager` 新增 `allWorkflows` 及 4 个回调参数传入 `CustomScreen`。原粘贴圆钮 / `GenerateCapsule` / 齿轮在 Apple 分支不再显示。
- **两张设置卡 + 独立弹层**：提示词框下为「参数设置」「LoRA 设置」两张 `AppleSettingCard`（参数副标题「尺寸 · 步数 · CFG」，LoRA 副标题「N / M 开启」）。「更多设置」弹层移除 LoRA 区；LoRA 设置独立弹层 `loraOpen` 内含 LoRA 栈区块与 `loraExtra`，空时显示 `lora_stack_empty_rows`。
- **GenStage**：Apple 下进度条改绿色 `#1A9E6F`（仍在图像区底部 3dp），隐藏时间/尺寸/seed 小字（仅品牌主题保留）。
- **LoRA 行**（`SpecRows.kt::StackRowItem`）：单一横行 = `Switch` + 30dp 首字母占位缩略图 + 文件名（`modelFileName`，缺省 `lora_stack_no_file`）+ 58dp 强度输入框（`KeyboardType.Decimal`，可输负值，`setStackStrength` 仍限制 ≤8 字符、`LoraStack` 侧夹紧 ±10）+ 28dp 删除按钮；移除上移/下移按钮；`forEachIndexed` 改 `rows.forEach { key(row.id) { ... } }`。LoRA 栈序列化与负值测试不变。
- **设置页**：App 设置中本无「生成后保存到相册 / 自动增强提示词」开关（那是网页预览里的），无需改动。
- **新增字符串**（中英双份）：`apple_param_settings`、`apple_lora_settings`、`apple_params_hint`、`apple_lora_hint`、`apple_workflow_add`、`apple_workflow_edit`、`apple_workflow_choose`、`apple_workflow_builtin`、`apple_workflow_imported`。
- **验证**：`compileDebugKotlin` 通过；`testDebugUnitTest` 381 例全绿；`assembleRelease` 通过（`versionCode 140 / versionName 1.0`）。真机未测。
- **已知限制**：工作流没有 LoRA 缩略图数据，缩略图为首字母占位；`UpdateChecker` 上游地址仍指向原仓库，版本降到 1.0 后自动/手动更新检查会一直提示上游 1.4.x 有新版本（本轮未改，见 §11）。
- **版本**：`versionCode=140 / versionName=1.0`（用户指定 1.0）；APK `D:\AI\comfy工作台\comfy-workbench-1.0.apk`（旧 1.4.x APK 已删）。

---
---

### 3.14 v2.0

- **生成页提示词框**（`CustomScreen.kt::ApplePromptBox`）：去掉框内工作流下拉（工作流入口只保留页头「工作流」）；底行左侧 4 个 44dp 圆形工具钮（全屏编辑 → `promptExpanded`、清空并粘贴 → `clearAndPaste`、参数设置 → `paramsOpen`、LoRA 设置 → `loraOpen`）；右侧发送钮改为 64×44dp 墨色胶囊 + `Lucide.ArrowUp`（生成中白方块 / 提交中 `...` / 长按取消逻辑不变）。`PromptToolButton` 与发送胶囊等高。
- **LoRA 强度负数**：`SpecRows.kt` 两处强度输入框 `KeyboardType.Decimal` → `KeyboardType.Ascii`（Decimal 软键盘无负号键，逻辑层原本已允许 `-` 且夹紧 ±10）。
- **相册多选工具条**（`AssetGalleryScreen.kt`）：合并版本 / 下载到手机 / 移入待删除 三按钮统一大小并排一列；Apple 主题用 `MultiSelectPill`（44dp 等宽胶囊）；Claude / Fuji 用三枚等宽 `KitButton`；移除原先独立的合并版本 NavChip 快捷条。
- **版本**：`versionCode=200 / versionName=2.0`；APK `D:\AI\comfy工作台\comfy-workbench-2.0.apk`（旧 1.0 APK 已删）。
- **验证**：`testDebugUnitTest` 381 例全绿（55 类）；`assembleRelease` 通过；真机未测。

---

### 3.15 v2.0.1

- **生成页精简**（`CustomScreen.kt`）：删掉底部「参数设置 / LoRA 设置」双卡与 `AppleSettingCard`；参数与 LoRA 只从提示词框内工具钮进入；`GenStage`（weight 1f）吃掉省下的高度，提示词框下移、预览区更大。
- **图生图补齐提示词输入与生图按钮**：图生图与文生图共用 `CustomScreen`，之前缺输入框是因为 PC 端成对导入的 definition 用 `textarea / seed / image / sizes` 类型名，App 过滤 `text / prompt_pool` 落空。`Specs.type()` 统一映射别名（`textarea/prompt→prompt_pool`、`seed→int_random`、`image→file:image`、`sizes→image_sizes`）；主提示词改为从全部非负向提示词槽里按 `mainPromptKey()` 取，不再按 tier 排除 `advanced`。
- **相册多选工具条**：贴近底部导航条（`bottom = bottomInset - Apple 12dp / Claude·Fuji 16dp`，最少 8dp）；配色：合并黄底白字 `#E3B02B`、下载绿底白字 `#35A55B`、移入待删除白底红边框红字（`GlassDanger`）。`MultiSelectPill` 改纯色胶囊；`KitButton` 增加可选 `bgColor/fgColor/borderColor`，Claude/Fuji 分支同样应用。
- **版本**：`versionCode=201 / versionName=2.0.1`；APK `D:\AI\comfy工作台\comfy-workbench-2.0.1.apk`（旧 2.0 APK 已删）。
- **验证**：`compileDebugKotlin`、`testDebugUnitTest` 381 例（55 类）全绿、`assembleRelease` 通过；真机未测。

---

### 3.16 v2.2.0（统一更新 #1–#4）

- **#1 返回手势**：`ui/nav/BackPolicy.kt`（`decideBack` 纯函数）+ `AppNav.kt` 根级 `PredictiveBackHandler` 常开；生成页自管弹层（参数/LoRA/全屏提示词/工作流下拉等）先关，非生成 tab 返回生成 tab，生成 tab 2 秒内二次侧滑才退出并 toast；新增 `BackPolicyTest.kt`。
- **#2 LoRA 库**：`data/loras/LoraManagerApi.kt` + `ui/screens/lora/LoraLibraryModel.kt` / `LoraLibraryScreen.kt`；生成页顶栏「相册」旁新增 LoRA 库入口（`Overlay.LoraLibrary`）；两列网格、搜索（名称/标签/触发词模糊）、按使用次数高/低排序、文件夹树与新建/删除/移动、收藏（`save-metadata`）、详情（触发词复制、Civitai 外链）、卡片「+」加入当前工作流 LoRA 栈（`CustomModel.addLoraToStacks` 等）、复制 `<lora:name:weight>`；插件不可用时提示错误并保留原 `LoraTreePicker`。`LoraManagerApiTest.kt` 覆盖解析/文件夹树。
- **#3 相册只含 output**：App 侧 `AssetApi.filteredPage()/pagePath()` 带 `source=output` 并在解析时兜底过滤；服务端 `comfyui-WYGZT/houtai_db.py::query()` 加 `source` 前缀过滤、`houtai_server.py::query_assets()` 透传（当时在旧 `comfyui-WYGZT-houtai`，现已合并）。
- **#4 相册按日分组折叠**：`AssetGalleryScreen.kt` 日期组头右侧折叠按钮（`Lucide.ChevronDown/ChevronRight`），折叠状态存 `AssetGalleryModel.collapsedDays`。
- **版本**：`versionCode 220 / versionName 2.2.0`；APK `D:\AI\comfy工作台\comfy-workbench-2.2.0.apk`（旧 APK 已清）。
- **验证**：`testDebugUnitTest` 全绿（含新增 `BackPolicyTest`、`LoraManagerApiTest`）；`assembleRelease` 通过；真机未测。

### 3.17 v2.2.0 增量（2026-12-20 晚，用户 22:31 五项；版本号未变）

- **相册不读取视频**：插件 `houtai_db.py` 的 `query()` 只保留 `IMAGE_EXTENSIONS`、`folders()` 只统计图片、`group_members()` 过滤 `_media_kind=="image"`；APP `RemoteAsset.isImage` 同步排除 `.mp4/.webm/.mov/.mkv` 与 `video/` mime 兜底，`showInAlbum = !inTrash && source==output && isImage`。重启 ComfyUI 后实测全量 20 页 **1939 张全部 `kind=image`、0 视频**。文件不删不移动。
- **APP 相册评分**：`AssetApi.rate(ids, rating)` → `POST /houtai/assets/rating`；`RemoteAsset` 新增 `rating/fav` 解析；`AssetGalleryModel.rate()` 写库成功后同步 `items/trashItems`；`AssetViewerScreen` 底部元信息上方新增 `RatingStrip`（5 星、`n / 5`、未评分提示、Toast「已评 n 星」，适配 Claude/Fuji 白卡与 Apple 沉浸玻璃）；双语文案 `gallery_rate_*`。与 PC 相册共享 `houtai.db`。
- **LoRA 查看器按钮白底黑字**：`LoraLibraryScreen.kt` 的 `DetailBody` 所有 `KitButton` 显式 `primary=false, bgColor=Color.White, fgColor=Color.Black, borderColor=0xFFD0D0D0`，所有 `TextButton` 用 `ButtonDefaults.textButtonColors(contentColor=Color.Black)`；加载更多/详情重试/错误重试/对话框按钮一并改；GLASS/CLAUDE/FUJIFILM/CLASSIC 下都白底黑字。卡片「+」按钮（原本黑/绿底白图标）保持原样。
- **LoRA 发送/复制用真实文件名**：根因 `LmItem.stackName` 以前用 `model_name`（显示标题，如 A），ComfyUI 实际认文件名（如 `aaa.safetensors` → `aaa`）。现 `stackName = loraManagerName(folder + "/" + fileName)`，`fileName` 缺省从 `filePath` 取 basename；`lookupName` 仍为 `folder/fileName含扩展名` 供详情接口。`addToStack`/`copySyntax`/`stackHasLora` 均随之修正；AusBoss 的 `rawName` 仍为 `folder\fileName含扩展名`。
- **PC 相册大图卡左上角**：`album-shelf-demo.html` 去掉 `animateLbOpen` 的 WAAPI 缩略图位移动画（部分 GPU/合成环境卡首帧），`openLightbox` 直接居中显示，`resetLightbox`/`closeLightbox` 清动画与 `src`；`tools/gen_plugin.py` 重新生成 `comfyui-WYGZT/web/style.css` 与 `app.js`；无头 Chrome + CDP 实测显示正常。
- **验证**：`gradlew.bat testDebugUnitTest` 全绿 **400 例**（新增 3 例：rating/fav 解析、视频不进相册、stackName 文件名）；`assembleRelease` 通过并覆盖根目录 APK。`houtai_db.py` 改动需重启 ComfyUI 生效（重启前实测 query 仍回 8 个 video；重启日志出现 `[comfyui-WYGZT] v2.0.0 routes registered...`；重启后 `/gallery` 200、`/gallery/app.js` 200 且无 `animateLbOpen`、`/houtai/assets/query` 只回图片；`/houtai/assets/rating` 以当前值 0 做无副作用验证通过）。

---

## 4. 代码地图（关键文件，按搜索关键词找符号；行号会变，不写死）

### 4.1 数据层 `data/`

| 文件 | 内容 |
| --- | --- |
| `workflows/LoraStack.kt` | **纯逻辑**：`LoraStackRow` / `LoraStackNode` / `LoraStackDialect` / `stackRowsOf` / `parseStackRows` / `serializeStackRows` / `newStackRow` / `loraStackNodes` / `applyLoraStacks` / `parseLoraManagerRows` / `serializeLoraManagerValue` / `loraManagerSyntaxText` / `enabledCount` / `withRow` 等 |
| `workflows/LoraCatalog.kt` | **纯逻辑**：`LoraFile` / `LoraDir` / `loraPathParts` / `stripLoraExtension` / `loraManagerName` / `buildLoraTree` / `flattenLoraTree` / `searchLoraFiles` / `defaultExpandedDirs` |
| `workflows/Specs.kt` | 工作流 spec 解析（`type/key/tier/optBoolean/maxChars/modelTier/defaultText`） |
| `workflows/WorkflowStore.kt` | 工作流与 lastValues 持久化（`filesDir/workflows/`） |
| `comfy/CustomWorkflows.kt` | 提交前 `applyLoraStates` → `applyLoraStacks` |
| `comfy/ChoiceCache.kt` | 下拉选项缓存（`filesDir/objinfo/`） |
| `assets/AssetModels.kt` | **纯函数 + data class**：`RemoteAsset` / `AssetPage` / `GenerationMeta` / `parseRemoteAsset` / `parseCreatedAt` / `parseAssetPage` / `parseGenerationMeta` / `parseMoveOutcome` / `assetViewUrl` / `GALLERY_PAGE_SIZE=60` / `TRASH_FOLDER="_trash"` |
| `assets/AssetApi.kt` | 走插件 `/houtai`（`private const val ROOT = "/houtai"`，不依赖插件目录名）：`probe()` / `probeHoutai()` / `page(offset, limit=60, folder)` / `meta(id, light)` / `moveToTrash(ids, folder)` / `folders(path)` / `groups()` / `createGroup(ids, coverId)` / `groupMembers(groupId)` / `setGroupCover(groupId, assetId)` / `updateGroup(id, name, delete)` / `addToGroup(groupId, ids)` / `removeFromGroup(ids)` / **`rate(ids, rating)`（2026-12-20 晚新增，POST `/houtai/assets/rating`，返回 rating）**；仍无搜索/恢复/收藏写入方法。`RemoteAsset` 已含 `rating: Int=0`、`fav: Boolean=false` 解析，`isImage` 排除视频。 |
| `loras/LoraManagerApi.kt` | v2.2.0 新增：LoRA Manager HTTP（列表/搜索/收藏/文件夹/元数据），供生成页「LoRA 库」使用 |
| `CacheManager.kt` | `clearAll()`（保留收藏 + 清 `filesDir/images` + 清 `gallery_thumbs`）、`usedBytes()`（图库缓存 + 缩略图）、`enforce()` 淘汰策略 `evictionVictims` |
| `settings/SettingsStore / SettingsModel` | DataStore 设置（`uiStyle/themeMode/blurEnabled/dynamicColor/amoled/livePreviewEnabled/...`） |

### 4.2 界面 `ui/`

| 文件 | 内容 |
| --- | --- |
| `nav/AppNav.kt` | 根 `AirBackdrop`（仅 GLASS）；`HomeLayer`：`LocalExtraBottom provides 88.dp + navBottom`、`TabPager`、`ChromeFade { BottomDock }`；`CustomScreen(onPreviewClick = { page -> ... nav.openViewer(ids, page) })`；`Scene.AssetViewer` |
| `nav/BackPolicy.kt` | v2.2.0 新增：返回手势 `decideBack` 纯函数 + `BackPolicyTest`（生成页先关弹层、非生成 tab 回生成页、生成页 2 秒内二次侧滑才退出） |
| `nav/NavModel.kt` | `openViewer(ids, index, origin)` / `openAssetViewer(assets, index)` / `Overlay` |
| `components/Chrome.kt` | `AppTab`（T2I/WORKFLOWS/SETTINGS/GALLERY）、`BottomDock`、`ChromeFade` |
| `components/ImmersiveChrome.kt` | `immersiveGlass(radius, shape)`：浅色 GLASS = `background(Color.White, shape)`；深色/经典 = `glass(...)`。`ImmersiveInk/InkMuted/Hairline` 等 |
| `components/GlassDialogs.kt` | `GlassBottomSheet`（圆角 28、实色面、遮罩 0.20）、`GlassAlertDialog`、`GlassDanger` |
| `components/GlassControls.kt` | `GlassCard(modifier, padding, glassFields, content)`、`glassSwitchColors/glassChipColors`、`GroupedItem` 等 |
| `screens/custom/CustomScreen.kt` | 生成页全部 UI：`GenStage` / `PromptPill` / `promptExpanded` 全屏编辑 / `paramsOpen` 齿轮弹层 / `SheetGroupLabel(text)` / `SheetCloseButton` / 底栏 / `TextResultCards` / `RefSlotRow` |
| `screens/custom/CustomModel.kt` | Activity 级 ViewModel：specs/textValues/modelChoices/loraEntries/stackNodes/loraFiles/mainPromptKey()/mediaResults()/textResults()/persist/submit/generateFromButton/setLivePreview 等 |
| `screens/custom/SpecRows.kt` | `SpecRow` / `LoraToggleRow` / `LoraStackSection` / `StackRowItem` / `WorkflowEmptyState` |
| `screens/custom/LoraTreePicker.kt` | 目录树 + 搜索选择弹层 |
| `screens/gen/GenWidgets.kt` | `GenerateCapsule` / `AirBackdrop` / `VideoThumbCell` / `BatchPicker` / `capsuleStatus` / `capsuleHint` |
| `screens/gallery/AssetGalleryModel.kt` | 分页/多选/比例缓存/meta 缓存/缩略图缓存接口（`thumbModel`/`cacheThumb`）/待删除抽屉（`trashMode`/`openTrash`/`refreshTrash`/`restoreFromTrash`）/`moveSelectedToTrash`/`moveOneToTrash`/`downloadSelected`/`downloadOne` |
| `screens/gallery/AssetGalleryScreen.kt` | 页头、日期分组瀑布流、`TrashPane`、`AssetCell`、`TrashCell`、`MessageCard` |
| `screens/gallery/AssetViewerScreen.kt` | 大图页（pager、预取、MetaStrip、MetaSheet、下载/删除） |
| `screens/gallery/RemoteZoomImage.kt` | 网络图缩放组件 |
| `screens/settings/SettingsHome.kt` / `SettingsPages.kt` | 设置首页、`AppearancePage`、服务器配置等 |
| `theme/Theme.kt` | `KreaTheme`、`Air/AirIce/Jade/Ember/LocalIsDark`；动态取色仅 classic 且 API 31+ |
| `theme/ThemeStyle.kt` | `ThemeKind`、`resolveThemeKind`、`AppearanceRow{STYLE,LANGUAGE}`、`appearanceRows()` |

### 4.3 工具 `util/` 与其它

| 文件 | 内容 |
| --- | --- |
| `util/GalleryThumbCache.kt` | 相册本地缩略图缓存（`fileFor/cached/save/clear/sizeBytes`） |
| `util/Album.kt` | `saveRemoteImageToAlbum()` 保存到 `Pictures/ComfyWorkbench`（API29+ MediaStore，低版本直写 + 媒体扫描） |
| `util/VideoThumb.kt` | 本地视频缩略图 |
| `KreaApp.kt` | `AppContainer`（`assets` / `settings` / `cache` / `engine` / `auth`） |
| `app/src/test/java/.../` | 58 个测试类 / 397 例（见 §7；2026-12-20 实测 failures=0 errors=0 skipped=0） |

---

## 5. 关键契约（改之前必读）

### 5.1 LoRA 栈

**AusBoss 行格式**（`js/shared/lora_stack.mjs::newRow()`）：

```json
[{"id":"rmwvvgp4z305","name":"Moss\\很好的工作流lora\\lora_latest.safetensors",
  "strength":1,"strength_clip":1,"enabled":true,"triggers":""}]
```

- `name` 必填、可带子目录（Windows `\`）；空名行运行期跳过。
- `strength` 运行期夹到 `[-10, 10]`（只 AusBoss 夹，App 里 `clampStackStrength`）；`strength_clip` 缺省跟随 `strength`；`enabled=false` 保留行不应用。
- `group` / `group_off` 原样透传，App 不编辑。
- 非法 JSON / 不是数组 → 整批校验失败；文件缺失 + `on_missing="error"`（默认）→ 校验期报文件名。**所以只允许从服务端枚举选 LoRA，不给手输。**

**LoraManager 值形态**：

```json
"loras": {"__value__": [
  {"name":"Moss/style/真实系/空気感写真","strength":"1.00","clipStrength":"1.00",
   "active":true,"expanded":false,"selected":false,"locked":false}
]},
"text": "<lora:Moss/style/真实系/空気感写真:1.00>"
```

| 差异 | AusBoss | LoraManager |
| --- | --- | --- |
| `loras` 类型 | JSON 字符串 | 对象 `{"__value__":[…]}` |
| 文件名 | 原始名 `Moss\style\x.safetensors` | `Moss/style/x`（正斜杠去扩展名，`loraManagerName()`） |
| 强度 | 数字 | 两位小数字符串 `"1.00"`，**不夹**范围 |
| 开关字段 | `enabled` | `active` |
| 强度字段 | `strength` + `strength_clip` | `strength` + `clipStrength` |
| 派生字段 | 无 | `text`（`<lora:名:强度>`），写回必须同步；`text` 被连线时跳过 |

**三个持久化键**（`workflowStore.lastValues(id)`）：

| 键 | 形状 | 作用 |
| --- | --- | --- |
| `kwb_lora` | `{"<节点号或 节点号:槽名>": true/false}` | 单加载器 / rgthree 槽开关 |
| `kwb_lora_strength` | `{"<entryKey>|<字段>": 数字}` | 同上强度 |
| `kwb_lora_stack` | `{"<节点号>": [行对象…]}` | 整栈（优先级最高，写在最后） |

优先级：工作流原值 → 表单 spec → `applyLoraStates` → `applyLoraStacks`。老 job body 没有 `kwb_lora_stack` → 传 null 行为不变。
`loras` 字段本身也可能被导入成普通 text spec，但提交时会被栈编辑器覆盖——**以栈 UI 为准**。

### 5.2 相册后台接口（自研插件 `comfyui-WYGZT`，v1.4.0 起取代 Waxa）

> v1.3.x 及更早文档里的 `Waxa-Studio` `/waxa/*` 接口已不再被本项目任何客户端调用；旧 Waxa 插件不归本项目维护，不要改它。当前 Android APP（`AssetApi`）与 PC 相册架都只打 `/houtai/*`；完整 15 条路由表与参数见 `comfyui-WYGZT\README.md`。以下为 APP / PC 实际用到的契约：

| 用途 | 请求 | 返回要点 |
| --- | --- | --- |
| 探测 | `GET /houtai/assets/query?source=output&limit=1` | 200 JSON `{assets, has_more, total, has_index}` 即可用 |
| 列表 | `GET /houtai/assets/query?source=output&limit=60&offset=0[&folder=_trash]`（APP 默认 `collapse=1`；PC 用 `collapse=0` 拉全量后前端折叠；还可 `q=`、`group_id=`、`fav=1`、`min_rating=0..5`） | **只返回图片资产（视频不读取、不进相册）**；每页最多 `limit` 条（v2.0.0 修复了多返 1 条）；`assets` 单项含 `id/filename/subfolder/source/kind/mime_type/size/created_at/rating/fav/preview_url` 等；`Cache-Control: no-store` |
| 元数据 | `GET /houtai/assets/meta?id=<id>`（`workflow=1` 才带工作流 JSON） | `{prompt, negative_prompt, resources:[{type,name,weight}], params:{...}, has_workflow}`；缺 id 返 400 id_required |
| 移动 / 删除 | `POST /houtai/assets/move {"ids":[…],"folder":"_trash"}` | 物理移到 `output/_trash`（或指定 folder）；**绝不真删电脑文件**，彻底删除由用户在 PC 手动做 |
| 恢复 | `POST /houtai/assets/restore {"ids":[…]}` | 从 `_trash` 移回；PC 回收站用（APP 端走 move + origin 记录） |
| 评分 / 收藏 | `POST /houtai/assets/rating {"ids":[…],"rating":0..5}`、`POST /houtai/assets/fav {"ids":[…],"fav":true|false}` | 写 `houtai.db`；**评分：PC 相册架 + Android APP 相册大图页（2026-12-20 晚起 `AssetApi.rate`）**；收藏仍仅 PC 调用（APP 只解析 `fav` 字段，不写）。0 清除评分。 |
| 版本组 | `GET /houtai/groups`、`POST /houtai/groups/create {ids, cover_id?}`、`GET /houtai/groups/members?id=`、`POST /houtai/groups/cover {id, asset_id}`、`POST /houtai/groups/update {id, name}` 或 `{id, action:"delete"}`、`POST /houtai/groups/add {id, ids}`、`POST /houtai/groups/remove {ids}`、`POST /houtai/groups/members-by-ids {ids}` | 建组/设封面/改名/解散/移入移出；`members` 与 `members-by-ids` 封面排第一且过滤视频（仅 `_media_kind=="image"`）；不足 2 张自动解散；`create` 会先用 `expand_group_ids` 展开已选组的所有成员 |

实测要点：
- `created_at` 是字符串（UTC，形如 `"2026-12-15 08:21:49.357791"`，不是毫秒）；`parseCreatedAt` 两种形状都收；PC 按 `Asia/Shanghai` 分日期。
- APP 主列表必须客户端过滤 `inTrash`（服务端不隐藏 `_trash`）；`folder=_trash` 查回收站。
- 参数校验：缺 `ids` 返 `400 {"error":"ids_required"}`，缺 `id` 返 `400 {"error":"id_required"}`；内部异常 500 带 `error`。
- `houtai_db.query()` 用 `LIMIT limit+1` 判 `has_more`，v2.0.0 起返回前 `items = items[:limit]` 截断（旧版 `limit=3` 会回 4 条导致翻页重复）；`collapse=1` 分页仍可能因折叠导致可见条数少于 limit（APP 现有分页已按 `has_more` 处理，PC 改用 `collapse=0` 全量后前端折叠）。
- **只认图片（2026-12-20 晚）**：`query()` 扩展名条件只保留 `IMAGE_EXTENSIONS`，`folders()` 只统计图片，`group_members()` 按 `_media_kind=="image"` 过滤；视频文件仍在磁盘但不参与相册/目录/版本组。APP 端 `RemoteAsset.isImage` 同步作兜底。重启后实测 `source=output&collapse=0` 20 页 1939 张全部 `kind=image`、0 个视频扩展名。
- 数据存储：`ComfyUI\user\comfyui.db`（只读来源：assets 等）+ `ComfyUI\user\houtai.db`（`houtai_meta` 评分/收藏、`houtai_groups` 版本组、`houtai_trash` 回收站记录）；后端代码在 `comfyui-WYGZT\`，重启 ComfyUI 生效。

### 5.3 服务器图片 URL

- 统一走 `assetViewUrl(asset, base, thumb)`：**base 必填**（为空返回空串），`/view?filename=<enc>&subfolder=<enc>&type=<enc>`，按路径段编码（`+`→`%20`，保留 `/`）。
- **绝不加 `preview=webp;72`**（见坑 §8.4）。
- 大图页与缩略图同址，靠 Coil `.size(540)`（格子）/ 原始（大图）+ 本地 `GalleryThumbCache` 复用。

### 5.4 其它数据模型

- `ImageRow(id: Long, jobId, clientJobId, idx, mode, prompt, paramsJson, seed: Long, width, height, remoteFilename, remoteSubfolder, localPath, sizeBytes, createdAt: Long, savedToAlbum, albumUri, kind, text, favorite)`。
- `RemoteAsset(id, name, filename, subfolder, source, kind, mime, size, createdAt: Long?)`，`isImage` / `inTrash`（`subfolder` 任一段等于 `_trash`，忽略大小写）/ `displayName`。
- `GenerationMeta(id, prompt, negative, title, resources, params, hasWorkflow)`，`checkpoints` / `loras` / `checkpointName` / `isEmpty`。

---

## 6. 设计系统与硬约束

### 6.1 Tokens（`ui/theme/Theme.kt`，来自 apple-design.md）

| Token | 值 | 用途 |
| --- | --- | --- |
| `Air` | `#F3F4F6` | 浅色页面底（**不是纯白**） |
| `AirIce` / `AirSilver` / `AirMint` | `#E4ECF4` / `#F1EEEA` / `#E3F0EA` | air 渐变辅色 |
| `Tile` | `#F1F2F5` | 图标井/次级底 |
| `Ink` | `#111114` | 主文字 / 主操作墨色胶囊 |
| `Titanium` / `Titanium2` | `#63636A` / `#9C9CA3` | 次要文字 / 弱提示 |
| `Jade` | `#1A9E6F` | 正向/下载按钮 |
| `Ember` | `#D9480F` | 破坏性操作（删除/待删除） |
| `DarkBg` / `DarkCard` | `#0E0F12` / `#18191D` | 深色底 / 卡片 |

规则：**air 网底 + 白卡；玻璃只做控件（胶囊/圆钮），不做大卡片；主操作唯一墨色胶囊；无蓝色**；中文界面简体，英文资源在 `values/`。

### 6.2 主题三分支与守卫

- `LocalIsDark`、`LocalThemeKind`、`isClassic()`：浅色 GLASS（默认，Apple） / 深色 GLASS / 经典（仅旧存储值兼容，UI 已无入口）。
- `immersiveGlass` 浅色 GLASS = **纯白实底**（`background(Color.White, shape)`），调用点自己加 1dp `ImmersiveHairline` 边框；深色/经典走 `glass()`。**不要**把浅色改回 haze（会透粉透底，见 §8.3）。
- `GlassUnchangedGuardTest` 用字面量钉住了玻璃/弹层/导航的 token 与数值（如 `Color(0xFF191A1F)`、`Color(0xFFF7F8FA)`、`Color.White.copy(alpha = 0.40f)`、`Color.Black.copy(alpha = 0.20f * scrim.value)`、`0.75f/0.85f/0.82f/0.48f/0.52f` 等）。改外观相关代码后**必须**同步此测试（除非是故意改设计并同步守卫）。
- `ThemeStyleTest` 钉住 `appearanceRows` 与 `AppearanceRow.entries`、`ThemeKind.entries` ids（`["glass","classic"]` 存储兼容不能改）。

### 6.3 生成页布局数值（r1.3.0，别随手改）

- 水平外边距：预览卡、底栏提示词行、生成行、BottomDock 全部 13dp。
- 垂直：提示词 46dp → 10dp → 生成行 50dp → 10dp → dock 顶（54dp 条 + 10dp 底距 + nav）。
- 底栏 `padding(bottom = LocalExtraBottom.current - 14.dp)`；`HomeLayer` 里 `LocalExtraBottom provides 88.dp + navBottom`。**改任意一边都要同步另一边的差值**（当前 88 - 14 = 74；dock 占 64+nav，所以净间距 10dp）。
- 粘贴/齿轮圆钮 50dp（`size(50.dp)` + 圆角 50 + `immersiveGlass(25.dp, shape)`）。

---

## 7. 测试

```bash
./gradlew.bat testDebugUnitTest                        # 全量 400 例（2026-12-20 晚实测全绿）
./gradlew.bat testDebugUnitTest --tests "*Lora*"       # 只跑 LoRA 相关
./gradlew.bat testDebugUnitTest --tests "*AssetParse*" # 图库解析/URL
```

报告在 `app/build/test-results/testDebugUnitTest/`。没有 `testReleaseUnitTest`。

| 文件 | 覆盖点 |
| --- | --- |
| `LoraStackTest.kt`（18） | AusBoss 识别/解析/序列化/写回/行编辑 |
| `LoraManagerStackTest.kt`（12） | LoraManager 值形态识别、强度字符串保真、`text` 派生同步、`text` 被连线不碰、未知形态不覆盖 |
| `LoraCatalogTest.kt`（7） | 路径拆分、去扩展名、树形、排序、搜索、默认展开第一层 |
| `AssetParseTest.kt`（12） | 资产/元数据解析、`_trash` 判定、URL 必须绝对且**不含 `preview=`**、`created_at` 两形态、move 计数、`rating/fav` 解析、webm 视频不进相册 |
| `ThemeStyleTest.kt` | 外观行只剩 STYLE/LANGUAGE；枚举；存储 id 稳定 |
| `GlassUnchangedGuardTest.kt` | 玻璃/弹层/导航字面量守卫 |
| 其余 | 原有 45+ 类（引擎、工作流、缓存、提示词、设置等） |

---

## 8. 踩过的坑与解决方案（重点，按主题）

### 8.1 环境与构建

| 现象 | 根因 | 解决 / 现状 |
| --- | --- | --- |
| `./gradlew.bat` 下载失败 / 卡住 | wrapper 需要联网拉 Gradle | 用本机缓存：`D=/c/Users/wangy/.gradle/wrapper/dists/gradle-9.3.1-all/6flhw97necxxm2i5hwyvw3gnl/gradle-9.3.1 && "$D/bin/gradle.bat" ...` |
| 新克隆后编译找不到 SDK | `local.properties` 被 gitignore | 手动创建指向 `C:\Users\wangy\WorkBuddy\2026-08-25-16-19-33\android-sdk` |
| 缺 `platforms;android-37` | 包名实际带 `.0` | 安装 `platforms;android-37.0` + `build-tools;36.0.0` |
| 找不到 `kotlin-android` 插件 | AGP 9 内建 Kotlin | 不要加，正常 |
| Python 脚本改文件 `AssertionError` | Windows 文件 CRLF | 读入后 `.replace('\r\n','\n')`，写出用 `io.open(p,'w',encoding='utf-8',newline='\n')` |
| 改 `app/build.gradle.kts` 后编码损坏 | 文件注释含 29 处非法 UTF-8 字节（历史遗留） | 用**二进制**读改写（`io.open(p,'rb')` + `bytes.replace`），别整文件文本重存 |
| 与官方版同包名装不上 | 签名不同（release 走 debug 签名） | 先卸载官方 0.6.0；自用无碍，要分发需自建 keystore |
| 上游更新提示要装官方版 | `UpdateChecker` 硬编码官方地址 | 改 `UpdateChecker.kt` / `AboutScreen.kt` / `AdvGacha.kt`（目前未改，未做过） |
| 构建报 `Your project path contains non-ASCII characters` | 工作区目录名 `comfy工作台` 含中文，AGP 拒绝 | `gradle.properties` 加 `android.overridePathCheck=true`（已加并提交）；加完 `compileDebugKotlin`、`assembleRelease` 均通过 |
| 单测全挂：`Could not execute test class …` / `ClassNotFoundException`（55 类全找不到） | JDK 17 在中文 Windows 上，测试 worker 的 `@argfile`（`gradle-worker-classpath*.txt`）由启动器按系统编码 GBK 读，而 Gradle daemon 原 `-Dfile.encoding=UTF-8` 把它写成了 UTF-8 → classpath 路径乱码 | `gradle.properties` 的 `org.gradle.jvmargs` 改为 `-Dfile.encoding=GBK`（已改并提交，实测 55 类/378 例全绿 + `assembleRelease` 通过）。**别改回 UTF-8**；如换 JDK 18+ 可再评估 |

### 8.2 Compose / UI

| 现象 | 根因 | 解决 |
| --- | --- | --- |
| 编译报 `Unresolved reference 'LaunchedEffect'` | 重写文件时漏 import | 补 `androidx.compose.runtime.LaunchedEffect` |
| material3 报 “This material3 API is experimental” | `ContainedLoadingIndicator`（expressive）等 | 文件头加 `@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)` |
| `TextResultCards` 放进滚动列后 `weight` 报错/失效 | `weight` 只能用在有界 Column | 去掉内部 `weight`，正文用 `heightIn(max=220dp)` 自己滚 |
| 预览区 `weight` 无效、卡片被内容挤小 | 外层是 `verticalScroll` 列 | r1.3.0 已去掉 GenStage 的纵向滚动，白卡 `weight(1f)`，文本/负向词单独封顶 240dp 内部滚动 |
| `GlassCard` 内预览高度不占满 | 卡内 `Box` 没给 `weight` | 卡内 `Box(Modifier.fillMaxWidth().weight(1f))`（GlassCard content 是 `ColumnScope`） |
| 气泡/控件在浅色下透明可读性差 | 半透明 + 文字底层 | 用 `immersiveGlass`（浅色已改纯白实面）+ 1dp `ImmersiveHairline` 边框 |
| `LocalClipboardManager` 编译 warning | API 已废弃 | 暂可用；要消掉换 `LocalClipboard` + `suspend getClipEntry()` |
| 相册页多行溢出/崩溃排查 | 瀑布流 `StaggeredGridItemSpan.FullLine` 才能插全行日期头 | 已经按此实现；给 header 用唯一 `key = "day-$day"`，item 用 `item.id`，别混用 index 作 key |
| 大图/缩略图加载成功后想拿 Bitmap 存缓存 | Coil 的 `drawable` 是 `CrossfadeDrawable`，`allowHardware` 默认可能是硬件位图 | 请求加 `.allowHardware(false)`，`s.result.drawable.toBitmap(w, h)`（core-ktx 扩展）在 `runCatching` 内调用 |
| 预览卡 pager 点按/滑动打架 | 点击挂在 pager 外层会抢手势 | 每页内部 `Box.clickable { onPreviewClick(page) }`，pager 自身不挂点击 |
| 调整 `LocalExtraBottom` 后底栏贴住/压住 dock | dock 与底栏是两层叠加布局（dock 浮在 TabPager 之上） | 同时检查 `CustomScreen` 的 `LocalExtraBottom - 14.dp` 与 `BottomDock` 的 `top=4/bottom=10`+54dp |

### 8.3 主题 / 玻璃

| 现象 | 根因 | 解决 |
| --- | --- | --- |
| 浅色下提示词框/圆钮/导航 bar/工具条发粉、透底、字对比低 | `immersiveGlass` 浅色走 `glass()`→`hazeGlass(Sources)`，把邻近生图采样进控件 | r1.2.2 起浅色 GLASS 直接 `background(Color.White, shape)`；深色/经典不变 |
| 弹层/页面透出生图预览 | 根底是生图壁纸 + 半透明纱 + `glassPanel`/`hazeGlass(GlassStyle.clear)` | r1.2.1 起 GLASS 根底用不透明 `AirBackdrop()`；`ImmersiveBackdrop` 只在经典启用；弹层 `glassPanel` 改不透明实色 + 去 `.glass()` + 遮罩 `Black@0.20` |
| 生成按钮发橄榄黄 | 动态取色（Material You）对 GLASS 生效 | 动态取色条件限定 `isClassic() && SDK_INT >= 31` |
| 改了主题后被 `GlassUnchangedGuardTest` 拦 | 测试钉死 token 字面量 | 设计变更需同步改测试；非必要别动这些字面量 |

### 8.4 相册 / 服务器

> 说明：下表标 Waxa 的行是 v1.3.x 及以前的历史坑；当前后端是自研插件 `comfyui-WYGZT`（`/houtai/*`，v1.4.0 起）。这些经验（尤其不要加 `preview=`、缩略图本地缓存、预取不进内存）同样适用于当前。

| 现象 | 根因 | 解决 |
| --- | --- | --- |
| 列表有参数但一张图都不显示 | `assetViewUrl()` 曾返回相对路径 `/view?...`，Coil 不认无 scheme 地址，静默放弃 | base 必填；`imageBase` 刷新时取 `settings.baseUrl()`；单测钉死 URL 以 http 开头 |
| 多级子目录图 404 / URL 错 | 复用了 `Transfer.imageUrl`（form 编码把 `+` 当空格、把 `/` 编成 `%2F`） | 图库用独立 `encPath()`（`+`→`%20`，保留 `/`） |
| **相册加载极慢（1 秒+/张）** | ComfyUI `/view?preview=webp;72` 在 aiohttp 事件循环里**同步** `Image.open` + 全尺寸 webp 重编码，阻塞整个服务；Waxa 网页本身是 302 到 `/view` 原文件 | **不要加 `preview=`**；直接拉原文件（10–20ms），解码缩容交给 Coil `.size(540)`；再叠加本地 360px 缩略图缓存 |
| 浏览器快、App 慢 | 同上（浏览器打的是 `/waxa/media/thumb` 302 原图） | 同上，不要误以为要调用 `/waxa/media/thumb` |
| 移入待删除后“删了还在” | Waxa `_move_sync` 只 `shutil.move` + 改 `asset_contents.path`，记录不删 | 主列表过滤 `inTrash`；整页被滤空时连翻最多 3 页 |
| 待删除移回找不到原文件夹 | move 到 `_trash` 后 `subfolder` 只剩 `_trash`，原目录丢失 | `SharedPreferences("gallery_trash_origin")` 在 App 内移入时记 `id → 原 subfolder`；移回传该 folder；无记录回退 output 根（`folder=""`）；`folder` 传 `None`/非法会报 invalid_folder，`""` 合法 |
| 待删除查询怎么拉 | Waxa query 支持 `folder=` 前缀过滤（服务端默认递归） | `api.page(0, 200, folder = "_trash")`，返回项 `subfolder="_trash"` |
| 分页 loading 卡死/重复请求 | `loadingMore`/`hasMore` 状态竞争 | r1.3.0 主列表只在 `!trashMode` 时 `loadMore`，抽屉独立状态 `trashLoading/trashItems/trashError` |
| 大图预取把内存顶爆 | Coil 预取默认进内存缓存，2K 原图 ~14MB/张 | 预取请求加 `.memoryCachePolicy(CachePolicy.DISABLED)`，只写磁盘；需要 `import coil.imageLoader`、`coil.request.CachePolicy`、`coil.request.ImageRequest` |
| 旧微信式“清理缓存后相册又慢” | 缩略图缓存被清属正常 | 清缓存会清 `gallery_thumbs`，首次重进退化为网络加载并重新生成 |
| 相册分页每页重复上一页最后一张 | 插件 `houtai_db.query()` 用 `LIMIT limit+1` 判 `has_more` 却把探针行也返回（`limit=3` 回 4 条）；前端 `offset += limit` | v2.0.0 返回前 `items = items[:limit]`；`tests\smoke_routes.py` 断言 `limit=3` 恰返 3 条；2026-12-20 重启后线上已复核 |
| 合并/重命名插件后 `/gallery` 404 或旧接口还在 | 运行中的 ComfyUI 仍持有旧模块；旧 `gallery_server` 的静态目录指向已删除的 `pc gallery\comfyui-album-shelf\web` | 统一为 `comfyui-WYGZT`（junction）并重启 ComfyUI，看日志 `[comfyui-WYGZT] v2.0.0 routes registered...`；重定向输出启动时先设 `PYTHONIOENCODING=utf-8`、`PYTHONUTF8=1`（否则日志里的 emoji 在 GBK 管道下报 `UnicodeEncodeError` 导致启动失败） |
| 相册里混进视频（如 webm/mp4） | 旧 `houtai_db.query()` 扩展名条件把图片+视频一并查；APP 旧 `isImage` 只看服务端 `kind`/mime，服务端偶发把 webm 报成 `kind=image` | 2026-12-20 晚：服务端只查 `IMAGE_EXTENSIONS`、目录/版本组同步过滤；APP `isImage` 先排除视频扩展名（mp4/webm/mov/mkv）与 `video/` mime 再判图片；`AssetParseTest.albumOnlyShowsOutputImagesAndNeverVideos` + 线上全量扫描（1939 张 0 视频）回归 |
| PC 相册点开大图，缩略图卡在左上角、右边/下面一片暗，无法正常看 | `animateLbOpen()` 对 `#lbImg` 做 WAAPI `im.animate([{transform: 从缩略图位置放大...}], {fill:'forwards'})`；部分 Chrome/GPU 或后台标签页动画停在首帧（用户截图复现位置：6/246 缩略图 464×660 贴左上） | 删除该位移动画；`openLightbox` 直接取消残留动画并清空 fig transform/opacity 后显示；`closeLightbox` 同时 `removeAttribute('src')`；`tools/gen_plugin.py` 重新生成 web；CDP 实测图片 464×660 居中、`getAnimations()`=0 |
| Android 构建报“找不到或无法加载主类 Files\Microsoft\jdk...” / 单测 worker exit 1 | Windows PATH 很长且含空格，Gradle 9.3.1 的 @argfile 把含空格的 `-Djava.library.path` 拆断；报错出现在 `gradlew testDebugUnitTest` 的 worker 日志，不是代码错误 | 先把 PATH 收短再跑：`$env:PATH='C:\Windows\System32;C:\Windows;C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot\bin;C:\Windows\System32\WindowsPowerShell\v1.0;C:\Windows\System32\Wbem'`，不要改 `gradle.properties` 的 `-Dfile.encoding=GBK` |

### 8.5 数据 / 兼容 / 逻辑

| 现象 | 根因 | 解决 |
| --- | --- | --- |
| 方言判错 → 插件读成空栈 | 按类名判断；AusBoss 是字符串，LoraManager 是对象 | 只看**现有值形态** |
| LoraManager 出图正常但网页端标签串旧 | 写回没同步 `text` | 写回时同步 `loraManagerSyntaxText`；`text` 被连线（`["1",0]` 形态）跳过 |
| 非法原文被覆盖丢数据 | 天真地 parse 空列表再写回 | `parseStackRows` 非法返回 `null` → 只读降级 |
| 强度越界界面与结果不一致 | AusBoss 服务端静默夹 ±10 | 输入即 `clampStackStrength`；LoraManager 不夹 |
| 关掉的坏 LoRA 掩盖问题 | LoraManager `VALIDATE_INPUTS` 只校验开着的行 | UI 里关闭行 0.5 透明，但别靠关闭来藏坏文件 |
| 旧用户存过 `classic` 风格后外观页无入口 | classic UI 已删 | 外观页 Apple chip 始终选中，点击写回 `glass`；`isClassic` 分支代码暂留 |
| 旧 `blurEnabled`/`themeMode` 存储值还在 | 只删了 UI | 无害；`SettingsStore` 字段保留兼容 |
| 相册日期分组跨页重复/错位 | 用 `LocalDate` 的 `toString()` 做键但本地时区没统一 | `dayKey()` 统一 `ZoneId.systemDefault()`；key 用 `"day-$day"`（同日唯一） |
| 待删除里“移回”和“下载”都没做批量 | 需求只要求逐张移回 + 主相册批量下载 | 保持；若要批量再做多选 |

### 8.6 协作约定（给后来的 agent）

- **永远不要 `git push`**，只在本地提交（用户多次明确）。
- 用户会逐条给指令，**不要做超出指令的改动**；用户明确不要的（见 §10）别加。
- 每轮收尾：改 `versionCode`/`versionName` → `testDebugUnitTest assembleRelease` → 复制 APK 到工作区根目录、**删除旧 APK** → 更新本 README 的版本与坑 → `git -c core.safecrlf=false commit -q -m "..."` → `present_files` 交付 APK + README。
- 文案改 `res/values/strings.xml` 与 `res/values-zh/strings.xml` 两份。
- 交互工作流文件/ fixture 别删：`LoraStackTest` 内嵌了真实工作流 JSON；用户原始工作流在 `C:\Users\wangy\Downloads\MOSS文生图-api (1).json`、`❤️Moss大师8步工作流 (1).json`（节点 214 是 LoraManager）。
- **插件与 PC 相册**：唯一的 ComfyUI 插件源码是根目录 `comfyui-WYGZT\`（v2.0.0，`custom_nodes\comfyui-WYGZT` 是指向它的 junction）；**不要再新建/恢复旧 `comfyui-WYGZT-houtai`、`comfyui-album-shelf`**。改插件只需改这里并重启 ComfyUI。PC 相册前端唯一源是 `pc gallery\album-shelf-demo.html`，改完跑 `pc gallery\tools\gen_plugin.py` 与 `gen_index.py` 生成到 `comfyui-WYGZT\web\`（别手改生成物）；插件文档见 `comfyui-WYGZT\README.md`，PC 前端文档见 `pc gallery\README.md`，阶段记录见 `pc gallery\docs\2026-12-20-开发记录.md`。
- 插件改完跑冒烟测试（隔离、临时端口、数据库临时副本、只读，不动线上库）：`D:\AI\ComfyUI_portable_TE_v260619\python_embeded\python.exe "D:\AI\comfy工作台\comfyui-WYGZT\tests\smoke_routes.py"`，当前基线 **32 项全 PASS**；重启 ComfyUI 前先查 `http://127.0.0.1:8188/queue` 确认 `queue_running`/`queue_pending` 为空；日志在 `_logs\comfyui-restart-*.log`；旧插件归档在 `_archive\plugins-pre-merge-20261220\`。
- 本机 ComfyUI（8188）可以 `curl`/Python `urllib` 实测，但**不要随便改用户相册文件**（测试 move 请谨慎，先看插件 README 的接口与 `_trash` 语义；只读测试优先用隔离的 `tests\smoke_routes.py`；不要跑真实 move/restore 之类的写操作）。

---

## 9. 版本演进（简表，旧 APK 已删）

| 版本 | 关键改动 | git |
| --- | --- | --- |
| 0.6.0 | 官方基线（118） | `026593d` |
| 0.6.0-lorastack | AusBoss LoRA 栈增删/调序/调强度 | `815d7da` |
| 0.7.0 | LoraManager 节点支持 + 目录树搜索选择器 + 清空并粘贴 | `4960892` |
| 1.0 | 服务器图库 tab（output 整目录、瀑布流、大图参数、移入待删除） | `9684a85` / `3023056` |
| 1.2 | air 浅底重构、4 tab、删模型 tab/内置/提示词库/高级抽卡、齿轮弹层、相册下载到手机 | `a45a2db` |
| 1.2.1 | 严格对齐 mockup v3：实色弹层、GenStage、模型切换 ③、更多设置 ②、相册页头+双胶囊、大图 air 底 | `b0b8766` |
| 1.2.2 | 浅色控件改白底、清空粘贴圆钮、缩略图去 `preview=` | `c1098bf` |
| 1.3.0 | 生成页重排（删基座胶囊/两行底栏/预览 pager+进度条）、Apple 外观（删经典/模糊）、齿轮去序号、相册缩略图缓存/日期分组/待删除抽屉、大图 ±1 预取 | `2030c86` |
| 1.3.1 | 上一轮过渡：只加了 Claude/Fuji 的 Material 配色与外观页三选一（版式仍是 Apple 换皮） | 未提交 |
| 1.3.2 | 品牌主题真正落地（Kit token + KitUi 组件 + 底栏/对话框/设置/生成页/相册/大图/外观/引导重做）、大图页删除免二次确认；61 个 UI 结构点重写 | 本地提交 `d27362c` |
| 1.3.3 | 修 Fuji 外观页无法切回主题；「工作流/库」更名「流」并移入生成页顶部替换刷新钮；底栏改图库/生成/设置三项；生成页预览 Fit 不裁切 | 本地提交 `920319a` |
| 1.4.0 | 生成页「工作流」按钮放大；工作流页分组/排序；自研 WYGZT-houtai 插件替代 waxa；相册文件夹浏览、评分、照片合并（组内翻页/单独移除） | 本地提交 `2510535` |
| 1.4.1 | 修相册参数回退（UNETLoader/LoraManager/文本拼接解析）；删文件夹浏览；修多选工具条重叠；版本组重做（合并无弹窗、仅显示封面+绿标多版本、大图页版本条+心型封面+删除移待删除） | 本地提交 `54409b3` |
| 1.4.2 | 修复删除文件落到 output 根目录（`_move_rel` + `_trash` 查询前缀匹配）；移除评分系统与相册搜索；支持两个多版本组再合并（展开整组成员） | 本地提交 `93f3b2a` |
| 1.0（Comfy） | Apple 浅色改版：生成页多行提示词框 + 工作流下拉（选择/增加/修改）+ 参数设置 / LoRA 设置双卡 + 图像区绿色 3dp 进度线；LoRA 单行（开关/缩略图/文件名/强度/删除）；黑蓝自适应图标；用户指定版本号 1.0 | 本地提交（`Comfy` 分支） |
| 2.0 | 生成页提示词框去掉工作流下拉，四工具钮（全屏/清空粘贴/参数/LoRA）+ 向上箭头胶囊发送；LoRA 强度可输负数；相册多选三按钮等宽并排；用户指定版本号 2.0 | 本地提交 |
| 2.0.1 | 删底部参数/LoRA 双卡、预览更大；图生图补回提示词框与生图按钮（PC definition 类型别名映射 + 主提示词不按 tier 过滤）；相册多选条贴导航条、合并黄/下载绿/删除红边白底配色；用户指定版本号 2.0.1 | 本地提交 |
| 2.1.2 | 生成页设置左上/相册右上/工作流居中+预览最大化；相册合并按钮选中 1 张时不透明；图生图缺提示词槽时兜底合成 prompt_pool | 本地提交 `eaf9202` |
| 2.1.3 | 删除底栏；生成页顶栏圆钮与发送胶囊等大；图生图/放大器补输入框与按钮；相册多选条下移并统一三色描边；设置条目改圆角胶囊+返回钮 | 本地提交 `005bf54` |
| 2.2.0 | 统一更新：#1 返回手势策略 BackPolicy；#2 接入 LoRA Manager 的 LoRA 库页面；#3 相册只含 output（App+服务端 source 过滤）；#4 相册按日分组折叠 | 本地提交 `ad03ad3`（原始）；`c6c2ad2` 注释同步 |
| 2.2.0 增量 | 2026-12-20 晚：#1 相册不读取/不显示视频（后端只查图片 + APP `isImage` 兜底）；#2 APP 大图页恢复 1–5 星评分（`AssetApi.rate`）；#3 LoRA 查看器按钮统一白底黑字；#4 LoRA 发送/复制改用真实文件名（`loraManagerName(folder/fileName)`）；配套重出 APK | 本地提交 `2428bdf`（当前最新，不 push） |

> 插件（非 APK）：2026-12-20 统一合并为 **`comfyui-WYGZT` v2.0.0**（旧 `comfyui-WYGZT-houtai` + `comfyui-album-shelf` 归档下线），同时提供 `/houtai/*` 与 PC `/gallery`；修复 `query()` 分页多返 1 条；PC 相册架、插件与本文档同日在 `pc gallery\`、`comfyui-WYGZT\README.md`、本文件闭环。**同日晚增量**：相册只认图片（服务端 query/folders/group_members 全过滤视频，实测全量 1939 张 0 视频）；PC 大图移除会卡首帧的 WAAPI 位移动画；Android 相册恢复评分、LoRA 查看器按钮白底黑字、LoRA 发送/复制改用真实文件名；Android 单测 400 例全绿并重出 APK。

---

## 10. 用户明确要求 / 不要做的事

- **不 push 到 fork**；不删项目 `.workbuddy` 目录。
- **深色主题暂不加深/不重做**；App 默认用浅色 Apple（GLASS）风格。
- **不加「其他提示词」入口到齿轮弹层**（保留现有相册外的小字入口即可）。
- **不加视频筛选**；相册按日期分组即可（用户基本不用视频）。
- **相册不要读取/显示文件夹里的视频文件**（2026-12-20 晚用户明确要求；与上一条不冲突：现在是彻底不进相册，不是加视频筛选）。
- **不要动 Waxa 插件**（旧 Waxa 不归本项目；相册优化走自研插件 `comfyui-WYGZT` 与 App/PC 相册端，历史要求保留）。
- 删除＝移到 `output/_trash`，**绝不真的删电脑文件**（彻底删除由用户在 PC 手动做）。
- 生成页不要恢复：相册入口、基座模型快捷胶囊、模型 tab、高级抽卡、内置工作流、提示词库、模糊效果开关、经典风格选项、1–5 序号圆。
- 文案/界面以中文简体为主，英文 `values/` 同步；字体/配色遵循 §6，不要引入蓝色或 Material 默认紫色。

---

## 11. 后续可做与遗留（用户说过“以后再说”/我提过未做）

| 候选项 | 落点 | 备注 |
| --- | --- | --- |
| 彻底清理 classic 分支代码 | `Theme.kt` / `ImmersiveChrome.kt` / `GlassDialogs.kt` / `GlassControls.kt` / `Chrome.kt` / `AppNav.kt` 中 `isClassic()` 分支、`ThemeKind.CLASSIC`、未用字符串 `style_classic`/`settings_blur*` | 需同步 `GlassUnchangedGuardTest`；当前保留兼容 |
| 预设 LoRA 栈（命名组合一键套用） | 新增 `data/workflows/LoraPresets.kt`；`SpecRows.LoraStackSection` 加入口 | 需先定：缺文件策略（套用前对 `/object_info/LoraLoader`）、覆盖确认/撤销、全局共享还是绑工作流 |
| （App 端）相册搜索 / 收藏 / 文件夹浏览 | —— | 2026-12-20 晚用户明确要求恢复**评分**：APP 大图页 1–5 星已接入（`AssetApi.rate`）；相册搜索、收藏入口、文件夹浏览仍未恢复，除非用户明确要求 |
| 生成历史队列页 / 提示词最近 10 条本地缓存 | `CustomModel` / 新页 | 用户没要求，先不做 |
| 刷新真实连接状态（页头） | `CustomScreen` 页头 | r1.3.0 已删页头小字，若要做接 `nav.serverReady`/引擎状态，不要写死“已连接” |
| 自定义 `applicationId` 与上游更新地址 fork 化 | `build.gradle.kts`、`UpdateChecker.kt`、`AboutScreen.kt`、`AdvGacha.kt` | 未做；版本号为 1.0 后 `UpdateChecker` 会提示上游 1.4.x 有新版本 |
| 旧版 “待删除” 批量移回 | `AssetGalleryModel` / `TrashPane` | 目前逐张移回 |

---

## 12. 接手 5 分钟检查清单

1. 读本文件 §0、§3（先看「先看这里」实况）、§5.2、§8；插件细节读 `comfyui-WYGZT\README.md`，PC 相册读 `pc gallery\README.md`。
2. `cd comfy-workbench-android && git log --oneline -5 && git status --short`（应为 clean；当前最新本地提交 `2428bdf`，2026-12-20 晚增量；基线 `c6c2ad2`）。
3. 跑一次 `compileDebugKotlin`（~1 分钟）确认环境可用；再决定是否 `testDebugUnitTest assembleRelease`（基线 400 例全绿，APK 2.2.0 / 220，2026-12-20 晚重出）。
4. 若本轮要改：先在本文件 §8 查有没有踩过的坑；UI 改完跑 `testDebugUnitTest`（尤其 `GlassUnchangedGuardTest`、`ThemeStyleTest`、`AssetParseTest`、`Lora*Test`）。
5. 出包后更新 `versionName/versionCode`、复制新 APK、删旧 APK、更新本 README §0/§8/§9、本地 commit（不 push）。
6. 若涉及插件/PC 相册：确认 `custom_nodes\comfyui-WYGZT` junction 指向 `comfyui-WYGZT\`（唯一插件）；跑 `tests\smoke_routes.py`（基线 32 项 PASS）；改 demo 后跑 `gen_plugin.py` + `gen_index.py`；`/queue` 空闲时重启 ComfyUI（**先设 `PYTHONIOENCODING=utf-8`、`PYTHONUTF8=1`**，否则日志 emoji 在 GBK 管道下会让启动失败），看日志 `[comfyui-WYGZT] v2.0.0 routes registered...`；线上只读冒烟 `/gallery` 200、`/gallery/houtai_db.py` 404、`/houtai/assets/query?...limit=3` 恰 3 条且全为 `kind=image`；同步插件/PC 文档。
