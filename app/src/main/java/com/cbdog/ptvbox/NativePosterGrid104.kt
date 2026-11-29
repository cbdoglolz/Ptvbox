package com.cbdog.ptvbox

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.tv.material3.Text
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import coil3.SingletonImageLoader
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.target
import coil3.size.Precision
import kotlinx.coroutines.delay

internal object PagingBannerPolicy104 {
    const val MIN_VISIBLE_MS = 2000L
    fun remainingVisibleMs(lastTriggerMs: Long, nowMs: Long, minDurationMs: Long = MIN_VISIBLE_MS): Long =
        (lastTriggerMs + minDurationMs - nowMs).coerceAtLeast(0L)
}

internal object PosterScrollPolicy104 {
    /** Minimum interval between held vertical row steps for constant-velocity Apple-TV-like glide. */
    const val HELD_VERTICAL_PACE_MS = 115L

    /** Strict column-locked downward target index, or -1 if already on the last row. */
    fun nextDownIndex(currentIndex: Int, spanCount: Int, totalCount: Int): Int {
        if (currentIndex < 0 || totalCount <= 0 || spanCount <= 0) return -1
        val direct = currentIndex + spanCount
        if (direct < totalCount) return direct
        val currentRow = currentIndex / spanCount
        val lastRow = (totalCount - 1) / spanCount
        return if (currentRow < lastRow) totalCount - 1 else -1
    }

    /** Strict column-locked upward target index, or -1 if on row 0 (allow exit to header). */
    fun nextUpIndex(currentIndex: Int, spanCount: Int): Int {
        if (currentIndex < spanCount || spanCount <= 0) return -1
        return currentIndex - spanCount
    }

    /** True ONLY when focused poster is on the last loaded row (never triggers early on row 1!). */
    fun isOnLastRow(focusedIndex: Int, spanCount: Int, totalCount: Int): Boolean {
        if (focusedIndex < 0 || totalCount <= 0 || spanCount <= 0) return false
        val lastRowStart = ((totalCount - 1) / spanCount) * spanCount
        return focusedIndex >= lastRowStart
    }
}

private val StickyBannerBrush104 = Brush.horizontalGradient(
    listOf(Color(0xEE351B6E), Color(0xEE5B2BA6), Color(0xEE2B4F9E))
)

/**
 * Unified paging toast/banner used across ALL poster-paging screens.
 * Stays visible for at least 3 seconds from the latest trigger; re-triggering within
 * those 3 seconds resets the countdown without ever flickering off/on.
 */
@Composable
internal fun StickyPagingBanner104(
    loading: Boolean,
    triggerToken: Int,
    text: String = "正在加载下一页片单…",
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    var lastTriggerMs by remember { mutableLongStateOf(0L) }
    var seenToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(loading, triggerToken) {
        val newlyTriggered = triggerToken > seenToken
        if (newlyTriggered) seenToken = triggerToken
        if (loading || newlyTriggered) {
            lastTriggerMs = SystemClock.uptimeMillis()
            visible = true
        }
        if (!loading && visible) {
            val remain = PagingBannerPolicy104.remainingVisibleMs(lastTriggerMs, SystemClock.uptimeMillis())
            if (remain > 0L) delay(remain)
            visible = false
        }
    }

    if (visible) {
        Row(
            modifier
                .background(StickyBannerBrush104, RoundedCornerShape(14.dp))
                .border(1.5.dp, PtvFocusBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(9.dp).background(PcCyan, CircleShape))
            Text(text, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

private class PosterAspectFrame104(context: Context) : FrameLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = if (w > 0) (w * 230f / 158f).toInt() else MeasureSpec.getSize(heightMeasureSpec)
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
        )
    }
}

private class FocusBorderDrawable104(private val strokePx: Float, private val radiusPx: Float) : Drawable() {
    var active: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidateSelf()
            }
        }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
    }
    private val rect = RectF()
    private var shaderWidth = -1

    override fun draw(canvas: Canvas) {
        if (!active) return
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        if (shaderWidth != b.width()) {
            shaderWidth = b.width()
            paint.shader = LinearGradient(
                0f, 0f, b.width().toFloat(), 0f,
                intArrayOf(0xFF4AD6FF.toInt(), 0xFF9C6BFF.toInt(), 0xFFFF5FD2.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val half = strokePx / 2f
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half)
        canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

private class NativePosterPalette104(
    val surface: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val green: Int,
    val cyan: Int,
    val mutedRating: Int
)

private class PosterViewHolder104(
    val root: LinearLayout,
    val posterBox: PosterAspectFrame104,
    val posterImage: ImageView,
    val focusBorder: FocusBorderDrawable104,
    val favBadge: TextView,
    val stateBadge: TextView,
    val upcomingBadge: TextView,
    val ratingBar: LinearLayout,
    val rating1: TextView,
    val rating2: TextView,
    val titleView: TextView,
    val yearView: TextView,
    val subtitleView: TextView
) : RecyclerView.ViewHolder(root) {
    var imageDisposable: Disposable? = null
    var lastImageUrl: String = ""
    var boundWorkKey: String = ""
    var boundWork: Work? = null
}

private class PosterGridAdapter104(
    private val context: Context,
    private val parentComposition: CompositionContext,
    private val model: PtvModel,
    private var rowTag: String,
    private var spanCount: Int,
    private var palette: NativePosterPalette104,
    private var primaryRating: String,
    private var secondaryRating: Boolean,
    private var hasHeader: Boolean,
    private var hasEmpty: Boolean,
    private var hasFooter: Boolean,
    private var subtitleProvider: ((Work) -> String)?,
    private val headerContentState: State<(@Composable () -> Unit)?>,
    private val emptyContentState: State<(@Composable () -> Unit)?>,
    private val footerContentState: State<(@Composable () -> Unit)?>,
    private val onFocusedIndex: (Int) -> Unit,
    private val onAtBottomDown: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_POSTER = 1
        const val TYPE_EMPTY = 2
        const val TYPE_FOOTER = 3
        const val PAYLOAD_META = "meta"
    }

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Int = (v * density + 0.5f).toInt()
    private val imageLoader = SingletonImageLoader.get(context)
    private val today = java.time.LocalDate.now()

    var works: List<Work> = emptyList()
        private set
    private var workIndexByRatingKey: Map<String, Int> = emptyMap()
    private var favorites: Set<String> = emptySet()
    private var watchStates: Map<String, WatchState> = emptyMap()
    private var tmdbConfigured: Boolean = false
    private var pendingFocusKey: String = ""
    private var pendingFocusFirst: Boolean = false
    private var attachedRv: RecyclerView? = null
    private var lastVerticalMoveMs: Long = 0L
    private var isScrollingFast: Boolean = false
    private val deferredMetaKeys = HashSet<String>()
    private val linearInterpolator = LinearInterpolator()
    private val decelInterpolator = DecelerateInterpolator(1.6f)

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        attachedRv = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        if (attachedRv === recyclerView) attachedRv = null
        super.onDetachedFromRecyclerView(recyclerView)
    }

    fun setScrolling(scrolling: Boolean) {
        if (isScrollingFast == scrolling) return
        isScrollingFast = scrolling
        if (!scrolling && deferredMetaKeys.isNotEmpty()) {
            val batch = deferredMetaKeys.toList()
            deferredMetaKeys.clear()
            for (k in batch) notifyPresentationUpdated(k)
        }
    }

    private fun moveFocusToPoster(targetWorkIndex: Int, continuousHold: Boolean = false) {
        val rv = attachedRv ?: return
        val targetAdapterPos = headerOffset() + targetWorkIndex
        val vh = rv.findViewHolderForAdapterPosition(targetAdapterPos)
        if (vh != null) {
            vh.itemView.requestFocus()
            val itemCenter = (vh.itemView.top + vh.itemView.bottom) / 2
            val rvCenter = rv.height / 2
            val dy = itemCenter - rvCenter
            if (kotlin.math.abs(dy) > dp(20f)) {
                if (continuousHold) {
                    rv.smoothScrollBy(0, dy, linearInterpolator, 120)
                } else {
                    rv.smoothScrollBy(0, dy, decelInterpolator, 200)
                }
            }
        } else {
            val glm = rv.layoutManager as? GridLayoutManager
            glm?.scrollToPositionWithOffset(targetAdapterPos, (rv.height * 0.28f).toInt())
            rv.post {
                rv.findViewHolderForAdapterPosition(targetAdapterPos)?.itemView?.requestFocus()
            }
        }
    }

    private class ComposeHolder(val composeView: ComposeView) : RecyclerView.ViewHolder(composeView)

    init {
        setHasStableIds(true)
    }

    fun headerOffset(): Int = if (hasHeader) 1 else 0

    fun updateConfig(
        newRowTag: String,
        newSpanCount: Int,
        newPalette: NativePosterPalette104,
        newPrimary: String,
        newSecondary: Boolean,
        newHasHeader: Boolean,
        newHasEmpty: Boolean,
        newHasFooter: Boolean,
        newSubtitle: ((Work) -> String)?,
        newFavorites: Set<String>,
        newWatchStates: Map<String, WatchState>,
        newTmdbConfigured: Boolean,
        newWorks: List<Work>,
        requestInitialFocus: Boolean
    ) {
        val structureChanged = hasHeader != newHasHeader || hasEmpty != newHasEmpty || hasFooter != newHasFooter
        val metaChanged = primaryRating != newPrimary || secondaryRating != newSecondary ||
            favorites != newFavorites || watchStates != newWatchStates || tmdbConfigured != newTmdbConfigured
        rowTag = newRowTag
        spanCount = newSpanCount
        palette = newPalette
        primaryRating = newPrimary
        secondaryRating = newSecondary
        hasHeader = newHasHeader
        hasEmpty = newHasEmpty
        hasFooter = newHasFooter
        subtitleProvider = newSubtitle
        favorites = newFavorites
        watchStates = newWatchStates
        tmdbConfigured = newTmdbConfigured

        val prevWorks = works
        works = newWorks
        workIndexByRatingKey = HashMap<String, Int>(newWorks.size * 2).apply {
            newWorks.forEachIndexed { idx, w -> put(w.ratingViewKey, idx) }
        }

        if (requestInitialFocus && prevWorks.isEmpty() && newWorks.isNotEmpty()) {
            pendingFocusFirst = true
        }
        val restorePrefix = "$rowTag|"
        if (model.restoreFocus.startsWith(restorePrefix)) {
            pendingFocusKey = model.restoreFocus.removePrefix(restorePrefix)
        }

        if (structureChanged) {
            notifyDataSetChanged()
        } else if (prevWorks.size < newWorks.size && isPrefix(prevWorks, newWorks)) {
            val start = headerOffset() + prevWorks.size
            val added = newWorks.size - prevWorks.size
            notifyItemRangeInserted(start, added)
            if (metaChanged) notifyItemRangeChanged(headerOffset(), prevWorks.size, PAYLOAD_META)
        } else if (prevWorks == newWorks) {
            if (metaChanged && newWorks.isNotEmpty()) {
                notifyItemRangeChanged(headerOffset(), newWorks.size, PAYLOAD_META)
            }
        } else {
            notifyDataSetChanged()
        }
    }

    private fun isPrefix(shorter: List<Work>, longer: List<Work>): Boolean {
        if (shorter.isEmpty() || shorter.size > longer.size) return false
        for (i in shorter.indices) {
            if (shorter[i].key != longer[i].key) return false
        }
        return true
    }

    fun notifyPresentationUpdated(ratingKey: String) {
        if (isScrollingFast) {
            deferredMetaKeys.add(ratingKey)
            return
        }
        val idx = workIndexByRatingKey[ratingKey] ?: return
        val adapterPos = headerOffset() + idx
        if (adapterPos in 0 until itemCount) {
            notifyItemChanged(adapterPos, PAYLOAD_META)
        }
    }

    override fun getItemCount(): Int {
        var count = 0
        if (hasHeader) count++
        count += works.size
        if (works.isEmpty() && hasEmpty) count++
        if (works.isNotEmpty() && hasFooter) count++
        return count
    }

    override fun getItemViewType(position: Int): Int {
        val offset = headerOffset()
        if (hasHeader && position == 0) return TYPE_HEADER
        if (works.isEmpty()) {
            if (hasEmpty && position == offset) return TYPE_EMPTY
        } else {
            if (position < offset + works.size) return TYPE_POSTER
            if (hasFooter) return TYPE_FOOTER
        }
        return TYPE_FOOTER
    }

    override fun getItemId(position: Int): Long = when (getItemViewType(position)) {
        TYPE_HEADER -> -100L
        TYPE_EMPTY -> -200L
        TYPE_FOOTER -> -300L
        else -> {
            val w = works.getOrNull(position - headerOffset())
            (w?.key?.hashCode()?.toLong() ?: position.toLong()) and 0x7FFFFFFFL
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        if (viewType != TYPE_POSTER) {
            val cv = ComposeView(context).apply {
                isFocusable = false
                isFocusableInTouchMode = false
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                setParentCompositionContext(parentComposition)
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setContent {
                    when (viewType) {
                        TYPE_HEADER -> headerContentState.value?.invoke()
                        TYPE_EMPTY -> emptyContentState.value?.invoke()
                        else -> footerContentState.value?.invoke()
                    }
                }
            }
            return ComposeHolder(cv)
        }

        val padH = dp(7f)
        val padV = dp(7f)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            clipChildren = false
            clipToPadding = false
            setPadding(padH, padV, padH, padV)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val radiusPx = 9f * density
        val focusBorder = FocusBorderDrawable104(2.6f * density, radiusPx)
        val posterBg = GradientDrawable().apply {
            setColor(palette.surface)
            cornerRadius = radiusPx
        }
        val posterBox = PosterAspectFrame104(context).apply {
            background = posterBg
            foreground = focusBorder
            clipToOutline = true
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                }
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val posterImage = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        posterBox.addView(posterImage)

        val favBadge = TextView(context).apply {
            text = "★"
            setTextColor(android.graphics.Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            background = GradientDrawable().apply {
                setColor(0x99515066.toInt())
                cornerRadius = 5f * density
            }
            setPadding(dp(4f), dp(1f), dp(4f), dp(1f))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply { setMargins(dp(5f), dp(5f), dp(5f), dp(5f)) }
        }
        posterBox.addView(favBadge)

        val stateBadge = TextView(context).apply {
            setTextColor(palette.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            background = GradientDrawable().apply {
                setColor(0xDD151322.toInt())
                cornerRadius = 4f * density
            }
            setPadding(dp(5f), dp(2f), dp(5f), dp(2f))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply { setMargins(dp(5f), dp(5f), dp(5f), dp(5f)) }
        }
        posterBox.addView(stateBadge)

        val upcomingBadge = TextView(context).apply {
            text = "未上映"
            setTextColor(0xFFF1B4E8.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xDD713151.toInt(), 0xDD4B2877.toInt())
            ).apply {
                cornerRadius = 5f * density
                setStroke(dp(1f), 0xFFBA6FD8.toInt())
            }
            setPadding(dp(6f), dp(2f), dp(6f), dp(2f))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.START
            ).apply { setMargins(dp(5f), dp(5f), dp(5f), dp(5f)) }
        }
        posterBox.addView(upcomingBadge)

        root.addView(posterBox)

        val ratingBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(palette.surface)
                cornerRadius = 4f * density
            }
            setPadding(dp(5f), 0, dp(5f), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(24f)
            ).apply { topMargin = dp(5f) }
        }
        val rating1 = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            includeFontPadding = false
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val rating2 = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            includeFontPadding = false
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        ratingBar.addView(rating1)
        ratingBar.addView(rating2)
        root.addView(ratingBar)

        val titleView = TextView(context).apply {
            setTextColor(palette.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4f) }
        }
        root.addView(titleView)

        val yearView = TextView(context).apply {
            setTextColor(palette.muted)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2f) }
        }
        root.addView(yearView)

        val subtitleView = TextView(context).apply {
            setTextColor(palette.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2f) }
        }
        root.addView(subtitleView)

        val holder = PosterViewHolder104(
            root, posterBox, posterImage, focusBorder, favBadge, stateBadge, upcomingBadge,
            ratingBar, rating1, rating2, titleView, yearView, subtitleView
        )

        // Attach listeners ONCE in onCreateViewHolder -> ZERO per-bind allocations!
        root.setOnFocusChangeListener { _, hasFocus ->
            holder.focusBorder.active = hasFocus
            val scale = if (hasFocus) 1.028f else 1f
            holder.posterBox.scaleX = scale
            holder.posterBox.scaleY = scale
            if (hasFocus) {
                val orig = holder.boundWork ?: return@setOnFocusChangeListener
                model.focusRow = rowTag
                model.focusWork = orig.key
                if (model.restoreFocus == "$rowTag|${orig.key}") model.restoreFocus = ""
                if (!isScrollingFast) model.artworkQueue.request(orig, priority = true)
                val idx = holder.bindingAdapterPosition - headerOffset()
                if (idx >= 0) onFocusedIndex(idx)
            }
        }
        root.setOnClickListener {
            val orig = holder.boundWork ?: return@setOnClickListener
            model.focusRow = rowTag
            model.focusWork = orig.key
            model.open(orig)
        }
        root.setOnKeyListener { _, keyCode, event ->
            if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
            val idx = holder.bindingAdapterPosition - headerOffset()
            if (idx < 0) return@setOnKeyListener false
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    val isRightEdge = (idx % spanCount == spanCount - 1) || (idx == works.size - 1)
                    if (isRightEdge) true else {
                        moveFocusToPoster(idx + 1)
                        true
                    }
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (idx % spanCount > 0) {
                        moveFocusToPoster(idx - 1)
                        true
                    } else false
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    val nextIdx = PosterScrollPolicy104.nextDownIndex(idx, spanCount, works.size)
                    if (nextIdx < 0) {
                        onAtBottomDown()
                        true
                    } else {
                        val now = SystemClock.uptimeMillis()
                        val elapsed = now - lastVerticalMoveMs
                        if (elapsed < PosterScrollPolicy104.HELD_VERTICAL_PACE_MS) {
                            true
                        } else {
                            val isHold = event.repeatCount > 0 || elapsed < 260L
                            lastVerticalMoveMs = now
                            moveFocusToPoster(nextIdx, continuousHold = isHold)
                            true
                        }
                    }
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    val prevIdx = PosterScrollPolicy104.nextUpIndex(idx, spanCount)
                    if (prevIdx < 0) {
                        false
                    } else {
                        val now = SystemClock.uptimeMillis()
                        val elapsed = now - lastVerticalMoveMs
                        if (elapsed < PosterScrollPolicy104.HELD_VERTICAL_PACE_MS) {
                            true
                        } else {
                            val isHold = event.repeatCount > 0 || elapsed < 260L
                            lastVerticalMoveMs = now
                            moveFocusToPoster(prevIdx, continuousHold = isHold)
                            true
                        }
                    }
                }
                else -> false
            }
        }
        return holder
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        onBindViewHolder(holder, position, mutableListOf())
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (getItemViewType(position) != TYPE_POSTER) return

        val h = holder as PosterViewHolder104
        val workIndex = position - headerOffset()
        val original = works.getOrNull(workIndex) ?: return
        val pres = model.presentationStore.peekPresentation(original.ratingViewKey)
        val links = model.presentationStore.peekRatings(original.ratingViewKey) ?: pres?.ratings
        if (pres == null && !isScrollingFast) model.artworkQueue.request(original, priority = false)

        val chineseTitle = pres?.ratings?.values?.filterNotNull()
            ?.firstOrNull { it.provider == "douban" && it.title.isNotBlank() }?.title
            ?: original.title
        val posterUrl = pres?.poster?.takeIf { it.isNotBlank() } ?: original.poster
        h.boundWork = original
        h.boundWorkKey = original.key

        // Poster image (skip re-enqueue if URL unchanged during metadata-only payload update)
        if (h.lastImageUrl != posterUrl || payloads.isEmpty()) {
            h.lastImageUrl = posterUrl
            h.imageDisposable?.dispose()
            if (posterUrl.isBlank()) {
                h.posterImage.setImageDrawable(null)
            } else {
                val req = ImageRequest.Builder(context)
                    .data(posterUrl)
                    .size(280, 420)
                    .precision(Precision.INEXACT)
                    .allowHardware(true)
                    .crossfade(false)
                    .target(h.posterImage)
                    .build()
                h.imageDisposable = imageLoader.enqueue(req)
            }
        }

        // Badges
        h.favBadge.visibility = if (original.key in favorites) View.VISIBLE else View.GONE
        val ws = watchStates[original.key]
        if (ws != null) {
            h.stateBadge.text = when (ws) {
                WatchState.PLANNED -> "想看"
                WatchState.WATCHING -> "在看"
                WatchState.COMPLETED -> "✓ 已看"
            }
            h.stateBadge.visibility = View.VISIBLE
        } else {
            h.stateBadge.visibility = View.GONE
        }
        h.upcomingBadge.visibility = if (original.isUpcoming(today)) View.VISIBLE else View.GONE

        // Ratings
        val p1 = primaryRating
        val p2 = if (primaryRating == "douban") "tmdb" else "douban"
        fun resolveRating(p: String): Pair<String, Int> {
            val known = links?.containsKey(p) == true
            val data = if (known) links?.get(p) else original.takeIf {
                it.provider == p && (p != "douban" || original.kind != "tv" || original.season == original.catalogSeason)
            }
            val matched = data != null && (p != "tmdb" || tmdbConfigured)
            val color = if (matched) {
                if (p == "douban") palette.green else palette.cyan
            } else palette.mutedRating
            val prefix = if (p == "douban") "豆瓣" else "TMDB"
            return "$prefix ${if (matched) data?.rating ?: "-" else "-"}" to color
        }
        val (t1, c1) = resolveRating(p1)
        h.rating1.text = t1
        h.rating1.setTextColor(c1)
        if (secondaryRating) {
            val (t2, c2) = resolveRating(p2)
            h.rating2.text = t2
            h.rating2.setTextColor(c2)
            h.rating2.visibility = View.VISIBLE
        } else {
            h.rating2.visibility = View.GONE
        }

        // Title, year, optional subtitle
        h.titleView.text = chineseTitle
        h.yearView.text = original.year
        val sub = subtitleProvider?.invoke(original).orEmpty()
        if (sub.isNotBlank()) {
            h.subtitleView.text = sub
            h.subtitleView.visibility = View.VISIBLE
        } else {
            h.subtitleView.visibility = View.GONE
        }

        h.focusBorder.active = h.root.isFocused
        val s = if (h.root.isFocused) 1.028f else 1f
        h.posterBox.scaleX = s
        h.posterBox.scaleY = s

        // Handle pending initial focus or focus restoration
        if ((pendingFocusKey.isNotEmpty() && pendingFocusKey == original.key) ||
            (pendingFocusFirst && workIndex == 0)
        ) {
            pendingFocusKey = ""
            pendingFocusFirst = false
            h.root.post { runCatching { h.root.requestFocus() } }
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is PosterViewHolder104) {
            holder.imageDisposable?.dispose()
            holder.imageDisposable = null
        }
        super.onViewRecycled(holder)
    }
}

/**
 * Unified high-FPS native RecyclerView poster grid with:
 * - Zero-recomposition native ViewHolder recycling (60 FPS D-pad hold on 32-bit ARM TV boxes)
 * - Optional full-span Compose header (Hero / Categories / ContinueRow)
 * - Automatic near-bottom paging + 3-second sticky non-flickering gradient banner
 * - Built-in right/bottom D-pad focus edge traps
 * - Optional automatic initial focus (fixes Credit/Actor/Studio screens)
 */
@Composable
internal fun NativePosterWall104(
    m: PtvModel,
    works: List<Work>,
    rowTag: String,
    modifier: Modifier = Modifier,
    columns: Int = 5,
    loading: Boolean = false,
    hasMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
    loadingText: String = "正在加载下一页片单…",
    subtitleProvider: ((Work) -> String)? = null,
    requestInitialFocus: Boolean = false,
    scrollToTopToken: Int = 0,
    headerContent: (@Composable () -> Unit)? = null,
    emptyContent: (@Composable () -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null
) {
    val c = LocalCinema.current
    val accent = PcAccent
    val palette = remember(c, accent) {
        NativePosterPalette104(
            surface = c.surface.toArgb(),
            text = c.text.toArgb(),
            muted = c.muted.toArgb(),
            accent = accent.toArgb(),
            green = PcGreen.toArgb(),
            cyan = PcCyan.toArgb(),
            mutedRating = Color(0xFF948C89).copy(alpha = 0.55f).toArgb()
        )
    }
    val primaryRating = remember(m.preferencesRevision) { m.config.text("primary_rating", "douban") }
    val secondaryRating = remember(m.preferencesRevision) { m.config.flag("secondary_rating", true) }

    var pagingTriggerToken by remember { mutableIntStateOf(0) }
    val latestOnLoadMore by rememberUpdatedState(onLoadMore)
    val latestHasMore by rememberUpdatedState(hasMore)
    val latestLoading by rememberUpdatedState(loading)
    val latestWorksSize by rememberUpdatedState(works.size)
    val parentComposition = rememberCompositionContext()
    val latestHeaderState = rememberUpdatedState(headerContent)
    val latestEmptyState = rememberUpdatedState(emptyContent)
    val latestFooterState = rememberUpdatedState(footerContent)
    val latestSubtitle by rememberUpdatedState(subtitleProvider)

    val triggerLoadMore = remember {
        {
            if (latestHasMore && !latestLoading && latestWorksSize > 0) {
                pagingTriggerToken++
                latestOnLoadMore?.invoke()
            }
        }
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var rvRef by remember { mutableStateOf<RecyclerView?>(null) }
    var adapterRef by remember { mutableStateOf<PosterGridAdapter104?>(null) }

    // Subscribe to per-work presentation updates without triggering Compose recomposition
    DisposableEffect(m.presentationStore) {
        val listener: (String) -> Unit = { key ->
            mainHandler.post { adapterRef?.notifyPresentationUpdated(key) }
        }
        m.presentationStore.addListener(listener)
        onDispose { m.presentationStore.removeListener(listener) }
    }

    LaunchedEffect(scrollToTopToken) {
        if (scrollToTopToken > 0) {
            rvRef?.scrollToPosition(0)
        }
    }

    Box(modifier.fillMaxSize().clipToBounds()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val adapter = PosterGridAdapter104(
                    context = ctx,
                    parentComposition = parentComposition,
                    model = m,
                    rowTag = rowTag,
                    spanCount = columns,
                    palette = palette,
                    primaryRating = primaryRating,
                    secondaryRating = secondaryRating,
                    hasHeader = latestHeaderState.value != null,
                    hasEmpty = latestEmptyState.value != null,
                    hasFooter = latestFooterState.value != null,
                    subtitleProvider = latestSubtitle,
                    headerContentState = latestHeaderState,
                    emptyContentState = latestEmptyState,
                    footerContentState = latestFooterState,
                    onFocusedIndex = { idx ->
                        if (latestHasMore && !latestLoading && PosterScrollPolicy104.isOnLastRow(idx, columns, latestWorksSize)) {
                            triggerLoadMore()
                        }
                    },
                    onAtBottomDown = {
                        triggerLoadMore()
                    }
                )
                adapterRef = adapter

                val glm = GridLayoutManager(ctx, columns).apply {
                    isItemPrefetchEnabled = true
                    initialPrefetchItemCount = columns
                    spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                        override fun getSpanSize(position: Int): Int =
                            if (adapter.getItemViewType(position) == PosterGridAdapter104.TYPE_POSTER) 1 else columns
                    }
                }

                RecyclerView(ctx).apply {
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setHasFixedSize(true)
                    isNestedScrollingEnabled = false
                    layoutManager = glm
                    this.adapter = adapter
                    itemAnimator = null
                    setItemViewCacheSize(20)
                    recycledViewPool.setMaxRecycledViews(PosterGridAdapter104.TYPE_POSTER, 30)
                    clipToPadding = false
                    clipChildren = false
                    val pad = (4f * ctx.resources.displayMetrics.density).toInt()
                    setPadding(pad, pad, pad, (24f * ctx.resources.displayMetrics.density).toInt())
                    descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                    addOnScrollListener(object : RecyclerView.OnScrollListener() {
                        override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                            adapter.setScrolling(newState != RecyclerView.SCROLL_STATE_IDLE)
                        }
                        override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                            if (dy <= 0) return
                            // Touch/mouse fallback: trigger ONLY when reaching the very last row
                            val lastComplete = glm.findLastCompletelyVisibleItemPosition()
                            val posterCount = latestWorksSize
                            if (posterCount > 0 && lastComplete >= adapter.headerOffset() + posterCount - 1) {
                                triggerLoadMore()
                            }
                        }
                    })
                    rvRef = this
                }
            },
            update = { rv ->
                val glm = rv.layoutManager as? GridLayoutManager
                if (glm != null && glm.spanCount != columns) glm.spanCount = columns
                adapterRef?.updateConfig(
                    newRowTag = rowTag,
                    newSpanCount = columns,
                    newPalette = palette,
                    newPrimary = primaryRating,
                    newSecondary = secondaryRating,
                    newHasHeader = headerContent != null,
                    newHasEmpty = emptyContent != null,
                    newHasFooter = footerContent != null,
                    newSubtitle = subtitleProvider,
                    newFavorites = m.user.favorites,
                    newWatchStates = m.user.states,
                    newTmdbConfigured = m.tmdbConfigured,
                    newWorks = works,
                    requestInitialFocus = requestInitialFocus
                )
            }
        )

        StickyPagingBanner104(
            loading = loading && works.isNotEmpty(),
            triggerToken = pagingTriggerToken,
            text = loadingText,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
        )
    }
}
