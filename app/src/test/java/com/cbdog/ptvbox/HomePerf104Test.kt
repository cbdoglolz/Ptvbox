package com.cbdog.ptvbox

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HomePerf104Test {
    private fun source(path: String): String {
        val candidates = listOf(File(path), File("app/$path"), File("../$path"))
        return candidates.first { it.isFile }.readText()
    }

    @Test
    fun presentationStoreIsolatesKeysAndMergesRatings() {
        val store = PresentationStore104()
        val sA = store.presentationState("douban:tv:1|season:1")
        val sB = store.presentationState("douban:tv:2|season:1")
        val rA = store.ratingsState("douban:tv:1|season:1")
        val rB = store.ratingsState("douban:tv:2|season:1")

        assertNull(sA.value)
        assertNull(sB.value)

        val pA = Presentation050(poster = "https://img.test/a.jpg", ratings = mapOf("douban" to Work("1", "A", "tv", rating = "8.5")))
        store.updatePresentation("douban:tv:1|season:1", pA)
        assertEquals(pA, sA.value)
        assertNull(sB.value)
        assertEquals("8.5", rA.value?.get("douban")?.rating)
        assertNull(rB.value)

        store.mergeRatings("douban:tv:1|season:1", mapOf("tmdb" to Work("99", "A", "tv", provider = "tmdb", rating = "8.1")))
        assertEquals("8.5", rA.value?.get("douban")?.rating)
        assertEquals("8.1", rA.value?.get("tmdb")?.rating)
        assertNull(rB.value)

        store.removePresentation("douban:tv:1|season:1")
        assertNull(sA.value)
    }

    @Test
    fun startupHomeAndCursorHotPathsRemainOptimized() {
        val model = source("src/main/java/com/cbdog/ptvbox/PtvModel.kt")
        val lib = source("src/main/java/com/cbdog/ptvbox/Library.kt")
        val screens = source("src/main/java/com/cbdog/ptvbox/TvScreens.kt")
        val button = source("src/main/java/com/cbdog/ptvbox/InputButton.kt")
        val presentation = source("src/main/java/com/cbdog/ptvbox/Presentation050.kt")

        assertFalse("Unused loadDashboard must stay removed", model.contains("loadDashboard"))
        assertTrue("ExoPlayer must stay lazy", model.contains("private var playerInstance:ExoPlayer?=null"))
        assertTrue("SQLite WAL must stay enabled", lib.contains("enableWriteAheadLogging()"))
        assertTrue("Batch cacheAll must stay present", lib.contains("fun cacheAll("))
        assertTrue("Home must use unified native RecyclerView poster wall", screens.contains("NativePosterWall104("))
        assertTrue("Rail return must keep Now Playing and Home visible", screens.contains("railState104.scrollToItem(0)"))
        assertTrue("InputButton must avoid offscreen blur Glow", button.contains("Glow.None"))
        assertEquals(1, Regex("/images\"").findAll(presentation).count())
        assertTrue("NavigationRail should block downward focus entry", screens.contains("onEnter={if(requestedFocusDirection==FocusDirection.Down)cancelFocusChange()}"))
    }

    @Test
    fun detailEpisodesSettingsAndStartupUpdateContractsHold() {
        val detail = source("src/main/java/com/cbdog/ptvbox/CinemaDetail040.kt")
        val episodes = source("src/main/java/com/cbdog/ptvbox/SeasonEpisodes040.kt")
        val epCard = source("src/main/java/com/cbdog/ptvbox/EpisodeCard054.kt")
        val settings = source("src/main/java/com/cbdog/ptvbox/Settings040.kt")
        val updates = source("src/main/java/com/cbdog/ptvbox/AppUpdates040.kt")
        val hud = source("src/main/java/com/cbdog/ptvbox/PlaybackHud104.kt")
        val sites = source("src/main/java/com/cbdog/ptvbox/Sites040.kt")
        val model = source("src/main/java/com/cbdog/ptvbox/PtvModel.kt")

        assertFalse("Detail backdrop must not run full-screen GPU blur", detail.contains(".blur("))
        assertTrue("Detail must lock downward and rightward focus exit", detail.contains("trapFocusEdges104(down=true,right=true)"))
        assertTrue("Sites TVBOX button must only show after importing a TVBox source",
            sites.contains("if(m.tvBoxRepos104.isNotEmpty())SiteHeaderAction103(\"TVBOX 源\")"))
        assertTrue("SeasonEpisodes should expose toggle button and lag hint",
            episodes.contains("加载单集详情") && episodes.contains("折叠单集详情") && episodes.contains("部分设备展开后可能卡顿，可随时折叠"))
        assertTrue("Episode cards should render progress bar without duplicate 继续播放 overlay",
            epCard.contains("EpisodeCompactTile104") && epCard.contains("PcProgress(") && !epCard.contains("▶ 继续播放") && !epCard.contains("继续播放 · "))
        assertTrue("Settings entry should focus remote nav item, not scan button",
            settings.contains("remoteNavFocus104.requestFocus()"))
        assertFalse("Settings left focus must not auto-switch section on focus",
            settings.contains("if(it.isFocused)selectSection(item.id)"))
        assertTrue("Settings should lock downward focus exit with focusGroup",
            settings.contains("requestedFocusDirection==FocusDirection.Down)cancelFocusChange()"))
        assertTrue("Settings should include default episode details toggle",
            settings.contains("单集详情默认展开"))
        assertTrue("Startup update check and dialog should exist",
            model.contains("startupUpdatePrompt104") && updates.contains("StartupUpdateDialog104") && updates.contains("不再提示该版本"))
        assertTrue("Auto-watched at <=15s remaining should exist in saveProgress",
            model.contains("p.currentPosition>=dur-15_000L") && model.contains("markEpisode(work,epNum,state=WatchState.COMPLETED)"))
        assertTrue("UpNextCard should be enlarged with deep purple gradient",
            hud.contains("width(384.dp)") && hud.contains("0xDE3B1870"))

        val today = java.time.LocalDate.of(2026, 11, 29)
        assertEquals(EpisodeReleaseState104.UNRELEASED, EpisodeAvailability104.state("2026-12-01", "", today, java.time.LocalTime.of(16, 0)).first)
        assertEquals(EpisodeReleaseState104.AIRING_TODAY, EpisodeAvailability104.state("2026-11-29", "", today, java.time.LocalTime.of(16, 0)).first)
        assertEquals(EpisodeReleaseState104.RELEASED, EpisodeAvailability104.state("2026-11-29", "", today, java.time.LocalTime.of(22, 0)).first)
        assertEquals(EpisodeReleaseState104.RELEASED, EpisodeAvailability104.state("2026-11-20", "", today, java.time.LocalTime.of(16, 0)).first)
        assertEquals(EpisodeReleaseState104.UNRELEASED, EpisodeAvailability104.state("", "2026-12-10", today, java.time.LocalTime.of(16, 0)).first)
        assertEquals(EpisodeReleaseState104.UNRELEASED, EpisodeAvailability104.state("", "", today, java.time.LocalTime.of(16, 0), epNumber = 15, siteMaxEp = 12).first)
        assertEquals(EpisodeReleaseState104.RELEASED, EpisodeAvailability104.state("", "", today, java.time.LocalTime.of(16, 0), epNumber = 12, siteMaxEp = 12).first)

        // Filter V3 options, compact years, sort & flat fast UI
        assertEquals(listOf("剧集", "电影", "动画", "综艺", "纪录片", "儿童"), HomeFilterOptions104.entries)
        assertEquals(listOf("popular", "latest", "rating", "hot"), HomeFilterOptions104.sorts.map { it.first })
        assertEquals("2024-01-01" to "2024-12-31", HomeFilterOptions104.yearRange("2024"))
        assertEquals("2000-01-01" to "2009-12-31", HomeFilterOptions104.yearRange("2000's"))
        assertEquals("1970-01-01" to "1979-12-31", HomeFilterOptions104.yearRange("1970's"))
        assertEquals("1880-01-01" to "1969-12-31", HomeFilterOptions104.yearRange("<1970"))
        assertEquals("2000-01-01" to "2009-12-31", HomeFilterOptions104.yearRange("2000年代"))
        assertEquals("2000年代", HomeFilterOptions104.doubanDecadeTag("2000's"))
        assertEquals("更早", HomeFilterOptions104.doubanDecadeTag("<1970"))
        assertTrue(HomeFilterOptions104.years(2026).endsWithList(listOf("2000's", "1990's", "1980's", "1970's", "<1970")))
        assertEquals("S", HomeFilterOptions104.doubanSortCode("rating"))
        assertEquals("vote_average.desc", HomeFilterOptions104.tmdbSortBy("rating", true))
        assertEquals("ja", HomeFilterOptions104.tmdbLangCode("日语"))
        assertEquals("JP", HomeFilterOptions104.tmdbRegionCode("日本"))
        assertEquals("35", HomeFilterOptions104.tmdbGenreId("喜剧", isMovie = true))

        val filterSrc = source("src/main/java/com/cbdog/ptvbox/HomeFilter104.kt")
        assertFalse("Filter dialog must use flat chips, not heavy InputButton", filterSrc.contains("InputButton("))
        assertTrue("Filter dialog must support top and bottom Apply", filterSrc.contains("topApplyFocus") && filterSrc.contains("bottomApplyFocus"))
        assertTrue("Filter chips must use fixed 30.dp height and draw-phase focus", filterSrc.contains(".height(30.dp)") && filterSrc.contains("drawWithContent"))
        assertTrue("Filter reset must clear draft without closing dialog", filterSrc.contains("fun resetDraft()") && filterSrc.contains("entry = lockedEntry ?: \"\""))
        assertEquals(2, HomeFilterOptions104.nearestSelectedIndex(listOf(2, 7), 3, 10))
        assertEquals(7, HomeFilterOptions104.nearestSelectedIndex(listOf(2, 7), 6, 10))
        assertEquals(4, HomeFilterOptions104.nearestSelectedIndex(emptyList(), 4, 10))

        val tvScreens = source("src/main/java/com/cbdog/ptvbox/TvScreens.kt")
        val animeSrc = source("src/main/java/com/cbdog/ptvbox/AnimeSeason056.kt")
        val creditSrc = source("src/main/java/com/cbdog/ptvbox/CreditPage055.kt")
        val searchSrc = source("src/main/java/com/cbdog/ptvbox/SearchResults040.kt")
        val collectionSrc = source("src/main/java/com/cbdog/ptvbox/Collection050.kt")
        assertFalse("Home filter button must not have leading downward arrow", tvScreens.contains("▽ 筛选"))
        assertFalse("Home filter reset must NOT close filter dialog", tvScreens.contains("onReset={m.showFilterDialog104=false"))
        assertTrue("Unified NativePosterWall104 must power Home, Anime, Credit, Search, and Collection",
            tvScreens.contains("NativePosterWall104(") &&
                animeSrc.contains("NativePosterWall104(") &&
                creditSrc.contains("NativePosterWall104(") &&
                creditSrc.contains("requestInitialFocus=true") &&
                searchSrc.contains("NativePosterWall104(") &&
                collectionSrc.contains("NativePosterWall104("))
        assertTrue("Detail related recommendations must use unified NativePosterWall104 and isolated catalog section",
            detail.contains("NativePosterWall104(") && detail.contains("DetailSourcesSection104("))
        assertTrue("Anime page must remove 刷新 chip and scroll wall to top on Back",
            animeSrc.contains("animeScrollTopToken++") && !animeSrc.contains("PcChip(\"刷新\""))
        assertTrue("PtvApplication must cap Coil decode parallelism to keep UI cores free",
            source("src/main/java/com/cbdog/ptvbox/PtvApplication.kt").contains("limitedParallelism(2)"))
        assertEquals(2000L, PagingBannerPolicy104.MIN_VISIBLE_MS)
        assertEquals(1000L, PagingBannerPolicy104.remainingVisibleMs(10_000L, 11_000L))
        assertEquals(0L, PagingBannerPolicy104.remainingVisibleMs(10_000L, 12_500L))

        // c10/c11: Column-locked poster scroll, last-row-only paging, Rail bottom trap, Back hierarchy, Anime filter & fast hot feed
        assertEquals(7, PosterScrollPolicy104.nextDownIndex(2, 5, 20))
        assertEquals(12, PosterScrollPolicy104.nextDownIndex(7, 5, 20))
        assertEquals(11, PosterScrollPolicy104.nextDownIndex(8, 5, 12))
        assertEquals(-1, PosterScrollPolicy104.nextDownIndex(10, 5, 12))
        assertEquals(2, PosterScrollPolicy104.nextUpIndex(7, 5))
        assertEquals(-1, PosterScrollPolicy104.nextUpIndex(2, 5))
        assertFalse(PosterScrollPolicy104.isOnLastRow(5, 5, 20))
        assertFalse(PosterScrollPolicy104.isOnLastRow(14, 5, 20))
        assertTrue(PosterScrollPolicy104.isOnLastRow(15, 5, 20))
        assertTrue(PosterScrollPolicy104.isOnLastRow(19, 5, 20))
        assertTrue("RailTile must debounce Popup and lock bottom Settings tile",
            tvScreens.contains("delay(260L)") && tvScreens.contains("down=FocusRequester.Cancel"))
        assertTrue("DiscoveryTabs must trap right edge on TMDB and map strict down targets",
            tvScreens.contains("if(idx==tabs.lastIndex)right=FocusRequester.Cancel") && tvScreens.contains("downTargets104"))
        assertTrue("Settings must return Back/Left from right panel to active left section",
            settings.contains("BackHandler(enabled=rightPanelFocused104)") && settings.contains("navFocusMap104[section]?.requestFocus()"))
        assertTrue("Anime Hot tab must fetch 20 items per page, replace 搜索动画 with 筛选 (lockedEntry=动画), and handle Back to tab",
            animeSrc.contains("fun loadHotPage(") && animeSrc.contains("perPage:20") &&
                !animeSrc.contains("搜索动画") && animeSrc.contains("lockedEntry=\"动画\"") &&
                animeSrc.contains("BackHandler(enabled=animeContentFocused)"))
        assertTrue("MainActivity must return Back from right area to active left rail item first",
            source("src/main/java/com/cbdog/ptvbox/MainActivity.kt").contains("railItemReqs[railKey]?.requestFocus()"))
        assertTrue("Detail related versions must display source catalog label",
            detail.contains("来源：\$srcName"))

        val backupSrc = source("src/main/java/com/cbdog/ptvbox/UserBackup.kt")
        val portalSrc = source("src/main/java/com/cbdog/ptvbox/ConfigPortal052.kt")
        assertTrue("UserBackup must export and restore TVBox snapshots", backupSrc.contains("tvBoxSnapshots") && backupSrc.contains("包含凭据与源"))
        assertTrue("ConfigPortal052 must expose source_stop_count and audio/subtitle lang",
            portalSrc.contains("source_stop_count") && portalSrc.contains("audio_lang_primary") && portalSrc.contains("subtitle_lang_primary") && portalSrc.contains("episode_details_default_expanded"))

        // TVBox relative URL & multi-repo parser
        assertEquals("https://example.com/box/spider.jar;md5;abc",
            TvBoxRepoStore104.resolveRelativeUrl("https://example.com/box/config.json", "./spider.jar;md5;abc"))
        val multi = TvBoxRepoStore104.parseMultiRepoUrls("""{"urls":[{"name":"主仓","url":"./main.json"},{"name":"备用","url":"https://b.test/2.json"}]}""", "https://a.test/dir/index.json")
        assertEquals(2, multi.size)
        assertEquals("https://a.test/dir/main.json", multi[0].url)

        assertTrue(isNewerRelease104("v1.0.4", "1.0.3"))
        assertTrue(isNewerRelease104("v1.0.4", "1.0.4-c7"))
        assertFalse(isNewerRelease104("v1.0.3", "1.0.4-c7"))
        assertFalse(isNewerRelease104("v1.0.4", "1.0.4"))
        assertTrue(formatUpdateTime104("2026-11-29T05:00:00Z").matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")))
    }

    private fun <T> List<T>.endsWithList(suffix: List<T>): Boolean =
        size >= suffix.size && subList(size - suffix.size, size) == suffix
}
