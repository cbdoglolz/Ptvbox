# Ptvbox `1.0.4-c5`（`versionCode = 49`）候选更新报告

- **版本**：`1.0.4-c5`（`versionCode = 49`，本地候选版，未提交/未推送/未发布；正式公开版仍为 `v1.0.3` / `44`）
- **日期**：`2026-11-29 14:48 Asia/Shanghai`
- **交付产物**（已自动覆盖旧 `c4` 候选双包）：
  - 通用原签名 APK：[Ptvbox-1.0.4-c5.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c5.apk) — SHA-256: `722df0358e437544cbcb761dbeedb88b2b125742000b153f19711bf966ad5a82`
  - ARM 原签名 APK（已安装并实测于所有者 Homatics Box R 4K Plus）：[Ptvbox-1.0.4-c5-ARM.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c5-ARM.apk) — SHA-256: `d8b2be30d5bdde0522045981bfc59bab9300e462f1f464f47d2271d7cc45c9c1`

---

## 1. 本次修复与改进内容（响应 Homatics 实机体验反馈）

1. **彻底根治「一直按着下键向左飞到设置按钮」**（[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[CinemaDetail040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/CinemaDetail040.kt)、[Settings040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Settings040.kt)、[MainActivity.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/MainActivity.kt)）：
   - 根因：此前 `focusProperties { exit = ... }` 未搭配 `.focusGroup()`，导致 Android TV 二维焦点搜索仍会越界跳入左侧导航栏底部的设置图标。
   - 修复：全量改为 Compose 新版 `focusProperties { onExit = { if (requestedFocusDirection == FocusDirection.Down) cancelFocusChange() } }.focusGroup()`，并在左侧 `NavigationRail` 叠加 `onEnter` 禁止向下方向进入（左键进入与栏内上下完全不受影响），实现双重锁死。
2. **「加载单集详情」按钮紧邻「季与单集」右侧**（[SeasonEpisodes040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/SeasonEpisodes040.kt)）：移除原 `weight(1f)` 推远布局，按钮与防卡顿提示直接排在「季与单集」右侧不远处。
3. **未上映 / 今日更新集数检测**（[SeasonEpisodes040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/SeasonEpisodes040.kt)、[EpisodeCard054.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/EpisodeCard054.kt)）：
   - 新增 `EpisodeAvailability104`：
     - **未来日期（`airDate > 今天`，或无 TMDB Key 时整部剧首播日 `releaseDate > 今天`）**：标记为 `UNRELEASED`，视觉置灰并显示 `未播`，**光标可移上去但点击不会触发播放**，改为提示预计上映日期；
     - **当天更新（`airDate == 今天`，如 11 月 29 日下午 16:00 vs 晚上 22:00）**：18:00 前标注 `今日更新` 提示但**不锁死点击**，18:00 后转为正常可播状态，确保晚上资源站出源后随时可直接搜源播放；
     - **豆瓣无 TMDB Key 边界说明**：豆瓣公开详情接口仅返回总集数与首播日期，不返回单集逐集播出表，因此在未配置 TMDB Key 时只能检测整剧尚未开播，无法凭豆瓣判断在播剧后半段具体哪一集未播（配置 TMDB Key 后可逐集精确识别）。
4. **单集卡片去重「继续播放」与封面角标隐藏**（[EpisodeCard054.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/EpisodeCard054.kt)）：移除展开卡片剧照左下角「▶ 继续播放」角标及底部时间左侧「继续播放 · 」前缀，仅保留底部简洁时间与按比例进度条。
5. **播放结束 / 剩余 ≤ 15 秒自动标记「已看」**（[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)）：`saveProgress` 在自然播完或总时长 > 30 秒且剩余 ≤ 15 秒时，自动将当前剧集单集标记（或电影状态）写为 `WatchState.COMPLETED`（右下角自动变为已看 `✓`）。
6. **左下角自动播放下一集卡片放大两圈 + 深紫色渐变半透明背景**（[PlaybackHud104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PlaybackHud104.kt)）：卡片宽度 `246dp → 384dp`，封面 `124×72dp → 168×96dp`，字号提升至 `18sp / 14sp / 16sp / 13sp`，背景改为深紫渐变半透明（`#DE3B1870 → #D1211145 → #DE130A2B`）配紫色描边。

---

## 2. 验证证据

- **JVM 单元测试**：**188 / 188 全部通过**（含 `EpisodeAvailability104` 未来未播 / 当天 16:00 vs 22:00 / 豆瓣整剧未开播单测）。
- **Homatics Box R 4K Plus 实机压测通过（`192.168.2.114:5555`，Android 14，`1920×1080`）**：
  - 首页连按 **28 次下键**：光标稳停最后一行海报（`FX战士久留美`），未飞到设置按钮；
  - 详情页连按 **25 次下键**：光标稳停底部相似推荐（`剑来 第二季`），未飞到设置按钮；
  - 详情页「季与单集」右侧紧邻显示切换按钮与卡顿提示，并正确记住了上次展开状态；
  - 设置页连按 **15 次下键**：光标稳停 `关于 Ptvbox`，右侧保持 `手机扫码局域网`（未按确认不切换），未飞出设置页。
- 测试后已 `am force-stop com.cbdog.ptvbox`，Homatics 盒子保留已编译 `speed-profile` 的 `Ptvbox-1.0.4-c5-ARM.apk`。

---

## 3. 需求对照与下一步

- [x] `1.0.4-c5`：双重锁定 `DPAD_DOWN` 不飞出设置按钮、按钮紧邻「季与单集」、未上映/今日更新集数检测、去重「继续播放」与封面角标、剩余 ≤ 15 秒自动标已看、左下角下一集卡片放大两圈 + 深紫半透明渐变（188 JVM + Homatics 实机验证）
- [ ] **下一批（`1.0.4-c6`）**：首页 V3 筛选界面 + TMDB Discover / 豆瓣真实分页组合查询
- [ ] **再下一批（`1.0.4-c7`）**：独立 TVBox 多订阅管理（仅在导入过 TVBox 源后站点页才显示 `TVBOX 源` 按钮）
- [ ] 正式版 `v1.0.4` 前排查修复 `v1.0.3` 应用内更新下载/校验失败；原生手机与完整 PC 对等属长期规划
