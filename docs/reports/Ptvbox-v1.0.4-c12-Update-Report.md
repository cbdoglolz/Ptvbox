# Ptvbox `1.0.4-c12` 更新报告（`versionCode = 56`）

- **版本**：`1.0.4-c12`（本地测试候选，自动覆盖 `c11`；公开正式 Release 仍为 `v1.0.3 / 44`）
- **时间**：`2026-11-29 19:17 Asia/Shanghai`
- **状态**：代码、188 项 JVM 单元测试、R8 + Baseline Profile 双原签名 APK 及授权 **Homatics Box R 4K Plus** 实机压测与截图验证完成；未提交 / 未推送 / 未打标签 / 未发通知。

---

## 一、本版核心变更

1. **视频详情页全面统一接入原生 `RecyclerView` + 隔离搜源进度重组（`CinemaDetail040.kt`）**
   - 详情页底部「关联与相似推荐」由旧 Compose `LazyVerticalGrid` 全面替换为全站统一的原生 `RecyclerView`（`NativePosterWall104`，5 列、列锁定、恒速滑屏、仅末行翻页 + 2 秒防闪烁提示）。
   - 将 `m.details.catalog` 搜源进度流独立拆至 `DetailSourcesSection104` 子组件，搜源 `1/30 → 30/30` 时不再触发整个详情页 Hero、剧集、演职人员与相关推荐全量重组。
   - `DetailArtwork040` 开启硬件位图直出 `allowHardware(true)` 与 `crossfade(false)`。
2. **原生海报墙与图片解码底层减负（`NativePosterGrid104.kt`、`PtvApplication.kt`）**
   - `PosterGridAdapter104` 将聚焦/点击/按键监听改为在 `onCreateViewHolder` 一次性挂载、缓存 `LocalDate.now()`、快速滚动期跳过 `artworkQueue` 后台任务投递，实现 `onBindViewHolder` 零额外对象分配。
   - `PtvApplication` 将 Coil 图像解码线程池限制为 `Dispatchers.IO.limitedParallelism(2)`，在 4 核 Cortex-A55 盒子上始终为 UI 线程与 RenderThread 预留 2 个 CPU 核心。
   - `NativePosterWall104` 外层容器新增 `.clipToBounds()`，彻底杜绝滚屏海报向上越界遮挡顶部栏。
3. **动画页交互收口（`AnimeSeason056.kt`）**
   - 删除顶部最右侧「刷新」按钮。
   - 在动画页海报墙按 **返回键** 时，焦点回到顶部当前选中分类 Tab 的同时，立即触发 `animeScrollTopToken++` 将整个海报墙同步滚回最顶部，完整露出上方一排分类按钮，零遮挡。

---

## 二、Homatics 实机实测帧率（坦诚数据说明）

* **是否已锁满 60 FPS（≤16.6ms）？**
  * **坦诚回答：在 Homatics 32 位 ARM Cortex-A55 盒子上尚未达到锁满 60 FPS。**
  * 实机 `gfxinfo` 实测：
    * **首页连按（20× 下 + 10× 上）**：CPU **P50 = `28 ms`（~36 FPS）**、P90 = `46 ms`（较 c11 `53 ms` 改善）、Missed Vsync 降至 **`4 / 220` 帧**；GPU **P50/P90/P95 = `11/15/16 ms`**（GPU 已达 60 FPS）。
    * **视频详情页连按（15× 下 + 6× 上，含顶部 Compose Hero/剧集/演员 + 底部原生相关推荐）**：CPU **P50 = `46 ms`（~22 FPS）**、GPU P50 = `23 ms`。
  * **原因说明**：Homatics 硬件为 32 位 ARM Cortex-A55 + Mali-G31 MP2；目前 `NativePosterWall104` 虽然是原生 `RecyclerView`，但外层仍嵌套在 Compose `AndroidView` 与顶部 `ComposeView` 头项（详情页还叠加全屏半透明背景图 + 渐变遮罩），在 32 位 A55 上要追平 Apple TV / Emby 满 60 FPS，唯一彻底路径是脱离 Compose 容器改用纯原生 Activity/Fragment + `RecyclerView`/`DpadRecyclerView` 并去掉详情页全屏背景叠加绘制。

---

## 三、需求与验收对照清单

- [x] **动画页返回同步回顶 + `.clipToBounds()` 不遮挡顶部栏 + 删除「刷新」**：Homatics 实机截图 `02-anime-scrolled-down.png`、`03-anime-back-scrolled-top.png` 确认通过。
- [x] **视频详情页统一迁入 `NativePosterWall104` + 隔离搜源进度重组**：Homatics 实机截图 `01-detail-native-related.png` 确认底部相关推荐已统一为原生 5 列海报墙 + 2 秒渐变加载提示。
- [x] **Coil 解码 2 线程限流 + `onBindViewHolder` 零分配**：首页 Missed Vsync 降至 `4/220` 帧，P90 降至 `46 ms`。
- [x] 188 项 JVM 全部通过；双原签名包已产出至 `artifacts/candidate-v1.0.4/`。
- [ ] **尚未达成**：Homatics 32-bit ARM 锁满 60 FPS（目前首页 ~36 FPS、详情页 ~22 FPS）；`v1.0.3` 应用内更新下载/校验失败定位修复；原生竖屏手机 App 与完整 PC 功能对等。

---

## 四、本地签名交付包（原 V2 证书）

| 文件 | 路径 | SHA-256 |
|---|---|---|
| 通用包 | `artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c12.apk` | `0af15557ea5eb81f1122da98bfd1ca42135daeeb02d6f770d4da6e70dac6135c` |
| ARM 专用包 | `artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c12-ARM.apk` | `0991693044ecc44c591182555c5909b7170a73f4a13b50005245d35c695cc2a1` |
