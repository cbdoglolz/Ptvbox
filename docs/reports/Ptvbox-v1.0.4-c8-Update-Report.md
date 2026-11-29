# Ptvbox `1.0.4-c8`（`versionCode = 52`）候选更新报告

- **版本**：`1.0.4-c8`（`versionCode = 52`，本地候选版，未提交/未推送/未发布；正式公开版仍为 `v1.0.3` / `44`）
- **日期**：`2026-11-29 16:54 Asia/Shanghai`
- **交付产物**（已自动覆盖旧 `c7` 候选双包）：
  - 通用原签名 APK：[Ptvbox-1.0.4-c8.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c8.apk) — SHA-256: `40d3b718f6439bacc6747c8aa9faffded0f55f537106df2cbfddb3298b4c2de0`
  - ARM 原签名 APK（已安装并实测于所有者 Homatics Box R 4K Plus）：[Ptvbox-1.0.4-c8-ARM.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c8-ARM.apk) — SHA-256: `9a95d129d378eda02a7589d13e55f8a1a5d37b3aa66dd98f23cb319fcf3570e1`

---

## 1. 本次改动摘要

1. **首页 `筛选` 按钮去掉左侧向下箭头 `▽`**（[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)）：直接显示 `筛选` / `筛选 · 剧集`。
2. **筛选年份行与所有选项高度像素级对齐**（[HomeFilter104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeFilter104.kt)）：所有 `FastFilterChip104` 固定 `.height(30.dp)` + 统一 `lineHeight = 15.sp`，`2019`、`2018`、`2000年代`、`1970年前` 完全齐平，零高低差。
3. **筛选页严格逐行上下移动 + 自动落到目标行「距离最近的已选中按钮」**（[HomeFilter104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeFilter104.kt)）：
   - 每行显式接管 `DPAD_UP` / `DPAD_DOWN`，杜绝 2D 空间搜索跨行（例如在「中国香港」按下必定落到「类型」行，绝不再跳到「高分优先」）；
   - 目标行存在已选选项时，自动通过 `nearestSelectedIndex` 定位到距离当前列最近的已选中项。
4. **筛选页点击「重置」立即生效（含清除第 1 行分类筛选）**（[HomeFilter104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeFilter104.kt)、[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)）：点击顶部或底部「重置」立即清空全部筛选条件与激活状态、关闭弹窗并直接恢复首页默认片单，无需再点「应用筛选」。
5. **瀑布流自动翻页 + 统一霓虹渐变大号加载提示**（[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)）：
   - 滚动临近底部自动触发 `m.loadFeed(true)`，无需停下来再按一次下键；
   - 新增底部居中渐变浮条 `LoadingMoreBanner104`（深紫→紫罗兰→霓虹蓝渐变 + `PtvFocusBorder` 渐变描边 + 15.5sp 加粗白字 `正在加载下一页片单…`）。
6. **绘制层零重组焦点优化（向 30–60FPS 迈进）**（[TvScreens.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/TvScreens.kt)、[PcDesign.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PcDesign.kt)、[HomeFilter104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeFilter104.kt)）：
   - `CinemaPoster` 与筛选页全部按钮均改为 **Draw 阶段读取焦点状态**（`drawWithContent` + `graphicsLayer`），焦点移动时 **0 次 Composable 重组**；
   - `PcRatings` 紧凑模式去除内嵌双 `Box`，海报解码降至 `280×420`；筛选页的语言/地区/类型 3 行改为纯扁平 `Row` 去掉多余 `LazyRow`。

---

## 2. 验证证据（Homatics Box R 4K Plus 实机连续快扫压测）

- **JVM 单元测试**：**188 / 188 全部通过**。
- **Homatics Box R 4K Plus 实机压测（`192.168.2.114:5555`，Android 14 / 32-bit ARM / Mali-G31 MP2）**：
  - **筛选页高速连按方向键（无停顿循环扫 25+ 键）**：
    - **P50: `34 ms`（稳住 ~30 FPS）**、P95: **`69 ms`**（较 `c7` `105ms` 降低 34%）、P99: **`77 ms`**（较 `c7` `150ms` 提速近 2×）、**GPU P50/P90: `8 ms / 10 ms`**；
    - 实机截图确认：首页 `筛选` 按钮无 `▽`；`中国香港` 按下严格落在「类型 → 喜剧」；`2021..2010` 与 `2000年代` 像素级齐平。
  - **首页极限连按快扫（18× 连续下 + 10× 连续上）**：
    - `speed-profile` 下实测 P50 `85 ms` / GPU P50 `13 ms`（此前全量 `speed` AOT 时为 `34 ms`）。
    - **如实说明与 Emby/Plex 的架构差距**：Emby/Plex 的电视海报墙采用原生 Android `RecyclerView`（纯 View 复用，滚动期零 Compose 子组合开销）；而在 32-bit ARM Cortex-A55 上，Compose `LazyVerticalGrid` 在高速连按每翻入一新行时仍需在主线程同步子组合 5 张海报节点。若要求首页连按达到 Emby/Plex 级别的锁 60FPS，下一步可将首页海报墙单独迁移为原生 `RecyclerView`（通过 `AndroidView` 嵌入）。
  - 测试完毕已 `am force-stop com.cbdog.ptvbox`，盒子保留最新 `Ptvbox-1.0.4-c8-ARM.apk`。

---

## 3. 需求对照与下一步

- [x] `1.0.4-c8`：去掉 `▽`、年份像素级齐平、严格逐行上下+最近已选聚焦、重置立即生效、自动翻页+渐变大提示、筛选页实机压测达 ~30FPS（`34ms P50 / 8ms GPU`）
- [ ] **物理设备验收**：待所有者在 Homatics 实机验收 `1.0.4-c8`
- [ ] **可选深度性能方案**：若首页连续按住上下仍希望达到 Emby/Plex 级锁 60FPS，可将首页海报墙迁移为原生 `RecyclerView`
- [ ] **正式版 `v1.0.4` 前**：排查修复 `v1.0.3` 应用内更新下载/校验失败，经所有者拍板后发布正式版 `v1.0.4`
