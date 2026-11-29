# Ptvbox `1.0.4-c7`（`versionCode = 51`）候选更新报告

- **版本**：`1.0.4-c7`（`versionCode = 51`，本地候选版，未提交/未推送/未发布；正式公开版仍为 `v1.0.3` / `44`）
- **日期**：`2026-11-29 15:54 Asia/Shanghai`
- **交付产物**（已自动覆盖旧 `c6` 候选双包）：
  - 通用原签名 APK：[Ptvbox-1.0.4-c7.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c7.apk) — SHA-256: `73d5874ec3c779a2c9c92f9dd7a3a4a482835051d2256190e6a423361cc4ab8c`
  - ARM 原签名 APK（已安装并实测于所有者 Homatics Box R 4K Plus）：[Ptvbox-1.0.4-c7-ARM.apk](file:///D:/Ptvbox/artifacts/candidate-v1.0.4/Ptvbox-1.0.4-c7-ARM.apk) — SHA-256: `893437635c031a7477995da9883523ba76e4065e54de892598fab9bd736c5d0e`

---

## 1. 本次变更内容

### A. 筛选页全面重构：半屏紧凑 + 专业排序 + 极简年份 + 上下双端筛选 + 极速不卡顿
- [HomeFilter104.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/HomeFilter104.kt)、[Network.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Network.kt)：
  1. **专业排序行（底部新增第 6 行 `排序`，单选）**：
     - **`综合热门`**（默认最优：兼顾热度、受众与口碑，对应豆瓣 `U` / TMDB `popularity.desc`）
     - **`最新上映`**（对应豆瓣 `R` / TMDB `primary_release_date.desc` 或 `first_air_date.desc`）
     - **`高分优先`**（对应豆瓣 `S` / TMDB `vote_average.desc` 且自动附带 `vote_count.gte=100` 过滤极少票数冷门片）
     - **`近期热播`**（对应豆瓣 `T` / TMDB `vote_count.desc`）
  2. **年份精简**：`2026`–`2010` 逐年，随后改为 **`2000年代`、`1990年代`、`1980年代`、`1970年代`、`1970年前`**（不再细分 1970 年以前年代）。
  3. **右上角 `✕` 替换为 `[重置]` + `[应用筛选]`，上下双端都能直接筛选**：
     - 在第 1 行（`分类`）按上键（`DPAD_UP`）直接落到右上角 **`应用筛选`**；
     - 在最底行（`排序`）按下键（`DPAD_DOWN`）直接落到右下角 **`应用筛选`**；按遥控器返回键随时关闭弹窗。
  4. **不超过半屏高度**：顶部停靠（`Alignment.TopCenter`），收紧行间距与内边距，整块筛选面板高度控制在屏幕上半部（< 50% 屏高），下方首页继续观看/焦点海报保持露出。
  5. **彻底消除筛选页卡顿**：
     - 查明根因：旧版 65 个筛选项全部套用重型 `InputButton`（`TvMaterial3.Button`），且共用顶层单个 `draft` 状态，点一下或多选切换会触发整页 ~520 个 Material3 节点集体全量重组，叠加半透明面板大面积 Alpha 混合导致 Mali-G31 严重掉帧；
     - 修复：全部改写为无边框极简扁平 `FastFilterChip104` / `FastFilterSwitch104` / `FastFilterAction104`（移除所有无用国别/项边框，仅焦点项描边），并将状态拆分为**按行独立状态与独立 Composable**（切换某行多选或选项仅重组该单行），面板底色改为实色消除全屏背景 Alpha 叠绘。

### B. 手机端配置与导入导出遗漏全面修复
- [Library.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Library.kt)、[UserBackup.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/UserBackup.kt)、[PtvModel.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/PtvModel.kt)、[Settings040.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/Settings040.kt)、[ConfigPortal052.kt](file:///D:/Ptvbox/app/src/main/java/com/cbdog/ptvbox/ConfigPortal052.kt)、[config-portal.html](file:///D:/Ptvbox/app/src/main/assets/config-portal.html)：
  1. **补齐 TVBox 多订阅快照导出/还原**：`UserBackup` 新增 `tvBoxSnapshots` 字段，完整导出并还原 `filesDir/tvbox_repos/*.json`（不再丢失多仓站点快照）。
  2. **备份预览明示全部凭据与源**：`UserBackup.summary` 明确列出备份内包含的 `TMDB Key / 私人点播订阅 / 直播订阅 / SubDL / ASSRT / OpenSubtitles / 弹幕服务 / 网络代理 / GitHub Token / TVBox多订阅(N个)`。
  3. **导入后立即热生效**：新增 `PtvModel.afterBackupRestore104()`，手机端或电视端导入完成后立刻失效 `Sites` 内存缓存、重新应用 `NetworkPolicy`（代理/UA/DoH）、同步主题/缩放/选源偏好并刷新全部站点与状态；导入复选框默认勾选「以备份覆盖现有设置与全部 Key/订阅」。
  4. **手机配置页补全 7 项近期遗漏配置 + 修复下拉菜单重复 bug**：新增 `source_stop_count`（自动停扫条数）、`audio_lang_primary/secondary`（音轨首选/次选）、`subtitle_lang_primary/secondary`（字幕首选/次选）、`seek_step_seconds`（快进/快退步长）、`episode_details_default_expanded`（单集详情默认展开）；修复手机端每次保存/导入后 `<select id="page">` 追加重复分组项的 bug。

---

## 2. 验证证据

- **JVM 单元测试**：**188 / 188 全部通过**（含排序映射、年份精简、`HomeFilter104` 零 `InputButton` 扁平契约、`UserBackup` 快照与 `ConfigPortal052` 全字段单测）。
- **Homatics Box R 4K Plus 实机实测通过（`192.168.2.114:5555`，Android 14，`1920×1080`）**：
  - 实机截图确认：筛选面板稳居屏幕上半部（< 50% 屏高）、无逐项边框极简清爽；在 `分类` 行按上键直达右上角 **`应用筛选`**；开启 `年份 多选` 勾选 `✓ 2019`、选中 `近期热播` 后按下键直达右下角 **`应用筛选`**；
  - 筛选页高速连按方向键 + 切换多选实机 `gfxinfo`：**GPU P50 仅 `6 ms`**，P50 `38 ms`；
  - 测毕已 `am force-stop com.cbdog.ptvbox`，盒子上保留已编译 `speed-profile` 的 `Ptvbox-1.0.4-c7-ARM.apk`。

---

## 3. 需求对照与下一步

- [x] 筛选页专业排序（`综合热门` 默认 / `最新上映` / `高分优先` / `近期热播`）+ 精简年份（`2000年代`–`1970年代` + `1970年前`）
- [x] 筛选页右上角改为 `[重置]` + `[应用筛选]`，上下双端方向键直达筛选，整页不超过半屏高度
- [x] 筛选页极速扁平重构（零 `InputButton` + 按行独立状态 + 实色面板），Homatics 实机验证 GPU P50 `6 ms`
- [x] 手机端配置与导入导出全面修复（补齐 TVBox 快照与 7 项设置、预览明示 Key、导入热生效、修复下拉框重复项）
- [ ] **物理设备验收**：待所有者在 Homatics 实机体验筛选页手感与手机端导出/导入全流程
- [ ] **正式版 `v1.0.4` 前**：排查修复 `v1.0.3` 应用内更新下载/校验失败，经所有者拍板后发布正式版 `v1.0.4`；原生手机与完整 PC 对等属长期规划
