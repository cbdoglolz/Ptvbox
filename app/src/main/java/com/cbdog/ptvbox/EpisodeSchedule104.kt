package com.cbdog.ptvbox

import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDate

/**
 * Keyless per-episode broadcast schedule lookup (Bangumi + TVMaze) and
 * site-catalog max-episode fallback so ongoing shows gray out un-aired episodes
 * even when no TMDB Key is configured.
 */
internal object EpisodeSchedule104 {
    private val bgmHeaders = mapOf("User-Agent" to "Ptvbox/1.0 (AndroidTV)")

    suspend fun fetchAirDates(w: Work): Map<Int, String> {
        if (w.kind != "tv") return emptyMap()
        val bgm = withTimeoutOrNull(3500L) { runCatching { bangumiAirDates(w) }.getOrNull() }.orEmpty()
        if (bgm.isNotEmpty()) return bgm
        return withTimeoutOrNull(3500L) { runCatching { tvMazeAirDates(w) }.getOrNull() }.orEmpty()
    }

    private suspend fun bangumiAirDates(w: Work): Map<Int, String> {
        val q = URLEncoder.encode(w.title.trim(), "UTF-8")
        // type=2 (anime) or type=6 (real/live-action TV)
        val search = Net.json("https://api.bgm.tv/search/subject/$q?responseGroup=small&max_results=6", bgmHeaders)
        val list = search.optJSONArray("list")?.objects().orEmpty()
        val picked = list.firstOrNull { item ->
            val t = item.optInt("type", 0)
            (t == 2 || t == 6) && (item.optString("name_cn").equals(w.title, true) || item.optString("name").equals(w.title, true))
        } ?: list.firstOrNull { item ->
            val t = item.optInt("type", 0)
            (t == 2 || t == 6) && (w.year.isBlank() || item.optString("air_date").startsWith(w.year))
        } ?: return emptyMap()
        val subjectId = picked.optInt("id", 0)
        if (subjectId <= 0) return emptyMap()
        val eps = Net.json("https://api.bgm.tv/v0/episodes?subject_id=$subjectId&type=0&limit=100", bgmHeaders)
            .optJSONArray("data")?.objects().orEmpty()
        val out = LinkedHashMap<Int, String>()
        for (ep in eps) {
            val num = ep.optDouble("sort", 0.0).toInt()
            val air = ep.optString("airdate").trim()
            if (num > 0 && air.length >= 10) out[num] = air.take(10)
        }
        return out
    }

    private suspend fun tvMazeAirDates(w: Work): Map<Int, String> {
        val candidate = w.original.ifBlank { w.title }.trim()
        if (candidate.isBlank()) return emptyMap()
        val q = URLEncoder.encode(candidate, "UTF-8")
        val root = Net.json("https://api.tvmaze.com/singlesearch/shows?q=$q&embed=episodes")
        val eps = root.optJSONObject("_embedded")?.optJSONArray("episodes")?.objects().orEmpty()
        val out = LinkedHashMap<Int, String>()
        for (ep in eps) {
            if (ep.optInt("season", 1) != w.season) continue
            val num = ep.optInt("number", 0)
            val air = ep.optString("airdate").trim()
            if (num > 0 && air.length >= 10) out[num] = air.take(10)
        }
        return out
    }

    fun applyAirDates(series: SeriesMeta, dates: Map<Int, String>): SeriesMeta {
        if (dates.isEmpty()) return series
        return series.copy(episodes = series.episodes.map { ep ->
            if (ep.airDate.isNotBlank()) ep
            else dates[ep.number]?.let { ep.copy(airDate = it) } ?: ep
        })
    }

    /**
     * TVBox-style ongoing drama signal: if the show is from the current year (or later)
     * and loaded site catalogs have a clear maximum available episode < totalEpisodes,
     * return that max episode number so higher episodes are marked un-aired/unavailable.
     */
    fun siteUpdatedTo(
        groups: List<CatalogGroup>,
        work: Work,
        totalEpisodes: Int,
        today: LocalDate = LocalDate.now()
    ): Int? {
        if (groups.isEmpty() || totalEpisodes <= 1) return null
        val workYear = work.year.take(4).toIntOrNull()
        val isRecent = workYear == null || workYear >= today.year
        if (!isRecent) return null
        val maxEp = groups.asSequence()
            .flatMap { it.road.episodes.asSequence() }
            .mapNotNull { Identity.episode(it.name) }
            .filter { it in 1..totalEpisodes }
            .maxOrNull() ?: return null
        return if (maxEp < totalEpisodes) maxEp else null
    }
}
