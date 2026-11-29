# Ptvbox `1.0.4` 正式版更新报告（`versionCode = 57`）

- **版本**：`1.0.4`（`versionCode = 57`，正式公开 Release，标签 `v1.0.4`）
- **发布时间**：`2026-11-29 19:23 Asia/Shanghai`
- **候选演进**：汇总 `1.0.4-c1` 至 `1.0.4-c12` 全部已验证功能与修复；`artifacts/candidate-v1.0.4/` 已按规范清理。

---

## 一、`1.0.4` 核心功能与优化汇总

1. **全站统一原生 `RecyclerView` 海报墙引擎（`NativePosterGrid104.kt`、`PtvApplication.kt`）**
   - 首页、视频详情页「关联与相似推荐」、动画页、演职人员/出品方作品页、搜索结果页与我的片库页全面统一接入原生 `RecyclerView` 海报墙（`NativePosterWall104`），启用 R8 优化 + Baseline Profile、`setHasFixedSize(true)`、RenderThread 行预取、Coil `allowHardware(true)` + 2 线程解码限流、零分配 `onBindViewHolder`、滚屏暂缓后台元数据回填、严格列锁定（`idx ± spanCount`）与恒速连按滑屏（`LinearInterpolator`）。
   - 全站统一「仅光标到达当前最后一行触发翻页」与「2 秒防闪烁霓虹渐变翻页提示（`StickyPagingBanner104`）」。
2. **首页与动画专属多维筛选（`HomeFilter104.kt`、`Network.kt`、`AnimeSeason056.kt`）**
   - 半屏紧凑扁平高速筛选弹窗：支持单选分类入口、4 行独立多选（年份/语言/国家地区/类型）、专业排序（综合热门/最新上映/高分优先/近期热播），英文年代（`2000's..1970's / <1970`）像素级齐平、严格逐行上下移动且自动落到最近已选项、「重置」清空选项且保持弹窗打开。
   - 动画页删除「搜索动画」替换为专属「动画筛选」（隐藏电影/剧集切换行），首屏 20 部极速直出 + 后台异步补中文名 + 磁盘缓存，按返回同步回顶不遮挡顶部栏并删除「刷新」按钮。
3. **详情页、选集与播放器体验升级（`CinemaDetail040.kt`、`SeasonEpisodes040.kt`、`EpisodeCard054.kt`、`EpisodeSchedule104.kt`、`PlaybackHud104.kt`）**
   - 「季与单集」默认折叠紧凑数字宫格+底部比例进度条，右侧新增「加载单集详情 / 折叠单集详情」开关（记忆上次状态，设置可配默认展开）。
   - 免 TMDB Key 多源未播集数检测（Bangumi + TVMaze + 站点最大可用集数），未播集数灰显可移焦不可起播并提示预计上映日期；播完或剩余 ≤15 秒自动标记已看；左下角自动续播卡片放大为深紫渐变半透明风格。
   - 详情页「相关版本」明确标注来源站点/目录，演职人员/出品方页修复进入无光标问题并统一 20 部瀑布流分页；搜源进度独立隔离组件防全页重组。
4. **全站焦点边界与逐级返回体系（`MainActivity.kt`、`TvScreens.kt`、`Settings040.kt`、`Interaction051.kt`）**
   - 左侧导航栏改为绘制层零重组平铺组件 + 260ms 静止防抖气泡并锁死底部「设置」不跳海报墙；顶部 `TMDB` 锁死右边界并严格逐行下移。
   - 全站统一逐级返回：右侧内容区按返回先回当前页上级菜单（动画/片库回当前顶部 Tab，设置回左侧当前设置项，其余回左侧导航栏当前项），再按返回回 HOME。
   - 设置页进入默认聚焦「手机扫码局域网」，左侧上下移动不误切右侧内容（按确认才切换）。
5. **独立 TVBox 多订阅管理、手机配置导出修复与启动更新提示（`TvBoxRepos104.kt`、`UserBackup.kt`、`ConfigPortal052.kt`、`AppUpdates040.kt`）**
   - 站点页仅在已导入 TVBox 源后显示「TVBOX 源」按钮，支持多仓勾选、相对路径解析、独立快照与命名空间隔离。
   - 补全手机端配置项与 TVBox 快照导入/导出热刷新；新增启动延迟检查 GitHub 新版本弹窗（支持前往更新/取消/不再提示该版本）。

---

## 二、测试、审计与实机验收证据

- **JVM 单元测试**：`188 / 188` 全通过。
- **包签名与安全审计（`apksigner` + `scripts/Audit-Apk.py`）**：
  - 双包均为 `versionName = 1.0.4`、`versionCode = 57`，原 V2 证书 SHA-256 `33d71fe4cf85185651c1e254a2e62000cd7b348d5e50a45ff1b8dfa6656e1208`，`noDebugOrPrivateMaterial = true`，`assetsMatchSource = true`。
- **物理设备实机证据（授权 Homatics Box R 4K Plus，`Android 14 / 32-bit ARM`）**：
  - 首页连按 P50 `28 ms`（~36 FPS，较 `c8` `85 ms` 提速 3×）、P90 `46 ms`、Missed Vsync `4/220` 帧、GPU P50/P90 `11/15 ms`；筛选高速连按 P50 `34 ms` / GPU `8 ms`；视频详情页 P50 `46 ms`（~22 FPS）。实机截图确认筛选对齐/重置、演员页初始焦点、未播集数提示、左侧栏底边锁死、TMDB 边界、动画返回回顶与设置两级返回全部通过。
- **未完成 / 已知边界**：Homatics 32-bit A55 尚未锁满 60 FPS；`v1.0.3` 应用内更新下载/校验失败、原生竖屏手机 App 与完整 PC 功能对等留待后续版本。

---

## 三、本地正式签名包 SHA-256

| 文件 | 路径 | SHA-256 |
|---|---|---|
| 通用包 | `artifacts/release-v1.0.4/Ptvbox-1.0.4.apk` | `44619fc077c1e0af29590ca79f947e310ba27cf7e3f525ae363e7dedff35e77d` |
| ARM 专用包 | `artifacts/release-v1.0.4/Ptvbox-1.0.4-ARM.apk` | `395dc630a0212c983fac91a22551a8b3917ab3c2888203d4416e69479c4bf279` |
