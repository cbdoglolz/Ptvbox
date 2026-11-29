# Ptvbox `1.0.4-c3`（`versionCode = 47`）候选更新报告

- **版本**：`1.0.4-c3`（`versionCode = 47`，本地候选版，未提交/未推送/未发布；正式公开版仍为 `v1.0.3` / `44`）
- **日期**：`2026-11-29 13:05 Asia/Shanghai`
- **交付产物**（已自动覆盖旧 `c2` 候选双包）：
  - 通用原签名 APK：[Ptvbox-1.0.4-c3.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c3.apk) — SHA-256: `65f4d42c1ac9ab6e3e56aa4815d70fbf35019a9d30baf024c889cc04981ff91f`
  - ARM 原签名 APK：[Ptvbox-1.0.4-c3-ARM.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c3-ARM.apk) — SHA-256: `ce603731c64b37bb7b4301e0874acd2d5bc593e5419ad5e90be5e8b53f66a821`

---

## 1. 本次变更内容（第 1 批：冷启动/首页降载 + 前台光标移动不掉帧 + 侧栏返回可见性）

### A. 冷启动与后台负载（面向 Homatics Box R 4K Plus：S905X4 4×A55 + Mali-G31 MP2 + eMMC）
1. **移除首次安装主线程 `AndroidKeyStore` 同步阻塞**（[PtvApplication.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvApplication.kt)）：将 `NetworkPolicy.apply(this)` 移至 `Dispatchers.IO` 后台执行，不再阻塞第 0 帧。
2. **ExoPlayer 延迟初始化**（[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)）：改为按需懒创建 `ensurePlayer()`，首页冷启动期间 0 次创建 `ExoPlayer` / 音频会话 / Media3 线程；同步保护 `init` 轮询、`onForeground`、`onExternalBackground`、`saveProgress`、`stopInternal105`、`onCleared`。
3. **移除无消费者 `dashboard` 全链 + 同键请求去重 + `syncHome` 首屏后延**（[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)）：删除完全未渲染的 `dashboard`/`loadDashboard()`；新增 `activeFeedKey104` 阻止同源/同分类并发重复拉取；将 `syncHome()`（Launcher 桌面频道同步）推迟 10 秒并放入 `Dispatchers.IO`。
4. **SQLite WAL + 单事务批量写入 + `SecretStore` 内存缓存**（[Library.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Library.kt)、[Network.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Network.kt)）：开启 SQLite `WAL` 模式，目录与搜索结果由逐条写入改为单事务 `cacheAll()` 且未变更行直接跳过；`SecretStore` 读入 `ConcurrentHashMap` 缓存，`save()` 时失效；后台封面下载并发由 `4` 降至 `2`（[HomeArtwork.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeArtwork.kt)）。
5. **海报/评分补全队列重构 + 删除重复 TMDB `/images` 网络请求**（[Presentation050.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Presentation050.kt)）：
   - 2 并发 worker、Hero 可见优先（`priority = true`）、切分类时 `advanceGeneration()` 自动丢弃过期旧任务、队列上限 64；
   - `presentation_v5` 建表仅初始化一次，移除缓存命中时的 `UPDATE stamp` 写库，`trimPresentation` 每 40 次写入执行一次；
   - 删除第 2 次重复请求 TMDB `/images`；列表缩略图不再强制拉取豆瓣 `/view/photo/l/` 大原图（Hero 与详情页仍保留高清图）。

### B. 前台光标移动不掉帧（Mali-G31 MP2 / Compose 热路径）
1. **单作品局部订阅 `PresentationStore104`**（[Presentation050.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Presentation050.kt)、[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[Hero053.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Hero053.kt)、[ProviderRatings.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/ProviderRatings.kt)）：以 `ConcurrentHashMap<String, MutableState<...>>` 替代全局 `presentations` / `linkedRatings` 整图 `Map` 状态；后台补完 1 部作品仅重组该 1 张卡片，不再触发全屏可见海报集体闪动重组。
2. **移除所有焦点卡片的 GPU 离屏模糊 `Glow(5.dp)` + 精简短按组件树**（[InputButton.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/InputButton.kt)）：改为 `Glow.None`（保留清晰的霓虹渐变高亮边框与底色），且普通非长按卡片跳过 `CompositionLocalProvider` / `DisposableEffect` / `rememberCoroutineScope`。
3. **海报卡片与首页滚动热路径降载**（[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[Interaction051.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Interaction051.kt)）：
   - `CinemaHome` 缓存 `rows` / `rowKeys`，并将 `heroVisible` 改为 `derivedStateOf`（消除 60fps 滚动重组）；
   - `CinemaPoster` 删除重复外层 `.border`，缩放动画下沉至 `graphicsLayer`，Coil 明确限制解码尺寸 `320×480`（`Precision.INEXACT`）；
   - `NowPlayingTriangle` 将 60fps 动画读取下沉至 `graphicsLayer` / `Canvas` 绘制阶段，后台有播放会话时在首页 0 重组；
   - `pagedDown051` 在非 `DirectionDown` 按键时立即短路返回，零集合分配。

### C. 侧栏返回 Home 可见性修复
- [TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt) `NavigationRail`：从 `railState104.scrollToItem(if (m.current != null) 1 else 0)` 改为 `scrollToItem(0)`，确保后台存在播放会话、按返回回到左侧栏并聚焦 `首页` 时，第 0 项「返回播放」与第 1 项「首页」同时完整可见。

---

## 2. 验证证据

### 自动化测试（JVM）
- 新增 [HomePerf104Test.kt](file:///D:/Ptvbox/app/src/test/java/com/cbdog/ptvbox/HomePerf104Test.kt)，覆盖 `PresentationStore104` 单键状态隔离、冷启动/首页/光标/侧栏全部回归断言。
- `./gradlew testDebugUnitTest`：**187 / 187 全部通过**（0 失败、0 错误、0 跳过）。
- `./gradlew assembleRelease` 与 ARM 构建：`BUILD SUCCESSFUL`，双包原签名产出至 `artifacts/candidate-v1.0.4/`。

### 隔离静音 BlueStacks 模拟器实测（`127.0.0.1:5556`，`1920×1080 / 240dpi`，与 `c2` 同机同分辨率对比）

| 指标 | `1.0.4-c2` 基线 | `1.0.4-c3` 实测 | 变化 |
|---|---:|---:|---:|
| 冷启动 `am start -W` `TotalTime` | `1208 ms` | **`860 ms`** | **-28.8%** |
| 冷启动内存 PSS | `93.6 MiB` | **`84.4 MiB`**（`86,379 KB`） | **-9.8%** |
| 顶部/侧栏 49 次方向键 P50 / P95 / P99 | `5 / 18 / 26 ms` | **`5 / 10 / 16 ms`**（Jank `1.07%`） | **P95 -44.4% / P99 -38.5%** |
| 海报墙 49 次方向键 P50 / P95 / P99 | `5 / 18 / 26 ms` | **`5 / 16 / 18 ms`**（Jank `4.84%`） | **P95 -11.1% / P99 -30.8%** |
| 浏览期间内存 PSS | `122.4 MiB` | **`78.6 – 83.2 MiB`** | **-32.0% ~ -35.8%** |

- **视觉核查**：已人工核对首页首屏、导航焦点框（移除 `Glow` 模糊后霓虹边框依旧清晰锐利）、左侧栏焦点与海报墙滚动截图，无错位、裁切或图片发糊。
- **测试收尾**：全程静音（`STREAM_MUSIC = 0`），测试完毕已执行 `am force-stop com.cbdog.ptvbox`（`pidof` 为空）并恢复原媒体音量 `15/15`；未触碰任何物理电视盒。

### 物理设备证据（未验收）
- **未在 Homatics Box R 4K Plus、Shield TV 或手机实体设备安装/实测**；本轮仅交付原签名候选 APK 供所有者手动验证，不能将模拟器指标等同于实机验收。

---

## 3. 需求对照清单与后续范围

- [x] 冷启动主线程阻塞消除（KeyStore 离主线程、ExoPlayer 懒创建、移除无消费 `dashboard`、延迟桌面通道同步）
- [x] 首页数据写入/补全降载（SQLite WAL + 单事务批量写 + 删除重复 TMDB `/images` + 2 并发可见优先队列 + 代次取消）
- [x] 软件内光标移动不掉帧优化（`PresentationStore104` 单卡片局部重组、移除 GPU `Glow` 离屏模糊、海报 `320×480` 解码限制、`derivedStateOf`、`graphicsLayer` 动画下沉、D-pad 监听短路）
- [x] 侧栏返回聚焦 `首页` 时同时保留第 0 项「返回播放」可见
- [x] 187 项 JVM 单元回归 + 静音模拟器实测对比 + 双原签名候选 APK
- [ ] **物理设备验收**：Homatics Box R 4K Plus 首次安装启动与高频遥控器连按体感、手机触摸实机验证
- [ ] **第 2 批（`1.0.4-c4`，待实施）**：首页 V3 筛选界面（6 项单选入口 `剧集/电影/动画/综艺/纪录片/儿童` + 4 行独立多选 + 持续按下直达 `应用筛选`）及 TMDB Discover / 豆瓣真实分页组合查询
- [ ] **第 3 批（`1.0.4-c5`，待实施）**：独立 TVBox 多订阅管理（**遵循所有者要求：仅在用户导入至少 1 个 TVBox 源后，站点页才显示 `TVBOX 源` 按钮**；首次导入保留在设置与手机扫码页）、相对路径、`urls` 多仓选择与站点列表内存缓存
- [ ] **正式版 `1.0.4` 前评估**：Release R8 + Baseline Profile、`v1.0.3` 应用内更新下载/校验失败根因定位与修复、完整 PC 对等 / 原生竖屏手机 App（长期规划）
