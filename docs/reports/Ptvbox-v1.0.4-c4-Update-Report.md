# Ptvbox `1.0.4-c4`（`versionCode = 48`）候选更新报告

- **版本**：`1.0.4-c4`（`versionCode = 48`，本地候选版，未提交/未推送/未发布；正式公开版仍为 `v1.0.3` / `44`）
- **日期**：`2026-11-29 14:15 Asia/Shanghai`
- **交付产物**（已自动覆盖旧 `c3` 候选双包）：
  - 通用原签名 APK：[Ptvbox-1.0.4-c4.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c4.apk) — SHA-256: `c6ce88ef508fe0f5a398eb69e676d93cc2f83f508f8aa7084a8d18e784fb15e6`
  - ARM 原签名 APK（已安装并实测于所有者 Homatics Box R 4K Plus）：[Ptvbox-1.0.4-c4-ARM.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c4-ARM.apk) — SHA-256: `14e0a5ff2021072ada71e2d9b58fac6783b67fc88c1332128abc35f5554f2329`

---

## 1. 本次变更内容（针对 Homatics 实机卡顿深层根因 + 详情/设置/更新交互重构）

### A. 实机卡顿深层根因定位与修复（Homatics Box R 4K Plus，Android 14 / 32-bit ARM / Mali-G31 MP2）
1. **开启 Release R8 优化 + 内置 Baseline Profile**（[build.gradle.kts](file:///D:/Ptvbox/app/build.gradle.kts)、[proguard-rules.pro](file:///D:/Ptvbox/app/proguard-rules.pro)、[baseline-prof.txt](file:///D:/Ptvbox/app/src/main/baseline-prof.txt)）：
   - 根因：此前 `isMinifyEnabled = false` 且无 Baseline Profile，卸载重装后 ART 以 `status=verify` 纯解释执行未内联的 Compose 字节码，在 4×A55 上仅 UI 线程每帧就高达 `121–400ms`。
   - 修复：开启 R8（保留 `com.cbdog.ptvbox.**` / `SpiderBridge` / Gson / OkHttp / Media3 / BouncyCastle 等必要类）并集成 `androidx.profileinstaller:profileinstaller:1.4.1` 与热路径 `baseline-prof.txt`。
2. **移除详情页全屏 `1920×1080` GPU 离屏高斯模糊 `.blur(7.dp)`**（[CinemaDetail040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/CinemaDetail040.kt)）：改为低分辨率解码（`480×270`）背景图 + 平滑暗色渐变遮罩，消除 Mali-G31 MP2 每帧重绘全屏模糊的 25–45ms 开销；同时将底部「关联与相似推荐」按行虚拟化（`itemsIndexed`），避免一次实例化 20–40 张海报。
3. **首页与海报卡片极简化**（[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[PcDesign.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PcDesign.kt)、[Presentation050.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Presentation050.kt)）：
   - `CinemaPoster` 去除重型 `TvMaterial3.Button` 包装改为扁平 `Box` + 焦点时按需 `graphicsLayer`；为 `LazyVerticalGrid` 全量项补充 `contentType` 复用槽位；
   - `workFocus` 仅在真正需要恢复焦点时才创建 `FocusRequester` / `LaunchedEffect`；`presented050` 对非优先列表卡增加 160ms 防抖并跳过已有缓存。

### B. 详情页「季与单集」折叠 / 展开 + 进度条
- [SeasonEpisodes040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/SeasonEpisodes040.kt)、[EpisodeCard054.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/EpisodeCard054.kt)、[TvPreferences.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvPreferences.kt)：
  - 标题右侧新增 **`加载单集详情` / `折叠单集详情`** 切换按钮，右侧提示 `部分设备展开后可能卡顿，可随时折叠`。
  - **默认折叠 + 自动记忆**：未修改设置时默认折叠；展开/折叠后自动记住上次状态；「设置 → 界面」新增 **`单集详情默认展开`** 开关。
  - **折叠状态**：不加载单集剧照/评分/简介；季号为紧凑标签，集数为完整数字网格方块，已播放集底部直接显示按播放比例绘制的进度条。
  - **展开状态**：加载剧照（限制 `360×202` 解码）、评分、简介；移除导致 60fps 全卡重组的 `animateFloatAsState` 与逐卡扫描播放记录；**「继续播放」** 醒目高亮（封面角标 + 加粗高亮文案），并在时间下方新增一行按比例播放进度条。

### C. 光标边界锁定（禁止向下飞出至设置按钮或页面外）
- [TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[CinemaDetail040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/CinemaDetail040.kt)、[Settings040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Settings040.kt)、[Interaction051.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Interaction051.kt)：
  - 首页、详情页、设置页左右栏均加装 `FocusDirection.Down -> FocusRequester.Cancel` 出口锁；
  - 首页到达最底行时停留在底行不飞出，再次短按下键（`repeatCount == 0`）触发加载更多作品。

### D. 设置页交互改造
- [Settings040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Settings040.kt)：
  - 点击左侧导航栏「设置」按钮后，焦点落在左侧菜单 **`手机扫码局域网`**，不再自动跳到右侧「点击扫码」；
  - 左侧菜单上下移动时，右侧页面保持不变，**必须按确认键（OK/点击）** 才切换右侧内容；按右键可进入当前右侧面板；
  - 左右栏底部均锁定向下不飞出设置页。

### E. 启动自动检查更新弹窗
- [AppUpdates040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/AppUpdates040.kt)、[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)、[MainActivity.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/MainActivity.kt)：
  - 每次启动延迟 2.5 秒在后台 IO 自动检测 GitHub Latest Release；
  - 发现比当前更新的正式版时弹窗显示 **最新版本** 与 **更新时间**，提供三项操作：**`前往更新`**（直达设置 → 关于与更新）、**`取消`**、**`不再提示该版本`**（记录忽略版本，发布更新版本时仍会再次提示）。

---

## 2. 验证证据

### 自动化测试（JVM）
- `./gradlew testDebugUnitTest`：**188 / 188 全部通过**（含新增 `detailEpisodesSettingsAndStartupUpdateContractsHold` 覆盖全部新契约与版本/时间解析）。

### 实体设备实测（经所有者授权直连 Homatics Box R 4K Plus，`192.168.2.114:5555`，Android 14，`1920×1080`）

| 实机指标（Homatics Box R 4K Plus） | 优化前（未开 R8/BP） | `1.0.4-c4`（R8 + BP + 极简卡 + 折叠单集） | 改善 |
|---|---:|---:|---:|
| 冷启动 `am start -W` | `1787 ms` | **`1096 ms`** | **-38.7%** |
| 首页 16× 连续下键 P50 / P95 / P99 | `121 / 400 / 400 ms` | **`48 / 150 / 150 ms`**（全 AOT `34 / 89 / 117 ms`） | **2.5× – 3.6×** |
| 首页 16× 连续下键 GPU P50 | `20 ms` | **`7 ms`** | **2.9×** |
| 首页浏览内存 PSS | `131.6 MiB` | **`110.4 MiB`** | **-16.1%** |
| 详情页 14× 右键 + 8× 下键掉帧率 | `82.54%` | **`19.09%`** | **掉帧减少 4.3×** |
| 详情页 P50 / P95 / P99 | `89 / 250 / 350 ms` | **`38 / 69 / 150 ms`** | **2.3× – 3.6×** |

- **实机截图人工核查通过**：
  - 首页连续 16 次下键后焦点稳停最后一行，未飞出到设置按钮；
  - 详情页默认折叠为 9 列紧凑数字单集网格，右上显示 `加载单集详情` 按钮及防卡顿提示；
  - 点击设置后焦点稳停左侧 `手机扫码局域网`，连按两次下键移至 `界面` 时右侧仍保持 `手机扫码局域网`，按确认键后右侧才切换至 `界面`。
- 实测结束后已 `am force-stop com.cbdog.ptvbox` 保持设备整洁，并保留 `Ptvbox-1.0.4-c4-ARM.apk` 供所有者继续体验。

---

## 3. 需求对照与后续范围

- [x] R8 优化 + Baseline Profile + 极简海报卡 + 移除详情全屏 GPU 模糊 + 推荐行虚拟化（Homatics 实机验证提速 2.3×–4.3×）
- [x] 首页 / 详情页 / 设置页底部光标锁定不飞出；首页底行再短按一下加载更多
- [x] 详情页「季与单集」默认折叠数字网格 + `加载单集详情` 切换 + 卡顿提示 + 记忆上次状态 + 设置页默认开关 + 折叠/展开进度条与醒目「继续播放」
- [x] 设置页入口停在 `手机扫码局域网`、左侧上下移动右侧不变、按确认才切换、底部不飞出
- [x] 启动自动检查更新弹窗（最新版本 + 更新时间 + 前往更新 / 取消 / 不再提示该版本）
- [ ] **下一批（`1.0.4-c5`）**：首页 V3 筛选界面（6 项单选入口 + 4 行独立多选 + 持续按下直达 `应用筛选`）与 TMDB Discover / 豆瓣真实分页组合查询
- [ ] **再下一批（`1.0.4-c6`）**：独立 TVBox 多订阅管理（**仅在导入过 TVBox 源后站点页才显示 `TVBOX 源` 按钮**）
- [ ] **正式版 `v1.0.4` 前评估**：`v1.0.3` 应用内更新下载/校验失败定位修复；原生竖屏手机与完整 PC 对等属后续长期规划
