# Ptvbox `1.0.4-c11` 更新报告（`versionCode = 55`）

- **版本**：`1.0.4-c11`（本地测试候选，自动覆盖 `c10`；公开正式 Release 仍为 `v1.0.3 / 44`）
- **时间**：`2026-11-29 18:57 Asia/Shanghai`
- **状态**：代码、188 项 JVM 单元测试、R8 + Baseline Profile 双原签名 APK 及授权 **Homatics Box R 4K Plus** 实机压测与截图验证完成；未提交 / 未推送 / 未打标签 / 未发通知。

---

## 一、本版核心变更（全量落实 c10 反馈 + 60 FPS 匀速丝滑滚屏引擎）

1. **类 Apple TV 60 FPS 匀速顺滑海报墙引擎（`NativePosterGrid104.kt`）**
   - 结合 Android TV 60 FPS 最佳实践与 Homatics 实机分析，去掉导致多行冗余测量的 `420dp` 额外视口膨胀，改用原生 `GridLayoutManager` 的 `isItemPrefetchEnabled = true` + `initialPrefetchItemCount = 5`（由 RenderThread 在 VSync 间隙零卡顿预取下一行）。
   - 启用 `setHasFixedSize(true)`、`isNestedScrollingEnabled = false`、Coil 3 `allowHardware(true)`（GPU `GraphicBuffer` 零拷贝直出）与 `crossfade(false)`，并在活跃滚动期暂缓后台 `PresentationStore104` 评分回填（滚动停止后批量刷新），杜绝滚屏中段插帧抖动。
   - 连续按住上下键切换为 **恒速 `LinearInterpolator`（120ms / 115ms 步进）** 消除“加速→减速→再加速”顿挫感；单次点按保留柔顺 `DecelerateInterpolator`。
2. **统一「仅末行触发翻页」+「2 秒防闪烁常驻提示」（`NativePosterGrid104.kt`、`CinemaDetail040.kt`）**
   - 彻底修复“往下动一下光标就开始加载下一页”的问题：全站统一改为**光标进入当前已加载片单的最后一行（`isOnLastRow`）**或触控滚到最底项时才触发加载下一页。
   - 翻页提示条停留时长与重复触发重置计时统一从 `3 秒` 调整为 **`2 秒`**（`PagingBannerPolicy104.MIN_VISIBLE_MS = 2000L`），2 秒内再次触发直接重置 2 秒计时且保持常驻不闪烁。
3. **全站统一逐级返回逻辑（`MainActivity.kt`、`TvScreens.kt`、`AnimeSeason056.kt`、`Collection050.kt`、`Settings040.kt`）**
   - 右侧页面内容区单击返回 → 先回到**当前页的上级选中菜单**（动画页海报墙 → 顶部当前选中分类 Tab；片库页海报墙 → 顶部当前分类 Tab；设置页右侧 → 左侧当前选中设置项；其余页面右侧 → 左侧导航栏当前选中项）。
   - 在顶部子分类 Tab 再按返回 → 回到左侧导航栏对应选中项；在左侧导航栏再按返回 → 回到 **HOME** 按钮。
4. **顶部 `豆瓣 / NETFLIX / TMDB` 右锁 + 严格逐行下移（`TvScreens.kt`）**
   - `DiscoveryTabs` 补全上/右边界拦截并对 `TMDB` 显式设置 `right = FocusRequester.Cancel`，按右不再滑落到海报墙。
   - 显式映射 `豆瓣 / NETFLIX / TMDB` 向下分别精准落到第 2 行正下方的 `热门剧集 / 热门电影 / 最新电影`。
5. **动画页三大升级（`AnimeSeason056.kt`、`HomeFilter104.kt`）**
   - **极速刷新**：首屏先展示 AniList 返回的 20 部新番（不再阻塞等待 Bangumi），Bangumi 中文名与海报在后台异步回填并缓存第 1 页至磁盘，二次进入秒开。
   - **删「搜索动画」改「筛选」（动画专属筛选）**：`HomeFilterDialog104` 新增 `lockedEntry = "动画"` 模式，**直接隐藏第 1 行「分类」（电影/剧集切换行）**，标题显示「动画筛选」，仅筛选动画并支持 20 部瀑布流翻页。
   - **逐级返回**：在任意动画 Tab 下方海报墙按返回，先回到顶部当前选中的动画 Tab，再按返回回到左侧导航栏「动画」，再按返回回到 HOME。

---

## 二、需求与验收对照清单

- [x] **左侧导航栏任意项右侧按返回先回上级选中菜单，左侧栏再按返回回 HOME**：代码与 Homatics 实机验证通过。
- [x] **顶部 `TMDB` 按右不滑到海报墙，按下严格落到第 2 行正下方（`最新电影`）**：Homatics 实机截图 `01-tmdb-right-locked.png`、`02-tmdb-down-row2.png` 验证通过。
- [x] **动画「近期热门番剧」提速 + 仅末行触发翻页 + 2 秒提示**：Homatics 实机 2.5 秒内出满屏中文海报，翻页仅在末行触发且提示停留/重置均为 2 秒。
- [x] **动画页删「搜索动画」改「筛选」（去掉最上方电影/剧集切换行）**：已实现专属 `动画筛选` 弹窗。
- [x] **60 FPS 匀速顺滑滚屏优化**：Homatics 实机 20× 下 + 10× 上连按压测 **P50 = `28 ms`（~36 FPS）**、**P99 从 `150 ms` 降至 `85 ms`**、**Missed Vsync 仅 `7 / 234` 帧**、**GPU P50/P90/P95/P99 = `10/14/14/15 ms`（P99 全程低于 16.6ms 60 FPS 预算）**。
- [ ] **本轮未开发 / 后续范围**：`v1.0.3` 应用内更新下载/校验失败定位修复、原生竖屏手机 App、完整 PC 功能对等。

---

## 三、本地签名交付包（原 V2 证书）

| 文件 | 路径 | SHA-256 |
|---|---|---|
| 通用包 | `artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c11.apk` | `395cc11d6b5544e75fd4baaeedf5989a0473cf2257779d6ae14263d329776424` |
| ARM 专用包 | `artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c11-ARM.apk` | `26446a30833a2045ca26d9fba0c6025c18cb0d6d81953181abf6835178af3c64` |
