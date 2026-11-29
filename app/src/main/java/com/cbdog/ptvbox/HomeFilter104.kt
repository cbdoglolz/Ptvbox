package com.cbdog.ptvbox

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

data class HomeFilterSpec104(
    val entry: String = "剧集",
    val years: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val regions: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val sort: String = "popular",
    val yearMulti: Boolean = false,
    val langMulti: Boolean = false,
    val regionMulti: Boolean = false,
    val genreMulti: Boolean = false
) {
    fun hasConditions(): Boolean = years.isNotEmpty() || languages.isNotEmpty() || regions.isNotEmpty() || genres.isNotEmpty() || sort != "popular"
    fun isEmpty(): Boolean = entry.isBlank() && !hasConditions()
    fun primaryKind(): String = if (entry == "电影") "movie" else "tv"
    fun summary(): String {
        val parts = buildList {
            if (entry.isNotBlank()) add(entry)
            if (years.isNotEmpty()) add(years.joinToString("/"))
            if (languages.isNotEmpty()) add(languages.joinToString("/"))
            if (regions.isNotEmpty()) add(regions.joinToString("/"))
            if (genres.isNotEmpty()) add(genres.joinToString("+"))
            if (sort != "popular") add(HomeFilterOptions104.sortLabel(sort))
        }
        return parts.joinToString(" · ").ifBlank { "全部" }
    }
    fun cacheKey(): String = "$entry|s=$sort|y=${years.joinToString(",")}|l=${languages.joinToString(",")}|r=${regions.joinToString(",")}|g=${genres.joinToString(",")}"
}

internal object HomeFilterOptions104 {
    val entries = listOf("剧集", "电影", "动画", "综艺", "纪录片", "儿童")
    val sorts = listOf(
        "popular" to "综合热门",
        "latest" to "最新上映",
        "rating" to "高分优先",
        "hot" to "近期热播"
    )
    fun sortLabel(id: String): String = sorts.firstOrNull { it.first == id }?.second ?: "综合热门"

    fun years(currentYear: Int = LocalDate.now().year): List<String> = buildList {
        for (y in currentYear downTo 2010) add(y.toString())
        addAll(listOf("2000's", "1990's", "1980's", "1970's", "<1970"))
    }
    val languages = listOf("中文", "粤语", "英语", "日语", "韩语", "法语", "西班牙语", "泰语", "德语", "其他")
    val regions = listOf("中国大陆", "中国香港", "中国台湾", "日本", "韩国", "美国", "英国", "法国", "泰国", "其他")
    val genres = listOf("剧情", "喜剧", "爱情", "悬疑", "犯罪", "科幻", "动画", "纪录片", "奇幻", "冒险")

    fun nearestSelectedIndex(selectedIndices: List<Int>, currentCol: Int, size: Int): Int {
        if (size <= 0) return 0
        if (selectedIndices.isNotEmpty()) {
            return selectedIndices.minBy { abs(it - currentCol) }.coerceIn(0, size - 1)
        }
        return currentCol.coerceIn(0, size - 1)
    }

    fun yearRange(label: String): Pair<String, String>? = when {
        label.matches(Regex("\\d{4}")) -> "$label-01-01" to "$label-12-31"
        label == "2000's" || label == "2000年代" -> "2000-01-01" to "2009-12-31"
        label == "1990's" || label == "1990年代" -> "1990-01-01" to "1999-12-31"
        label == "1980's" || label == "1980年代" -> "1980-01-01" to "1989-12-31"
        label == "1970's" || label == "1970年代" -> "1970-01-01" to "1979-12-31"
        label == "<1970" || label == "1970年前" -> "1880-01-01" to "1969-12-31"
        label.contains("—") -> {
            val parts = label.split("—")
            if (parts.size == 2) "${parts[0]}-01-01" to "${parts[1]}-12-31" else null
        }
        else -> null
    }

    fun tmdbLangCode(label: String): String? = when (label) {
        "中文" -> "zh"; "粤语" -> "cn"; "英语" -> "en"; "日语" -> "ja"; "韩语" -> "ko"
        "法语" -> "fr"; "西班牙语" -> "es"; "泰语" -> "th"; "德语" -> "de"; else -> null
    }

    fun tmdbRegionCode(label: String): String? = when (label) {
        "中国大陆" -> "CN"; "中国香港" -> "HK"; "中国台湾" -> "TW"; "日本" -> "JP"; "韩国" -> "KR"
        "美国" -> "US"; "英国" -> "GB"; "法国" -> "FR"; "泰国" -> "TH"; else -> null
    }

    fun tmdbGenreId(label: String, isMovie: Boolean): String? = when (label) {
        "剧情" -> "18"; "喜剧" -> "35"; "爱情" -> "10749"; "悬疑" -> "9648"; "犯罪" -> "80"
        "科幻" -> if (isMovie) "878" else "10765"
        "动画" -> "16"; "纪录片" -> "99"
        "奇幻" -> if (isMovie) "14" else "10765"
        "冒险" -> if (isMovie) "12" else "10759"
        "儿童" -> if (isMovie) "10751" else "10762"
        "综艺" -> "10764"
        else -> null
    }

    fun doubanDecadeTag(label: String): String = when (label) {
        "2000's", "2000年代" -> "2000年代"
        "1990's", "1990年代" -> "1990年代"
        "1980's", "1980年代" -> "1980年代"
        "1970's", "1970年代" -> "1970年代"
        "<1970", "1970年前" -> "更早"
        else -> if (label.matches(Regex("\\d{4}"))) label else "更早"
    }

    fun doubanSortCode(sort: String): String = when (sort) {
        "latest" -> "R"
        "rating" -> "S"
        "hot" -> "T"
        else -> "U"
    }

    fun tmdbSortBy(sort: String, isMovie: Boolean): String = when (sort) {
        "latest" -> if (isMovie) "primary_release_date.desc" else "first_air_date.desc"
        "rating" -> "vote_average.desc"
        "hot" -> "vote_count.desc"
        else -> "popularity.desc"
    }
}

private val FilterPanelShape = RoundedCornerShape(16.dp)
private val FilterChipShape = RoundedCornerShape(8.dp)
private val FilterSwitchShape = RoundedCornerShape(16.dp)
private val FilterActionShape = RoundedCornerShape(10.dp)
private val FilterSelectedBg = Color(0xFF4B3D88)
private val FilterFocusFill = Color(0x554E4299)
private val FilterSwitchOffBg = Color(0xFF23223A)
private val FilterSwitchOnBg = Color(0xFF3A2E6C)

private fun toggleFilterList(current: List<String>, value: String, multi: Boolean): List<String> = when {
    value in current -> current - value
    multi -> current + value
    else -> listOf(value)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable internal fun HomeFilterDialog104(
    initial: HomeFilterSpec104,
    onApply: (HomeFilterSpec104) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    lockedEntry: String? = null
) {
    val scope = rememberCoroutineScope()
    var entry by remember(initial, lockedEntry) { mutableStateOf(lockedEntry ?: initial.entry) }
    var years by remember(initial) { mutableStateOf(initial.years) }
    var yearMulti by remember(initial) { mutableStateOf(initial.yearMulti) }
    var languages by remember(initial) { mutableStateOf(initial.languages) }
    var langMulti by remember(initial) { mutableStateOf(initial.langMulti) }
    var regions by remember(initial) { mutableStateOf(initial.regions) }
    var regionMulti by remember(initial) { mutableStateOf(initial.regionMulti) }
    var genres by remember(initial) { mutableStateOf(initial.genres) }
    var genreMulti by remember(initial) { mutableStateOf(initial.genreMulti) }
    var sort by remember(initial) { mutableStateOf(initial.sort) }

    val yearOptions = remember { HomeFilterOptions104.years() }
    val yearRowState = rememberLazyListState()

    val topResetFocus = remember { FocusRequester() }
    val topApplyFocus = remember { FocusRequester() }
    val bottomResetFocus = remember { FocusRequester() }
    val bottomApplyFocus = remember { FocusRequester() }

    val entryReqs = remember { List(HomeFilterOptions104.entries.size) { FocusRequester() } }
    val yearSwitchReq = remember { FocusRequester() }
    val yearReqs = remember(yearOptions.size) { List(yearOptions.size) { FocusRequester() } }
    val langSwitchReq = remember { FocusRequester() }
    val langReqs = remember { List(HomeFilterOptions104.languages.size) { FocusRequester() } }
    val regionSwitchReq = remember { FocusRequester() }
    val regionReqs = remember { List(HomeFilterOptions104.regions.size) { FocusRequester() } }
    val genreSwitchReq = remember { FocusRequester() }
    val genreReqs = remember { List(HomeFilterOptions104.genres.size) { FocusRequester() } }
    val sortReqs = remember { List(HomeFilterOptions104.sorts.size) { FocusRequester() } }

    fun focusRow(rowId: Int, fromCol: Int) {
        when (rowId) {
            0 -> runCatching { topApplyFocus.requestFocus() }
            1 -> {
                val selIdx = HomeFilterOptions104.entries.indexOf(entry).let { if (it >= 0) listOf(it) else emptyList() }
                val idx = HomeFilterOptions104.nearestSelectedIndex(selIdx, fromCol.coerceAtLeast(0), entryReqs.size)
                runCatching { entryReqs[idx].requestFocus() }
            }
            2 -> {
                if (fromCol < 0 && years.isEmpty()) {
                    runCatching { yearSwitchReq.requestFocus() }
                } else {
                    val selIdx = years.mapNotNull { y -> yearOptions.indexOf(y).takeIf { it >= 0 } }
                    val target = HomeFilterOptions104.nearestSelectedIndex(selIdx, fromCol.coerceAtLeast(0), yearReqs.size)
                    val visible = yearRowState.layoutInfo.visibleItemsInfo.any { it.index == target }
                    if (visible) {
                        runCatching { yearReqs[target].requestFocus() }
                    } else {
                        scope.launch {
                            yearRowState.scrollToItem(target.coerceAtLeast(0))
                            withFrameNanos {}
                            runCatching { yearReqs[target].requestFocus() }
                        }
                    }
                }
            }
            3 -> {
                if (fromCol < 0 && languages.isEmpty()) runCatching { langSwitchReq.requestFocus() }
                else {
                    val selIdx = languages.mapNotNull { l -> HomeFilterOptions104.languages.indexOf(l).takeIf { it >= 0 } }
                    val idx = HomeFilterOptions104.nearestSelectedIndex(selIdx, fromCol.coerceAtLeast(0), langReqs.size)
                    runCatching { langReqs[idx].requestFocus() }
                }
            }
            4 -> {
                if (fromCol < 0 && regions.isEmpty()) runCatching { regionSwitchReq.requestFocus() }
                else {
                    val selIdx = regions.mapNotNull { r -> HomeFilterOptions104.regions.indexOf(r).takeIf { it >= 0 } }
                    val idx = HomeFilterOptions104.nearestSelectedIndex(selIdx, fromCol.coerceAtLeast(0), regionReqs.size)
                    runCatching { regionReqs[idx].requestFocus() }
                }
            }
            5 -> {
                if (fromCol < 0 && genres.isEmpty()) runCatching { genreSwitchReq.requestFocus() }
                else {
                    val selIdx = genres.mapNotNull { g -> HomeFilterOptions104.genres.indexOf(g).takeIf { it >= 0 } }
                    val idx = HomeFilterOptions104.nearestSelectedIndex(selIdx, fromCol.coerceAtLeast(0), genreReqs.size)
                    runCatching { genreReqs[idx].requestFocus() }
                }
            }
            6 -> {
                val selIdx = HomeFilterOptions104.sorts.indexOfFirst { it.first == sort }.let { if (it >= 0) listOf(it) else emptyList() }
                val idx = HomeFilterOptions104.nearestSelectedIndex(selIdx, fromCol.coerceAtLeast(0), sortReqs.size)
                runCatching { sortReqs[idx].requestFocus() }
            }
            7 -> runCatching { bottomApplyFocus.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos {}
        focusRow(if (lockedEntry != null) 2 else 1, 0)
    }

    fun resetDraft() {
        entry = lockedEntry ?: ""
        years = emptyList()
        yearMulti = false
        languages = emptyList()
        langMulti = false
        regions = emptyList()
        regionMulti = false
        genres = emptyList()
        genreMulti = false
        sort = "popular"
        onReset()
    }

    fun submit() {
        val spec = HomeFilterSpec104(
            entry = lockedEntry ?: entry,
            years = years,
            languages = languages,
            regions = regions,
            genres = genres,
            sort = sort,
            yearMulti = yearMulti,
            langMulti = langMulti,
            regionMulti = regionMulti,
            genreMulti = genreMulti
        )
        if (lockedEntry == null && spec.isEmpty()) {
            onReset()
            onDismiss()
        } else if (lockedEntry != null && !spec.hasConditions()) {
            onReset()
            onDismiss()
        } else {
            onApply(if (spec.entry.isBlank()) spec.copy(entry = "剧集") else spec)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color(0x66070812)).padding(top = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier.fillMaxWidth(0.92f).widthIn(max = 1140.dp)
                    .background(Color(0xFF151428), FilterPanelShape)
                    .border(1.dp, Color(0x884F4A78), FilterPanelShape)
                    .trapFocusEdges104(up = true, down = true, left = true, right = true)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Header: 筛选 on left; 重置 (instant reset!) + 应用筛选 on top-right
                Row(
                    Modifier.fillMaxWidth().trapFocusEdges104(up = true, right = true),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (lockedEntry != null) "${lockedEntry}筛选" else "筛选", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FastFilterAction104(
                            label = "重置",
                            primary = false,
                            modifier = Modifier.focusRequester(topResetFocus)
                                .focusProperties { up = FocusRequester.Cancel; right = topApplyFocus }
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) { focusRow(if (lockedEntry != null) 2 else 1, 0); true } else false
                                },
                            onClick = ::resetDraft
                        )
                        FastFilterAction104(
                            label = "应用筛选",
                            primary = true,
                            modifier = Modifier.focusRequester(topApplyFocus)
                                .focusProperties { up = FocusRequester.Cancel; left = topResetFocus }
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) { focusRow(if (lockedEntry != null) 2 else 1, 0); true } else false
                                },
                            onClick = ::submit
                        )
                    }
                }

                // Row 1: 分类 (hidden when lockedEntry is set, e.g. Anime-only filter!)
                if (lockedEntry == null) {
                    FilterStaticRow104(
                        title = "分类",
                        options = HomeFilterOptions104.entries,
                        selectedSet = if (entry.isBlank()) emptySet() else setOf(entry),
                        requesters = entryReqs,
                        onUp = { focusRow(0, it) },
                        onDown = { focusRow(2, it) },
                        onSelect = { entry = if (entry == it) "" else it }
                    )
                }

                // Row 2: 年份 (LazyRow with strict uniform 30.dp chip height!)
                FilterLazyMultiRow104(
                    title = "年份",
                    options = yearOptions,
                    selected = years,
                    multi = yearMulti,
                    listState = yearRowState,
                    switchReq = yearSwitchReq,
                    requesters = yearReqs,
                    compact = true,
                    onUp = { focusRow(if (lockedEntry != null) 0 else 1, it) },
                    onDown = { focusRow(3, it) },
                    onToggleMulti = {
                        val next = !yearMulti; yearMulti = next
                        if (!next && years.size > 1) years = listOf(years.last())
                    },
                    onToggleOption = { years = toggleFilterList(years, it, yearMulti) }
                )

                // Row 3: 语言 (flat Row — zero LazyRow overhead for 10 items!)
                FilterFlatMultiRow104(
                    title = "语言",
                    options = HomeFilterOptions104.languages,
                    selected = languages,
                    multi = langMulti,
                    switchReq = langSwitchReq,
                    requesters = langReqs,
                    onUp = { focusRow(2, it) },
                    onDown = { focusRow(4, it) },
                    onToggleMulti = {
                        val next = !langMulti; langMulti = next
                        if (!next && languages.size > 1) languages = listOf(languages.last())
                    },
                    onToggleOption = { languages = toggleFilterList(languages, it, langMulti) }
                )

                // Row 4: 国家/地区 (flat Row — strict row-by-row DOWN -> Row 5 类型!)
                FilterFlatMultiRow104(
                    title = "国家/地区",
                    options = HomeFilterOptions104.regions,
                    selected = regions,
                    multi = regionMulti,
                    switchReq = regionSwitchReq,
                    requesters = regionReqs,
                    onUp = { focusRow(3, it) },
                    onDown = { focusRow(5, it) },
                    onToggleMulti = {
                        val next = !regionMulti; regionMulti = next
                        if (!next && regions.size > 1) regions = listOf(regions.last())
                    },
                    onToggleOption = { regions = toggleFilterList(regions, it, regionMulti) }
                )

                // Row 5: 类型
                FilterFlatMultiRow104(
                    title = "类型",
                    options = HomeFilterOptions104.genres,
                    selected = genres,
                    multi = genreMulti,
                    switchReq = genreSwitchReq,
                    requesters = genreReqs,
                    onUp = { focusRow(4, it) },
                    onDown = { focusRow(6, it) },
                    onToggleMulti = {
                        val next = !genreMulti; genreMulti = next
                        if (!next && genres.size > 1) genres = listOf(genres.last())
                    },
                    onToggleOption = { genres = toggleFilterList(genres, it, genreMulti) }
                )

                // Row 6: 排序
                FilterStaticRow104(
                    title = "排序",
                    options = HomeFilterOptions104.sorts.map { it.second },
                    selectedSet = setOf(HomeFilterOptions104.sortLabel(sort)),
                    requesters = sortReqs,
                    onUp = { focusRow(5, it) },
                    onDown = { focusRow(7, it) },
                    onSelect = { label -> sort = HomeFilterOptions104.sorts.firstOrNull { it.second == label }?.first ?: "popular" }
                )

                // Footer bottom-right: 重置 (instant reset!) + 应用筛选
                Row(
                    Modifier.fillMaxWidth().trapFocusEdges104(down = true, right = true),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FastFilterAction104(
                        label = "重置",
                        primary = false,
                        modifier = Modifier.focusRequester(bottomResetFocus)
                            .focusProperties { down = bottomApplyFocus; right = bottomApplyFocus }
                            .onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) { focusRow(6, 0); true } else false
                            },
                        onClick = onReset
                    )
                    Spacer(Modifier.width(8.dp))
                    FastFilterAction104(
                        label = "应用筛选",
                        primary = true,
                        modifier = Modifier.focusRequester(bottomApplyFocus)
                            .focusProperties { left = bottomResetFocus; down = FocusRequester.Cancel }
                            .onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) { focusRow(6, 0); true } else false
                            },
                        onClick = ::submit
                    )
                }
            }
        }
    }
}

@Composable private fun FilterStaticRow104(
    title: String,
    options: List<String>,
    selectedSet: Set<String>,
    requesters: List<FocusRequester>,
    onUp: (Int) -> Unit,
    onDown: (Int) -> Unit,
    onSelect: (String) -> Unit
) {
    val c = LocalCinema.current
    Row(
        Modifier.fillMaxWidth().height(32.dp).trapFocusEdges104(right = true),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = c.muted, fontSize = 12.5.sp, modifier = Modifier.width(62.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            options.forEachIndexed { idx, label ->
                FastFilterChip104(
                    label = label,
                    selected = label in selectedSet,
                    modifier = Modifier.focusRequester(requesters[idx]).onPreviewKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown) {
                            when (e.key) {
                                Key.DirectionUp -> { onUp(idx); true }
                                Key.DirectionDown -> { onDown(idx); true }
                                else -> false
                            }
                        } else false
                    },
                    onClick = { onSelect(label) }
                )
            }
        }
    }
}

@Composable private fun FilterFlatMultiRow104(
    title: String,
    options: List<String>,
    selected: List<String>,
    multi: Boolean,
    switchReq: FocusRequester,
    requesters: List<FocusRequester>,
    onUp: (Int) -> Unit,
    onDown: (Int) -> Unit,
    onToggleMulti: () -> Unit,
    onToggleOption: (String) -> Unit
) {
    val c = LocalCinema.current
    val selectedSet = remember(selected) { selected.toSet() }
    Row(
        Modifier.fillMaxWidth().height(32.dp).trapFocusEdges104(right = true),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = c.muted, fontSize = 12.5.sp, modifier = Modifier.width(62.dp))
        FastFilterSwitch104(
            multi = multi,
            modifier = Modifier.focusRequester(switchReq).onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown) {
                    when (e.key) {
                        Key.DirectionUp -> { onUp(-1); true }
                        Key.DirectionDown -> { onDown(-1); true }
                        else -> false
                    }
                } else false
            },
            onToggle = onToggleMulti
        )
        Row(
            Modifier.weight(1f).trapFocusEdges104(right = true),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, item ->
                val isSel = item in selectedSet
                FastFilterChip104(
                    label = if (multi && isSel) "✓ $item" else item,
                    selected = isSel,
                    modifier = Modifier.focusRequester(requesters[idx]).onPreviewKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown) {
                            when (e.key) {
                                Key.DirectionUp -> { onUp(idx); true }
                                Key.DirectionDown -> { onDown(idx); true }
                                else -> false
                            }
                        } else false
                    },
                    onClick = { onToggleOption(item) }
                )
            }
        }
    }
}

@Composable private fun FilterLazyMultiRow104(
    title: String,
    options: List<String>,
    selected: List<String>,
    multi: Boolean,
    listState: LazyListState,
    switchReq: FocusRequester,
    requesters: List<FocusRequester>,
    compact: Boolean = false,
    onUp: (Int) -> Unit,
    onDown: (Int) -> Unit,
    onToggleMulti: () -> Unit,
    onToggleOption: (String) -> Unit
) {
    val c = LocalCinema.current
    val selectedSet = remember(selected) { selected.toSet() }
    Row(
        Modifier.fillMaxWidth().height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = c.muted, fontSize = 12.5.sp, modifier = Modifier.width(62.dp))
        FastFilterSwitch104(
            multi = multi,
            modifier = Modifier.focusRequester(switchReq).onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown) {
                    when (e.key) {
                        Key.DirectionUp -> { onUp(-1); true }
                        Key.DirectionDown -> { onDown(-1); true }
                        else -> false
                    }
                } else false
            },
            onToggle = onToggleMulti
        )
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f).height(30.dp).trapFocusEdges104(right = true),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(options, key = { _, it -> it }, contentType = { _, _ -> "chip" }) { idx, item ->
                val isSel = item in selectedSet
                FastFilterChip104(
                    label = if (multi && isSel) "✓ $item" else item,
                    selected = isSel,
                    compact = compact,
                    modifier = Modifier.focusRequester(requesters[idx]).onPreviewKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown) {
                            when (e.key) {
                                Key.DirectionUp -> { onUp(idx); true }
                                Key.DirectionDown -> { onDown(idx); true }
                                else -> false
                            }
                        } else false
                    },
                    onClick = { onToggleOption(item) }
                )
            }
        }
    }
}

/** Draw-phase zero-recomposition flat chip with fixed 30.dp height (identical baseline for digits & CJK). */
@Composable private fun FastFilterChip104(
    label: String,
    selected: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusedState = remember { mutableStateOf(false) }
    Box(
        modifier
            .height(30.dp)
            .clip(FilterChipShape)
            .background(if (selected) FilterSelectedBg else Color.Transparent)
            .drawWithContent {
                if (focusedState.value) {
                    drawRoundRect(
                        color = FilterFocusFill,
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
                drawContent()
                if (focusedState.value) {
                    val stroke = 1.6.dp.toPx()
                    val half = stroke / 2f
                    drawRoundRect(
                        brush = PtvFocusBorder,
                        topLeft = Offset(half, half),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(stroke)
                    )
                }
            }
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 9.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color(0xFFD5D2E8),
            fontSize = if (compact) 12.sp else 12.5.sp,
            lineHeight = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            style = androidx.compose.ui.text.TextStyle(
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable private fun FastFilterSwitch104(
    multi: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    val focusedState = remember { mutableStateOf(false) }
    Row(
        modifier
            .height(28.dp)
            .clip(FilterSwitchShape)
            .background(if (multi) FilterSwitchOnBg else FilterSwitchOffBg)
            .drawWithContent {
                if (focusedState.value) {
                    drawRoundRect(color = FilterFocusFill, cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()))
                }
                drawContent()
                if (focusedState.value) {
                    val stroke = 1.6.dp.toPx(); val half = stroke / 2f
                    drawRoundRect(
                        brush = PtvFocusBorder,
                        topLeft = Offset(half, half),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(stroke)
                    )
                }
            }
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("多选", color = if (multi) Color.White else Color(0xFFA7A2C2), fontSize = 11.5.sp, maxLines = 1)
        Box(Modifier.width(22.dp).height(12.dp).background(if (multi) PcAccent else Color(0xFF474464), RoundedCornerShape(8.dp)).padding(2.dp)) {
            Box(Modifier.size(8.dp).align(if (multi) Alignment.CenterEnd else Alignment.CenterStart).background(Color.White, CircleShape))
        }
    }
}

@Composable private fun FastFilterAction104(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusedState = remember { mutableStateOf(false) }
    Box(
        modifier
            .height(30.dp)
            .clip(FilterActionShape)
            .background(if (primary) Color(0xFF634BC8) else Color(0xFF23223C))
            .drawWithContent {
                if (focusedState.value) {
                    drawRoundRect(color = FilterFocusFill, cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()))
                }
                drawContent()
                if (focusedState.value) {
                    val stroke = 1.8.dp.toPx(); val half = stroke / 2f
                    drawRoundRect(
                        brush = PtvFocusBorder,
                        topLeft = Offset(half, half),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(stroke)
                    )
                }
            }
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = if (primary) 18.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = if (primary) 13.sp else 12.5.sp,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
