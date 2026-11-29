# Ptvbox `1.0.4-c6`（`versionCode = 50`）候选更新报告

- **版本**：`1.0.4-c6`（`versionCode = 50`，本地候选版，未提交/未推送/未发布；正式公开版仍为 `v1.0.3` / `44`）
- **日期**：`2026-11-29 15:22 Asia/Shanghai`
- **交付产物**（已自动覆盖旧 `c5` 候选双包）：
  - 通用原签名 APK：[Ptvbox-1.0.4-c6.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c6.apk) — SHA-256: `dff02b3064747fb95d857d6d36e6b1ce96c2c7445ca86a8e4258c8e0d7fd351e`
  - ARM 原签名 APK（已安装并完成 `speed-profile` 编译于所有者 Homatics Box R 4K Plus）：[Ptvbox-1.0.4-c6-ARM.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c6-ARM.apk) — SHA-256: `1839d985a44b2a5ea6c29531d4d1f2b5f1c7d507cf1063d87fb85fcd031c0eee`

---

## 1. 本次变更内容

### A. 瀑布流底部加载更多提示与交互明确
- [Interaction051.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Interaction051.kt)、[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)：
  - 保留「到达底行 → 再短按一次下键（`repeatCount == 0`）才加载更多」，绝不在长按下键时静默触发；
  - 触发加载时立即弹出明显提示 **`正在加载下一页片单…`**（或无更多时提示 **`已显示当前全部片单`**），同时强化底部 `MoreHint051` 状态条视觉对比度。

### B. 全局焦点边界治理（杜绝上下左右飞到远处按钮）
- [Interaction051.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Interaction051.kt)：新增通用 `Modifier.trapFocusEdges104(up, down, left, right)`（基于 `.focusGroup()` + `onExit` 精准拦截）。
- [CinemaDetail040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/CinemaDetail040.kt)、[SeasonEpisodes040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/SeasonEpisodes040.kt)、[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[Sites040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Sites040.kt)：
  - **详情页每一行横向列表**（操作栏、季与单集、出品方、演职员、同系列、相关版本、每行 5 列推荐）以及详情页根网格全部锁定 `right = true` + `down = true`，彻底消除「在下方一直按右键飞回顶部 TMDB 评分右侧删除按钮」的 2D 空间焦点跳转问题；
  - 首页网格/继续观看行/分类行、站点页网格、筛选弹窗、TVBox 管理弹窗全部加装边界锁。

### C. 无 TMDB Key 也能检测未上映 / 未更新集数（多源融合）
- 新增 [EpisodeSchedule104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/EpisodeSchedule104.kt) 并接入 [EpisodeCatalogRepository.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/EpisodeCatalogRepository.kt)、[SeasonEpisodes040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/SeasonEpisodes040.kt)、[EpisodeCard054.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/EpisodeCard054.kt)：
  1. **免费免 Key 逐集播出表**：无 TMDB Key 时，自动在后台查询 **Bangumi 公开 API**（动画/中日韩剧）与 **TVMaze 公开 API**（欧美/日韩剧）补全每一集的 `airDate`；
  2. **TVBox 同款片源最大集数信号**：对于本年度在播新剧，结合已加载片源站点的实际最大可用集数（`siteUpdatedTo`），超出当前已更新集数的后续集数自动置灰显示 `未播`，光标可移上去但不可点击起播；
  3. **当天更新（如 11 月 29 日 16:00 vs 22:00）**：18:00 前显示 `今日更新` 提示但允许点击尝试搜源，18:00 后转为正常可播。

### D. 首页 V3 筛选页（严格还原 V3 视觉与 D-pad 交互 + 真实分页查询）
- 新增 [HomeFilter104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeFilter104.kt)，接入 [Network.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Network.kt)（`Metadata.filterFeed104`）、[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)、[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)：
  - 首页分类栏右侧新增 **`▽ 筛选`** 入口按钮（激活时高亮并显示当前筛选摘要）；
  - 完整 V3 弹窗：顶部 6 项必选单选（`剧集 / 电影 / 动画 / 综艺 / 纪录片 / 儿童`，无多选开关）+ 4 行独立 `多选` 开关（`年份` 2026–2010 逐年与更早十年分段横滑、`语言`、`国家/地区`、`类型`）+ 底部 `重置` 与 `应用筛选`；
  - 持续按 `DPAD_DOWN` 统一落定并停留在 **`应用筛选`**，四边锁死不飞出；
  - 真实后端分页查询：TMDB 走 `/3/discover/{movie|tv}` 真实组合参数，豆瓣/Netflix 走 `rexxar/api/v2/{movie|tv}/recommend` 真实标签分页。

### E. 独立 TVBox 多订阅源接入与管理（严格按需显现）
- 新增 [TvBoxRepos104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvBoxRepos104.kt)，接入 [Network.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Network.kt)、[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)、[Sites040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Sites040.kt)：
  - **条件显示硬规则**：站点页顶部的 **`TVBOX 源`** 按钮**仅在用户已导入至少 1 个 TVBox 源后才会出现**（首次导入仍走设置 → 点播与直播配置或手机扫码页）；已有旧私人订阅自动平滑迁移保留；
  - 支持多仓独立自定义名称 ↔ 地址管理、启用/停用、单仓刷新（失败自动保留上次可用快照 `lastGood`）、编辑、删除；
  - 支持相对路径解析（`./spider.jar`、`../sub.json`）、`urls` 多仓索引勾选导入、命名空间隔离（`tvbox:{repoId}:{siteKey}`）及 `Sites.all()` 内存缓存。

---

## 2. 验证证据

- **JVM 单元测试**：**188 / 188 全部通过**（含新增 V3 筛选选项/日期区间映射、TVBox 相对路径与 `urls` 多仓解析、站点最大集数未播判断、`TVBOX 源` 条件显隐与边界锁单测）。
- **隔离静音 BlueStacks 实测通过**（`127.0.0.1:5556`，`1920×1080/240dpi`，测毕已 `force-stop` 并恢复音量 `15/15`）：
  - 冷启动 `540 ms`（且实测提前捕获并修复了 `PtvModel` 属性声明顺序导致的初始化 NPE）；
  - 实机截图确认 V3 筛选弹窗布局与设计稿一致、选中 `2024` 后连按 10 次下键稳停 **`应用筛选`**、点击确认实时返回 2024 豆瓣剧集（《小巷人家》《玫瑰的故事》）、右上角提示 `正在加载下一页片单…`。
- **Homatics Box R 4K Plus 安装状态**：已将修复后的 `Ptvbox-1.0.4-c6-ARM.apk` 覆盖安装并完成 `speed-profile` 编译（安装时检测到电视前端为 Google 账号选择页，未操作界面，待所有者在电视上直接体验）。

---

## 3. 需求对照与下一步

- [x] 瀑布流底部再按下键加载更多 + 明确提示文案与 Toast
- [x] 全局焦点边界锁（含详情页下方右键绝不飞回顶部 TMDB 删除按钮）
- [x] 无 TMDB Key 多源未上映集数检测（Bangumi + TVMaze + 片源站最大集数信号）
- [x] 首页 V3 筛选界面与 TMDB / 豆瓣真实分页组合查询
- [x] 独立 TVBox 多订阅管理（仅导入 TVBox 源后站点页才显示 `TVBOX 源` 按钮）
- [ ] **物理设备验收**：所有者在 Homatics 实机验收 V3 筛选、多源未播置灰、详情右键边界及 TVBox 多订阅导入
- [ ] **正式版 `v1.0.4` 前评估**：`v1.0.3` 应用内更新下载/校验失败定位修复；原生竖屏手机与完整 PC 对等属长期规划
