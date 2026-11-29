# Ptvbox

Private Android TV client workspace for the PCBOX feature set.

Local candidate: **1.0.4-c2 / 46**, retaining c1 continuation/global danmaku/navigation and adding a menu-only 24h player clock, one-second menu time, actual buffered range and media transfer rate, last-episode return/focus, live match refresh/focus and 15-second same-match route fallback, plus disclaimer/Toast hook repair. See the [candidate report and public subscription analysis](docs/reports/Ptvbox-v1.0.4-c2-Update-Report.md). Public release remains 1.0.3; signed candidates stay local and physical-device acceptance is pending.

Status: public signed ATV release **1.0.3** / versionCode 44, consolidating c1–c3 international sources, anime mapping, movie danmaku, download actions, compact search/focus improvements and movie/TV franchise recommendations. See the [release report](docs/reports/Ptvbox-v1.0.3-Release-Report.md), [GitHub Release](https://github.com/cbdoglolz/Ptvbox/releases/tag/v1.0.3) and [checklist](PROGRESS-CHECKLIST.md). Both public APKs and emulator manual upgrade passed validation. In-app checking detects 1.0.3, but downloading/validation failed twice on the c3 emulator; this remains an open issue. Physical-device voice/QR/PiP, live TMDB with valid credentials, full source coverage and PC parity remain unverified.

Start any handoff or development session from [PROJECT-CONTINUITY.md](PROJECT-CONTINUITY.md). It records the current architecture, version, tools, release state, verified/unverified work, risks and the exact next resume point. Cross-project procedures are defined in `C:\Users\cbdog\.codex\PROJECT-CONTINUITY.md`.

Version names use decimal places with one digit per component: after `0.9.9` comes `1.0.0`; two-digit components such as `0.10.0` are rejected. Tagged releases are built by GitHub Actions and attached to a public GitHub Release containing only the signed universal and ARM APKs.

For ARM-only user Jar modules in BlueStacks, use `scripts/Build.ps1 -ArmHost` and the ARM APK; the normal build retains x86 support. Both variants share the same signing identity and data. Modules, personal configuration and credentials are never packaged. QR configuration requires a direct LAN path; emulator NAT needs an explicit PC port forward.

Stack: Kotlin, Compose for TV, Media3, local SQLite, Android Keystore, D-pad navigation, system voice input with keyboard fallback, and cached-catalog pinyin-initial search.

Shared with PCBOX: station identities and schemas, metadata/season/episode matching contracts, signed component update manifest, and regression fixtures. Windows binaries, WinUI, Windows HDR calls, DPAPI credentials and Node.exe are not Android binaries.

Build with JDK 21 and the Android SDK using `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Windows local signed delivery uses `scripts/Build.ps1`; its stable signing key and DPAPI password stay under ignored `.tools`. Tagged `vX.Y.Z` releases run `scripts/Build-GitHub.sh`, attach only the two signed APKs to a public GitHub Release, and do not upload logs or test evidence. Candidate builds remain local until the owner approves the formal version.

ATV home integration provides Watch Next and optional recommendation channels: Douban series/movies, Netflix-tagged series/movies, TMDB series/movies when configured, and recent/popular animation. The TV launcher controls channel visibility; use the system authorization buttons in Settings or the launcher's Customize Home Screen. Channel refresh retains last-good data on failures.

Do not commit personal subscriptions, API keys, login sessions, keystores or viewing history.

Approved staged design: [PCBOX 1.1.4 visual and behavior baseline with TV controls](docs/plans/PCBOX-1.1.4-ATV-Redesign-Plan.md). 0.5.0 resource-stage progress remains subject to owner review; later resource and advanced playback stages require separate acceptance.

Danmaku integration: [弹弹play开放弹幕网络](https://www.dandanplay.com/), owner-provided credentials/custom compatible services, public relay and Bilibili fallback. No borrowed developer credentials are included.
