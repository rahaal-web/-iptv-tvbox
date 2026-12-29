package com.example.ui.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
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
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import coil.load
import coil.request.CachePolicy
import coil.size.Precision
import com.example.R
import com.example.data.local.LiveChannelEntity

private const val BG_CARD = 0xFF17171F.toInt()
private const val BG_CARD_FOCUSED = 0xFF282834.toInt()       // Soft lifted neutral fill (no red border)
private const val BG_MEDIA = 0xFF111118.toInt()
private const val BORDER_SUBTLE = 0xFF2A2A36.toInt()
private const val BORDER_FOCUS_HALO = 0x22FFFFFF.toInt()    // Subtle soft white outer bloom
private const val BORDER_FOCUS_RIM = 0xFFFFFFFF.toInt()     // Solid crisp fixed high-contrast focus frame
private const val COLOR_PRIMARY = 0xFFE50914.toInt()
private const val COLOR_PRIMARY_FOCUSED = 0xFFF22632.toInt()
private const val COLOR_TEXT_PRIMARY = 0xFFFFFFFF.toInt()
private const val COLOR_TEXT_SECONDARY = 0xFFA1A1AA.toInt()
private const val COLOR_ICON_IDLE = 0xFFD4D4D8.toInt()
private const val COLOR_AMBER = 0xFFF59E0B.toInt()
private const val COLOR_BADGE_BG = 0xB8000000.toInt()

private const val FOCUS_SCALE_CARD = 1.0f
private const val FOCUS_SCALE_CATEGORY = 1.0f

private fun Context.dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

/**
 * Crisp solid fixed focus border (zero blur, zero outer bloom, zero scale jitter).
 */
private fun makeFocusedLayerDrawable(
    ctx: Context,
    fillColor: Int,
    radiusDp: Int,
    isTv: Boolean,
): Drawable {
    val radius = ctx.dp(radiusDp).toFloat()
    val strokePx = ctx.dp(if (isTv) 3 else 2)
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(fillColor)
        setStroke(strokePx, BORDER_FOCUS_RIM)
    }
}

private fun applyFocusScale(
    view: View,
    focused: Boolean,
    scale: Float,
    radiusDp: Int = 12,
    lowEndMode: Boolean = false,
) {
    // Solid fixed focus frame — never scale or add translationZ shadows on weak TV CPUs
    view.scaleX = 1.0f
    view.scaleY = 1.0f
    view.translationZ = 0f
    view.foreground = if (focused && !lowEndMode) {
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = view.context.dp(radiusDp).toFloat()
            setColor(0x16FFFFFF)
        }
    } else {
        null
    }
}

private fun makeImageSize(ctx: Context, widthDp: Int, heightDp: Int, lowEndMode: Boolean): Pair<Int, Int> {
    val scale = if (lowEndMode) 0.72f else 1.0f
    val maxW = if (lowEndMode) 144 else 240
    val maxH = if (lowEndMode) 180 else 300
    val w = (ctx.dp(widthDp) * scale).toInt().coerceIn(64, maxW)
    val h = (ctx.dp(heightDp) * scale).toInt().coerceIn(48, maxH)
    return w to h
}

private fun makeCardSelector(
    ctx: Context,
    normalFill: Int,
    focusedFill: Int,
    radiusDp: Int,
    strokeDp: Int = 1,
    isTv: Boolean = false,
): StateListDrawable {
    val radius = ctx.dp(radiusDp).toFloat()
    val focused = makeFocusedLayerDrawable(ctx, focusedFill, radiusDp, isTv)
    val normal = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(normalFill)
        if (strokeDp > 0) setStroke(ctx.dp(strokeDp), BORDER_SUBTLE)
    }
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), focused)
        addState(intArrayOf(android.R.attr.state_selected), focused)
        addState(intArrayOf(), normal)
    }
}

/** Deterministic unique Long IDs for RecyclerView stable IDs so pagination never drops focus. */
private class StableIdMap {
    private val map = HashMap<String, Long>()
    private var nextId = 1L

    fun get(key: String): Long = map.getOrPut(key) { nextId++ }
}

private fun focusAdapterPosition(
    rv: RecyclerView,
    targetPos: Int,
    retryCount: Int = 0,
) {
    val lm = rv.layoutManager ?: return
    val existing = lm.findViewByPosition(targetPos)
    if (existing != null && existing.isAttachedToWindow) {
        existing.requestFocus()
        return
    }
    val offset = rv.paddingTop + rv.context.dp(8)
    when (lm) {
        is GridLayoutManager -> lm.scrollToPositionWithOffset(targetPos, offset)
        is LinearLayoutManager -> lm.scrollToPositionWithOffset(targetPos, offset)
        else -> rv.scrollToPosition(targetPos)
    }
    rv.post {
        val vh = rv.findViewHolderForAdapterPosition(targetPos)
        if (vh != null) {
            vh.itemView.requestFocus()
        } else if (retryCount < 2) {
            focusAdapterPosition(rv, targetPos, retryCount + 1)
        }
    }
}

private fun fastScrollStep(repeatCount: Int): Int = when {
    repeatCount >= 18 -> 3
    repeatCount >= 6 -> 2
    else -> 1
}

/**
 * Prevents DPAD_UP from escaping a scrolled RecyclerView grid to the search bar above
 * while earlier rows still exist, and accelerates scrolling on long-press UP/DOWN.
 */
private fun handleGridVerticalDpad(
    rv: RecyclerView,
    adapterPos: Int,
    itemCount: Int,
    keyCode: Int,
    repeatCount: Int,
    onLoadMore: (() -> Unit)?,
): Boolean {
    if (adapterPos == RecyclerView.NO_POSITION || itemCount <= 0) return false
    val lm = rv.layoutManager as? GridLayoutManager ?: return false
    val span = lm.spanCount.coerceAtLeast(1)
    val rowJump = fastScrollStep(repeatCount)

    return when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> {
            if (adapterPos >= span) {
                val targetPos = (adapterPos - span * rowJump).coerceAtLeast(0)
                focusAdapterPosition(rv, targetPos)
                true
            } else {
                // Actually in row 0 — let focus move up to the search bar/header cleanly
                false
            }
        }
        KeyEvent.KEYCODE_DPAD_DOWN -> {
            val currentRow = adapterPos / span
            val lastRow = (itemCount - 1) / span
            if (currentRow < lastRow) {
                val targetPos = (adapterPos + span * rowJump).coerceAtMost(itemCount - 1)
                if (targetPos >= itemCount - span * 3) {
                    onLoadMore?.invoke()
                }
                focusAdapterPosition(rv, targetPos)
                true
            } else {
                // Trigger pagination if at the last loaded row and more pages exist
                onLoadMore?.invoke()
                false
            }
        }
        else -> false
    }
}

private fun handleLinearVerticalDpad(
    rv: RecyclerView,
    adapterPos: Int,
    itemCount: Int,
    keyCode: Int,
    repeatCount: Int,
    onLoadMore: (() -> Unit)?,
): Boolean {
    if (adapterPos == RecyclerView.NO_POSITION || itemCount <= 0) return false
    val step = fastScrollStep(repeatCount)
    return when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> {
            if (adapterPos > 0) {
                focusAdapterPosition(rv, (adapterPos - step).coerceAtLeast(0))
                true
            } else {
                false
            }
        }
        KeyEvent.KEYCODE_DPAD_DOWN -> {
            if (adapterPos < itemCount - 1) {
                if (adapterPos >= itemCount - 6) onLoadMore?.invoke()
                focusAdapterPosition(rv, (adapterPos + step).coerceAtMost(itemCount - 1))
                true
            } else {
                onLoadMore?.invoke()
                false
            }
        }
        else -> false
    }
}

private class RvTagState(
    val hasMore: Boolean,
    val onLoadMore: () -> Unit,
    val onFocusInsideChanged: (Boolean) -> Unit,
    val onRequestNeighborFocus: (() -> Unit)? = null,
)

private fun handleGridHorizontalDpad(
    rv: RecyclerView,
    adapterPos: Int,
    itemCount: Int,
    keyCode: Int,
    onRequestSidebarFocus: (() -> Unit)?,
): Boolean {
    if (adapterPos == RecyclerView.NO_POSITION || itemCount <= 0) return false
    val lm = rv.layoutManager as? GridLayoutManager ?: return false
    val span = lm.spanCount.coerceAtLeast(1)
    val col = adapterPos % span
    val isRtl = rv.layoutDirection == View.LAYOUT_DIRECTION_RTL
    val towardStart = if (isRtl) keyCode == KeyEvent.KEYCODE_DPAD_RIGHT else keyCode == KeyEvent.KEYCODE_DPAD_LEFT
    val towardEnd = if (isRtl) keyCode == KeyEvent.KEYCODE_DPAD_LEFT else keyCode == KeyEvent.KEYCODE_DPAD_RIGHT

    if (towardStart) {
        if (col > 0) {
            focusAdapterPosition(rv, adapterPos - 1)
        } else {
            onRequestSidebarFocus?.invoke()
        }
        return true
    }
    if (towardEnd) {
        if (col < span - 1 && adapterPos + 1 < itemCount) {
            focusAdapterPosition(rv, adapterPos + 1)
        }
        // Always consume at the outer edge so focus never escapes upward to the search bar
        return true
    }
    return false
}

fun focusCategoryItem(rv: RecyclerView?, selectedId: String) {
    val targetRv = rv ?: return
    val ad = targetRv.adapter as? CategoryAdapter ?: return
    if (ad.items.isEmpty()) return
    val idx = ad.items.indexOfFirst { it.id == selectedId }
        .takeIf { it >= 0 }
        ?: ad.items.indexOfFirst { it.id == ad.lastFocusedId }.takeIf { it >= 0 }
        ?: 0
    focusAdapterPosition(targetRv, idx)
}

fun focusGridFirstItem(rv: RecyclerView?) {
    val targetRv = rv ?: return
    val count = targetRv.adapter?.itemCount ?: 0
    if (count <= 0) return
    (targetRv.layoutManager as? GridLayoutManager)?.scrollToPositionWithOffset(0, 0)
    focusAdapterPosition(targetRv, 0)
}

private fun notifyFocusInsideChanged(rv: RecyclerView, callback: ((Boolean) -> Unit)?) {
    if (callback == null) return
    rv.post { callback(rv.hasFocus()) }
}

private fun resolveCategoryIconRes(id: String, name: String): Int {
    if (id == CAT_ALL) return R.drawable.ic_cat_all
    if (id == CAT_FAVORITES) return R.drawable.ic_cat_favorite
    if (id == CAT_RECENT) return R.drawable.ic_cat_recent
    val lower = name.lowercase()
    return when {
        lower.contains("sport") || lower.contains("رياض") || lower.contains("bein") ||
            lower.contains("ssc") || lower.contains("match") || lower.contains("مبار") -> R.drawable.ic_cat_sports
        lower.contains("kid") || lower.contains("child") || lower.contains("anime") ||
            lower.contains("cartoon") || lower.contains("أطفال") || lower.contains("اطفال") ||
            lower.contains("كرتون") || lower.contains("انمي") || lower.contains("أنمي") -> R.drawable.ic_cat_kids
        lower.contains("news") || lower.contains("أخبار") || lower.contains("اخبار") ||
            lower.contains("إخبار") -> R.drawable.ic_cat_news
        lower.contains("movie") || lower.contains("film") || lower.contains("cinema") ||
            lower.contains("افلام") || lower.contains("أفلام") || lower.contains("فيلم") ||
            lower.contains("سينما") -> R.drawable.ic_cat_movie
        lower.contains("live") || lower.contains("tv") || lower.contains("channel") ||
            lower.contains("بث") || lower.contains("قنوات") || lower.contains("مباشر") -> R.drawable.ic_cat_tv
        lower.contains("fav") || lower.contains("مفضل") -> R.drawable.ic_cat_favorite
        else -> R.drawable.ic_cat_folder
    }
}

data class TvCategoryItem(
    val id: String,
    val name: String,
)

data class TvVodTileItem(
    val id: String,
    val title: String,
    val imageUrl: String,
    val rating: String,
    val subtitle: String,
    val isFavorite: Boolean,
    val progressFraction: Float = 0f,
)

// ==================== CATEGORY RECYCLER VIEW ====================

private class CategoryAdapter(
    private val isTv: Boolean,
    private val isHorizontal: Boolean,
    private val onSelect: (String) -> Unit,
    private val onFocused: (String) -> Unit,
    private val onFocusInsideChanged: (Boolean) -> Unit,
    private val onLoadMore: () -> Unit,
    private val onRequestGridFocus: () -> Unit,
) : RecyclerView.Adapter<CategoryAdapter.VH>() {

    init {
        setHasStableIds(true)
    }

    private val idMap = StableIdMap()
    var items: List<TvCategoryItem> = emptyList()
    var selectedId: String = CAT_ALL
    var collapsed: Boolean = false
    var lowEndMode: Boolean = false
    var lastFocusedId: String = ""

    class VH(
        val root: LinearLayout,
        val icon: ImageView,
        val label: TextView,
    ) : RecyclerView.ViewHolder(root)

    override fun getItemId(position: Int): Long = idMap.get(items[position].id)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = ctx.dp(48)
            val hPad = ctx.dp(if (isHorizontal) 14 else 10)
            val vPad = ctx.dp(8)
            setPadding(hPad, vPad, hPad, vPad)
            layoutParams = if (isHorizontal) {
                RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ctx.dp(48),
                ).apply { marginEnd = ctx.dp(8) }
            } else {
                RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ctx.dp(if (isTv) 54 else 48),
                ).apply { bottomMargin = ctx.dp(5) }
            }
        }

        val iconSz = ctx.dp(if (isTv) 22 else 20)
        val icon = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(iconSz, iconSz)
        }

        val label = TextView(ctx).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 16f else 14f)
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f,
            ).apply {
                marginStart = ctx.dp(10)
            }
        }

        root.addView(icon)
        root.addView(label)
        return VH(root, icon, label)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val isSelected = item.id == selectedId
        val ctx = holder.root.context
        val isCompactIconOnly = collapsed && !isHorizontal

        holder.icon.setImageResource(resolveCategoryIconRes(item.id, item.name))
        holder.icon.setColorFilter(
            when {
                isSelected -> COLOR_TEXT_PRIMARY
                else -> COLOR_ICON_IDLE
            }
        )
        holder.icon.contentDescription = item.name

        if (isCompactIconOnly) {
            holder.root.gravity = Gravity.CENTER
            holder.root.setPadding(ctx.dp(4), ctx.dp(8), ctx.dp(4), ctx.dp(8))
            holder.label.visibility = View.GONE
        } else {
            holder.root.gravity = Gravity.CENTER_VERTICAL
            val hPad = ctx.dp(if (isHorizontal) 14 else 12)
            holder.root.setPadding(hPad, ctx.dp(8), hPad, ctx.dp(8))
            holder.label.visibility = View.VISIBLE
            holder.label.text = item.name
            holder.label.setTextColor(if (isSelected) COLOR_TEXT_PRIMARY else COLOR_TEXT_SECONDARY)
            holder.label.setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
            if (isHorizontal) {
                (holder.label.layoutParams as? LinearLayout.LayoutParams)?.apply {
                    width = ViewGroup.LayoutParams.WRAP_CONTENT
                    weight = 0f
                }
            } else {
                (holder.label.layoutParams as? LinearLayout.LayoutParams)?.apply {
                    width = 0
                    weight = 1f
                }
            }
        }

        holder.root.background = makeCardSelector(
            ctx = ctx,
            normalFill = if (isSelected) COLOR_PRIMARY else if (isHorizontal) BG_CARD else Color.TRANSPARENT,
            focusedFill = if (isSelected) COLOR_PRIMARY_FOCUSED else BG_CARD_FOCUSED,
            radiusDp = if (isHorizontal) 22 else 11,
            strokeDp = if (isHorizontal) 1 else 0,
            isTv = isTv,
        )
        applyFocusScale(holder.root, holder.root.hasFocus(), FOCUS_SCALE_CATEGORY, lowEndMode = lowEndMode)

        holder.root.setOnClickListener {
            lastFocusedId = item.id
            onSelect(item.id)
        }

        holder.root.setOnFocusChangeListener { v, hasFocus ->
            applyFocusScale(v, hasFocus, FOCUS_SCALE_CATEGORY, lowEndMode = lowEndMode)
            if (hasFocus) {
                lastFocusedId = item.id
                onFocused(item.id)
                if (!isHorizontal) {
                    holder.icon.setColorFilter(COLOR_TEXT_PRIMARY)
                    holder.label.setTextColor(COLOR_TEXT_PRIMARY)
                }
            } else if (!isSelected) {
                holder.icon.setColorFilter(COLOR_ICON_IDLE)
                holder.label.setTextColor(COLOR_TEXT_SECONDARY)
            }
            (v.parent as? RecyclerView)?.let { rv ->
                notifyFocusInsideChanged(rv, onFocusInsideChanged)
            }
        }

        holder.root.setOnKeyListener { v, keyCode, event ->
            if (!isHorizontal && event.action == KeyEvent.ACTION_DOWN) {
                val rv = v.parent as? RecyclerView ?: return@setOnKeyListener false
                if (handleLinearVerticalDpad(rv, holder.bindingAdapterPosition, items.size, keyCode, event.repeatCount, onLoadMore)) {
                    return@setOnKeyListener true
                }
                val isRtl = rv.layoutDirection == View.LAYOUT_DIRECTION_RTL
                val towardStart = if (isRtl) keyCode == KeyEvent.KEYCODE_DPAD_RIGHT else keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                val towardEnd = if (isRtl) keyCode == KeyEvent.KEYCODE_DPAD_LEFT else keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                if (towardEnd) {
                    onRequestGridFocus()
                    return@setOnKeyListener true
                }
                if (towardStart) {
                    return@setOnKeyListener true
                }
            }
            false
        }
    }
}

@Composable
fun TvCategoryRecyclerView(
    items: List<TvCategoryItem>,
    selectedId: String,
    isTv: Boolean,
    isHorizontal: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    lowEndMode: Boolean = false,
    onFocusInsideChanged: (Boolean) -> Unit = {},
    onRequestGridFocus: (() -> Unit)? = null,
    onViewReady: ((RecyclerView) -> Unit)? = null,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val rv = RecyclerView(ctx).apply {
                clipToPadding = false
                clipChildren = false
                itemAnimator = null // Zero layout animation jitter on weak TV CPUs
                setHasFixedSize(!isHorizontal)
                overScrollMode = View.OVER_SCROLL_NEVER
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                val pad = ctx.dp(if (isHorizontal) 6 else 8)
                setPadding(pad, pad, pad, pad)
                layoutManager = LinearLayoutManager(
                    ctx,
                    if (isHorizontal) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL,
                    false,
                )
                adapter = CategoryAdapter(
                    isTv = isTv,
                    isHorizontal = isHorizontal,
                    onSelect = onSelect,
                    onFocused = {},
                    onFocusInsideChanged = { focused ->
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        st?.onFocusInsideChanged?.invoke(focused)
                    },
                    onLoadMore = {
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        if (st?.hasMore == true) st.onLoadMore()
                    },
                    onRequestGridFocus = {
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        st?.onRequestNeighborFocus?.invoke()
                    },
                ).apply {
                    this.lowEndMode = lowEndMode
                }
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val lm = recyclerView.layoutManager as? LinearLayoutManager ?: return
                    val last = lm.findLastVisibleItemPosition()
                    val total = lm.itemCount
                    val st = recyclerView.getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                    if (st != null && st.hasMore && last >= total - 8 && total > 0) {
                        st.onLoadMore()
                    }
                }
            })
            onViewReady?.invoke(rv)
            rv
        },
        update = { rv ->
            rv.setTag(
                R.id.tv_rv_load_more_tag,
                RvTagState(
                    hasMore = hasMore,
                    onLoadMore = onLoadMore,
                    onFocusInsideChanged = onFocusInsideChanged,
                    onRequestNeighborFocus = onRequestGridFocus,
                ),
            )
            val ad = rv.adapter as CategoryAdapter
            val oldItems = ad.items
            val oldSelected = ad.selectedId
            val oldCollapsed = ad.collapsed
            val selectedChanged = oldSelected != selectedId
            val collapsedChanged = oldCollapsed != collapsed
            val lowEndChanged = ad.lowEndMode != lowEndMode
            ad.selectedId = selectedId
            ad.collapsed = collapsed
            ad.lowEndMode = lowEndMode

            when {
                oldItems == items && !selectedChanged && !collapsedChanged && !lowEndChanged -> Unit
                !selectedChanged && !collapsedChanged && !lowEndChanged &&
                    items.size > oldItems.size &&
                    oldItems.isNotEmpty() &&
                    items.subList(0, oldItems.size) == oldItems -> {
                    ad.items = items
                    ad.notifyItemRangeInserted(oldItems.size, items.size - oldItems.size)
                }
                collapsedChanged || lowEndChanged -> {
                    ad.items = items
                    if (items.isNotEmpty()) ad.notifyItemRangeChanged(0, items.size)
                }
                else -> {
                    val hadFocus = rv.hasFocus()
                    val keepId = ad.lastFocusedId
                    val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                        override fun getOldListSize(): Int = oldItems.size
                        override fun getNewListSize(): Int = items.size
                        override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean =
                            oldItems[oldPos].id == items[newPos].id
                        override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean {
                            val o = oldItems[oldPos]
                            val n = items[newPos]
                            return o == n && (o.id == oldSelected) == (n.id == selectedId)
                        }
                    }, false)
                    ad.items = items
                    diff.dispatchUpdatesTo(ad)
                    if (hadFocus && items.isNotEmpty()) {
                        val restoreIdx = items.indexOfFirst { it.id == keepId }
                            .takeIf { it >= 0 }
                            ?: items.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 }
                            ?: 0
                        rv.post {
                            if (!rv.hasFocus()) focusAdapterPosition(rv, restoreIdx)
                        }
                    }
                }
            }
        },
    )
}

// ==================== LIVE CHANNEL GRID RECYCLER VIEW ====================

private class ChannelGridAdapter(
    private val isTv: Boolean,
    private val onPlay: (LiveChannelEntity) -> Unit,
    private val onToggleFavorite: (LiveChannelEntity) -> Unit,
    private val onLongPress: ((LiveChannelEntity) -> Unit)?,
    private val onFocused: (String) -> Unit,
    private val onFocusInsideChanged: (Boolean) -> Unit,
    private val onLoadMore: () -> Unit,
    private val onRequestSidebarFocus: (() -> Unit)?,
) : RecyclerView.Adapter<ChannelGridAdapter.VH>() {

    init {
        setHasStableIds(true)
    }

    private val idMap = StableIdMap()
    var items: List<LiveChannelEntity> = emptyList()
    var showLogos: Boolean = true
    var lowEndMode: Boolean = false
    var lastCategoryId: String = ""
    var lastFocusedId: String = ""
    var shouldRestoreFocusOnce: Boolean = true

    class VH(
        val root: LinearLayout,
        val logo: ImageView,
        val fallbackLabel: TextView,
        val numBadge: TextView,
        val liveBadge: TextView,
        val title: TextView,
        val favText: TextView,
    ) : RecyclerView.ViewHolder(root)

    override fun getItemId(position: Int): Long = idMap.get(items[position].streamId)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            isLongClickable = true
            val p = ctx.dp(8)
            setPadding(p, p, p, p)
            background = makeCardSelector(
                ctx = ctx,
                normalFill = BG_CARD,
                focusedFill = BG_CARD_FOCUSED,
                radiusDp = 12,
                strokeDp = 1,
                isTv = isTv,
            )
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                val m = ctx.dp(4)
                setMargins(m, m, m, m)
            }
        }

        val mediaFrame = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = ctx.dp(8).toFloat()
                setColor(BG_MEDIA)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ctx.dp(if (isTv) 96 else 78),
            )
        }

        val logo = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ).apply {
                val m = ctx.dp(8)
                setMargins(m, m, m, m)
            }
        }

        val fallbackLabel = TextView(ctx).apply {
            text = "TV"
            setTextColor(COLOR_TEXT_PRIMARY)
            setTypeface(null, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 18f else 15f)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_PRIMARY)
            }
            val sz = ctx.dp(if (isTv) 44 else 38)
            layoutParams = FrameLayout.LayoutParams(sz, sz, Gravity.CENTER)
        }

        val numBadge = TextView(ctx).apply {
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 12f else 10f)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = ctx.dp(5).toFloat()
                setColor(COLOR_BADGE_BG)
            }
            setPadding(ctx.dp(6), ctx.dp(2), ctx.dp(6), ctx.dp(2))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START,
            ).apply {
                val m = ctx.dp(5)
                setMargins(m, m, m, m)
            }
        }

        val liveBadge = TextView(ctx).apply {
            text = ctx.getString(R.string.badge_live)
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 10f else 9f)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = ctx.dp(5).toFloat()
                setColor(COLOR_PRIMARY)
            }
            setPadding(ctx.dp(6), ctx.dp(2), ctx.dp(6), ctx.dp(2))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ).apply {
                val m = ctx.dp(5)
                setMargins(m, m, m, m)
            }
        }

        mediaFrame.addView(fallbackLabel)
        mediaFrame.addView(logo)
        mediaFrame.addView(numBadge)
        mediaFrame.addView(liveBadge)

        val bottomRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = ctx.dp(6) }
        }

        val title = TextView(ctx).apply {
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 16f else 13f)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val favText = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 18f else 15f)
            setPadding(ctx.dp(6), 0, ctx.dp(2), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        bottomRow.addView(title)
        bottomRow.addView(favText)

        root.addView(mediaFrame)
        root.addView(bottomRow)

        return VH(root, logo, fallbackLabel, numBadge, liveBadge, title, favText)
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: VH) {
        holder.logo.dispose()
        holder.logo.setImageDrawable(null)
        applyFocusScale(holder.root, false, FOCUS_SCALE_CARD, lowEndMode = lowEndMode)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ch = items[position]
        applyFocusScale(holder.root, holder.root.hasFocus(), FOCUS_SCALE_CARD, lowEndMode = lowEndMode)
        holder.title.text = ch.name
        holder.numBadge.visibility = if (ch.num > 0) View.VISIBLE else View.GONE
        holder.numBadge.text = "#${ch.num}"
        holder.favText.text = if (ch.isFavorite) "♥" else "♡"
        holder.favText.setTextColor(if (ch.isFavorite) COLOR_PRIMARY else COLOR_TEXT_SECONDARY)

        if (showLogos && ch.streamIcon.isNotBlank()) {
            holder.fallbackLabel.visibility = View.GONE
            holder.logo.visibility = View.VISIBLE
            val (imgW, imgH) = makeImageSize(
                ctx = holder.logo.context,
                widthDp = if (isTv) 150 else 120,
                heightDp = if (isTv) 92 else 74,
                lowEndMode = lowEndMode,
            )
            holder.logo.load(ch.streamIcon) {
                size(imgW, imgH)
                precision(Precision.INEXACT)
                bitmapConfig(Bitmap.Config.RGB_565)
                allowHardware(false)
                crossfade(false)
                memoryCachePolicy(CachePolicy.ENABLED)
                diskCachePolicy(CachePolicy.ENABLED)
                error(android.R.color.transparent)
            }
        } else {
            holder.logo.dispose()
            holder.logo.setImageDrawable(null)
            holder.logo.visibility = View.GONE
            holder.fallbackLabel.visibility = View.VISIBLE
        }

        holder.root.setOnClickListener {
            lastFocusedId = ch.streamId
            onFocused(ch.streamId)
            onPlay(ch)
        }

        holder.root.setOnLongClickListener {
            lastFocusedId = ch.streamId
            onFocused(ch.streamId)
            val lp = onLongPress
            if (lp != null) {
                lp(ch)
            } else {
                val wasFav = ch.isFavorite
                onToggleFavorite(ch)
                val ctx = holder.root.context
                Toast.makeText(
                    ctx,
                    ctx.getString(if (!wasFav) R.string.added_to_favorites else R.string.removed_from_favorites),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            true
        }

        var longPressHandled = false
        holder.root.setOnKeyListener { v, keyCode, event ->
            val rv = v.parent as? RecyclerView
            if (event.action == KeyEvent.ACTION_DOWN && rv != null) {
                if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    return@setOnKeyListener handleGridVerticalDpad(
                        rv = rv,
                        adapterPos = holder.bindingAdapterPosition,
                        itemCount = items.size,
                        keyCode = keyCode,
                        repeatCount = event.repeatCount,
                        onLoadMore = onLoadMore,
                    )
                }
                if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    return@setOnKeyListener handleGridHorizontalDpad(
                        rv = rv,
                        adapterPos = holder.bindingAdapterPosition,
                        itemCount = items.size,
                        keyCode = keyCode,
                        onRequestSidebarFocus = onRequestSidebarFocus,
                    )
                }
            }

            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            longPressHandled = false
                            false
                        } else if (!longPressHandled && event.isLongPress) {
                            longPressHandled = true
                            v.performLongClick()
                            true
                        } else {
                            longPressHandled
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        if (longPressHandled) {
                            longPressHandled = false
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            } else {
                false
            }
        }

        holder.root.setOnFocusChangeListener { v, hasFocus ->
            applyFocusScale(v, hasFocus, FOCUS_SCALE_CARD, lowEndMode = lowEndMode)
            if (hasFocus) {
                lastFocusedId = ch.streamId
                onFocused(ch.streamId)
            }
            (v.parent as? RecyclerView)?.let { rv ->
                notifyFocusInsideChanged(rv, onFocusInsideChanged)
            }
        }

        val shouldFocusThis = shouldRestoreFocusOnce && (
            (lastFocusedId.isNotBlank() && ch.streamId == lastFocusedId) ||
                (lastFocusedId.isBlank() && position == 0)
            )
        if (shouldFocusThis) {
            shouldRestoreFocusOnce = false
            holder.root.post {
                val rv = holder.root.parent as? RecyclerView
                if (rv == null || !rv.hasFocus()) {
                    holder.root.requestFocus()
                }
            }
        }
    }
}

@Composable
fun TvChannelGridRecyclerView(
    channels: List<LiveChannelEntity>,
    spanCount: Int,
    isTv: Boolean,
    showLogos: Boolean,
    selectedCategoryId: String,
    lastFocusedId: String,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onFocused: (String) -> Unit,
    onPlay: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((LiveChannelEntity) -> Unit)? = null,
    lowEndMode: Boolean = false,
    onFocusInsideChanged: (Boolean) -> Unit = {},
    onRequestSidebarFocus: (() -> Unit)? = null,
    onViewReady: ((RecyclerView) -> Unit)? = null,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val rv = RecyclerView(ctx).apply {
                clipToPadding = false
                clipChildren = false
                itemAnimator = null
                setHasFixedSize(false)
                setItemViewCacheSize(if (lowEndMode) 6 else 12)
                overScrollMode = View.OVER_SCROLL_NEVER
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                val pad = ctx.dp(10)
                setPadding(pad, pad, pad, ctx.dp(20))
                layoutManager = GridLayoutManager(ctx, spanCount)
                adapter = ChannelGridAdapter(
                    isTv = isTv,
                    onPlay = onPlay,
                    onToggleFavorite = onToggleFavorite,
                    onLongPress = onLongPress,
                    onFocused = onFocused,
                    onFocusInsideChanged = { focused ->
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        st?.onFocusInsideChanged?.invoke(focused)
                    },
                    onLoadMore = {
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        if (st?.hasMore == true) st.onLoadMore()
                    },
                    onRequestSidebarFocus = {
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        st?.onRequestNeighborFocus?.invoke()
                    },
                ).apply {
                    this.showLogos = showLogos
                    this.lowEndMode = lowEndMode
                    this.lastCategoryId = selectedCategoryId
                    this.lastFocusedId = lastFocusedId
                }
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val lm = recyclerView.layoutManager as? GridLayoutManager ?: return
                    val last = lm.findLastVisibleItemPosition()
                    val total = lm.itemCount
                    val st = recyclerView.getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                    if (st != null && st.hasMore && last >= total - 8 && total > 0) {
                        st.onLoadMore()
                    }
                }
            })
            onViewReady?.invoke(rv)
            rv
        },
        update = { rv ->
            rv.setTag(
                R.id.tv_rv_load_more_tag,
                RvTagState(
                    hasMore = hasMore,
                    onLoadMore = onLoadMore,
                    onFocusInsideChanged = onFocusInsideChanged,
                    onRequestNeighborFocus = onRequestSidebarFocus,
                ),
            )
            val lm = rv.layoutManager as GridLayoutManager
            if (lm.spanCount != spanCount) {
                lm.spanCount = spanCount
            }
            val ad = rv.adapter as ChannelGridAdapter
            val oldItems = ad.items
            val logosChanged = ad.showLogos != showLogos
            val lowEndChanged = ad.lowEndMode != lowEndMode
            val categoryChanged = ad.lastCategoryId != selectedCategoryId
            ad.showLogos = showLogos
            ad.lowEndMode = lowEndMode
            if (lowEndChanged) {
                rv.setItemViewCacheSize(if (lowEndMode) 6 else 12)
            }
            if (categoryChanged) {
                ad.lastCategoryId = selectedCategoryId
                ad.lastFocusedId = ""
                ad.shouldRestoreFocusOnce = true
                lm.scrollToPositionWithOffset(0, 0)
            } else if (lastFocusedId.isNotBlank() && ad.lastFocusedId.isBlank()) {
                ad.lastFocusedId = lastFocusedId
            }

            when {
                oldItems == channels && !logosChanged && !lowEndChanged && !categoryChanged -> Unit
                !logosChanged && !lowEndChanged && !categoryChanged &&
                    channels.size > oldItems.size &&
                    oldItems.isNotEmpty() &&
                    channels.subList(0, oldItems.size) == oldItems -> {
                    ad.items = channels
                    ad.notifyItemRangeInserted(oldItems.size, channels.size - oldItems.size)
                }
                logosChanged || lowEndChanged -> {
                    ad.items = channels
                    if (channels.isNotEmpty()) ad.notifyItemRangeChanged(0, channels.size)
                }
                else -> {
                    val wasEmpty = oldItems.isEmpty()
                    val firstChanged = oldItems.isNotEmpty() && channels.isNotEmpty() && oldItems.first().streamId != channels.first().streamId
                    if (categoryChanged || (wasEmpty && channels.isNotEmpty() && !rv.hasFocus()) || (firstChanged && channels.isNotEmpty() && !rv.hasFocus())) {
                        ad.shouldRestoreFocusOnce = true
                        if (categoryChanged || (firstChanged && channels.none { it.streamId == ad.lastFocusedId })) {
                            ad.lastFocusedId = ""
                        }
                    }
                    val hadFocus = rv.hasFocus()
                    val keepId = ad.lastFocusedId
                    val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                        override fun getOldListSize(): Int = oldItems.size
                        override fun getNewListSize(): Int = channels.size
                        override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean =
                            oldItems[oldPos].streamId == channels[newPos].streamId &&
                                oldItems[oldPos].accountId == channels[newPos].accountId
                        override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean =
                            oldItems[oldPos] == channels[newPos]
                    }, false)
                    ad.items = channels
                    diff.dispatchUpdatesTo(ad)
                    if (categoryChanged && channels.isNotEmpty()) {
                        lm.scrollToPositionWithOffset(0, 0)
                        rv.post { focusAdapterPosition(rv, 0) }
                    } else if (hadFocus && channels.isNotEmpty()) {
                        val restoreIdx = channels.indexOfFirst { it.streamId == keepId }
                            .takeIf { it >= 0 } ?: 0
                        rv.post {
                            if (!rv.hasFocus()) focusAdapterPosition(rv, restoreIdx)
                        }
                    }
                }
            }
        },
    )
}

// ==================== VOD POSTER GRID RECYCLER VIEW ====================

private class VodGridAdapter(
    private val isTv: Boolean,
    private val onClick: (TvVodTileItem) -> Unit,
    private val onToggleFavorite: (TvVodTileItem) -> Unit,
    private val onLongPress: ((TvVodTileItem) -> Unit)?,
    private val onFocused: (String) -> Unit,
    private val onFocusInsideChanged: (Boolean) -> Unit,
    private val onLoadMore: () -> Unit,
    private val onRequestSidebarFocus: (() -> Unit)?,
) : RecyclerView.Adapter<VodGridAdapter.VH>() {

    init {
        setHasStableIds(true)
    }

    private val idMap = StableIdMap()
    var items: List<TvVodTileItem> = emptyList()
    var showLogos: Boolean = true
    var lowEndMode: Boolean = false
    var lastCategoryId: String = ""
    var lastFocusedId: String = ""
    var shouldRestoreFocusOnce: Boolean = true

    class VH(
        val root: LinearLayout,
        val poster: ImageView,
        val fallbackLabel: TextView,
        val ratingBadge: TextView,
        val favBadge: TextView,
        val title: TextView,
        val subtitle: TextView,
    ) : RecyclerView.ViewHolder(root)

    override fun getItemId(position: Int): Long = idMap.get(items[position].id)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            isLongClickable = true
            val inset = ctx.dp(3)
            setPadding(inset, inset, inset, inset)
            background = makeCardSelector(
                ctx = ctx,
                normalFill = BG_CARD,
                focusedFill = BG_CARD_FOCUSED,
                radiusDp = 13,
                strokeDp = 1,
                isTv = isTv,
            )
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                val m = ctx.dp(4)
                setMargins(m, m, m, m)
            }
        }

        val mediaFrame = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(
                    ctx.dp(10).toFloat(), ctx.dp(10).toFloat(),
                    ctx.dp(10).toFloat(), ctx.dp(10).toFloat(),
                    0f, 0f, 0f, 0f,
                )
                setColor(BG_MEDIA)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ctx.dp(if (isTv) 172 else 148),
            )
        }

        val poster = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        val fallbackLabel = TextView(ctx).apply {
            text = "▶"
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 28f else 22f)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            )
        }

        val ratingBadge = TextView(ctx).apply {
            setTextColor(COLOR_AMBER)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 12f else 10f)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = ctx.dp(5).toFloat()
                setColor(COLOR_BADGE_BG)
            }
            setPadding(ctx.dp(6), ctx.dp(2), ctx.dp(6), ctx.dp(2))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START,
            ).apply {
                val m = ctx.dp(6)
                setMargins(m, m, m, m)
            }
        }

        val favBadge = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 16f else 14f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = ctx.dp(6).toFloat()
                setColor(COLOR_BADGE_BG)
            }
            setPadding(ctx.dp(6), ctx.dp(2), ctx.dp(6), ctx.dp(2))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ).apply {
                val m = ctx.dp(6)
                setMargins(m, m, m, m)
            }
        }

        mediaFrame.addView(fallbackLabel)
        mediaFrame.addView(poster)
        mediaFrame.addView(ratingBadge)
        mediaFrame.addView(favBadge)

        val textBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val p = ctx.dp(7)
            setPadding(p, p, p, p)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val title = TextView(ctx).apply {
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 15f else 13f)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val subtitle = TextView(ctx).apply {
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 12f else 10f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        textBox.addView(title)
        textBox.addView(subtitle)

        root.addView(mediaFrame)
        root.addView(textBox)

        return VH(root, poster, fallbackLabel, ratingBadge, favBadge, title, subtitle)
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: VH) {
        holder.poster.dispose()
        holder.poster.setImageDrawable(null)
        applyFocusScale(holder.root, false, FOCUS_SCALE_CARD, lowEndMode = lowEndMode)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        applyFocusScale(holder.root, holder.root.hasFocus(), FOCUS_SCALE_CARD, lowEndMode = lowEndMode)
        holder.title.text = item.title
        if (item.subtitle.isNotBlank()) {
            holder.subtitle.visibility = View.VISIBLE
            holder.subtitle.text = item.subtitle
        } else {
            holder.subtitle.visibility = View.GONE
        }

        val cleanRating = item.rating.trim()
        if (cleanRating.isNotEmpty() && cleanRating != "0" && cleanRating != "0.0") {
            holder.ratingBadge.visibility = View.VISIBLE
            holder.ratingBadge.text = "★ ${cleanRating.take(4)}"
        } else {
            holder.ratingBadge.visibility = View.GONE
        }

        holder.favBadge.text = if (item.isFavorite) "♥" else "♡"
        holder.favBadge.setTextColor(if (item.isFavorite) COLOR_PRIMARY else COLOR_TEXT_PRIMARY)

        if (showLogos && item.imageUrl.isNotBlank()) {
            holder.fallbackLabel.visibility = View.GONE
            holder.poster.visibility = View.VISIBLE
            val (imgW, imgH) = makeImageSize(
                ctx = holder.poster.context,
                widthDp = if (isTv) 150 else 130,
                heightDp = if (isTv) 172 else 148,
                lowEndMode = lowEndMode,
            )
            holder.poster.load(item.imageUrl) {
                size(imgW, imgH)
                precision(Precision.INEXACT)
                bitmapConfig(Bitmap.Config.RGB_565)
                allowHardware(false)
                crossfade(false)
                memoryCachePolicy(CachePolicy.ENABLED)
                diskCachePolicy(CachePolicy.ENABLED)
                error(android.R.color.transparent)
            }
        } else {
            holder.poster.dispose()
            holder.poster.setImageDrawable(null)
            holder.poster.visibility = View.GONE
            holder.fallbackLabel.visibility = View.VISIBLE
        }

        holder.root.setOnClickListener {
            lastFocusedId = item.id
            onFocused(item.id)
            onClick(item)
        }
        holder.root.setOnLongClickListener {
            lastFocusedId = item.id
            onFocused(item.id)
            val lp = onLongPress
            if (lp != null) {
                lp(item)
            } else {
                val wasFav = item.isFavorite
                onToggleFavorite(item)
                val ctx = holder.root.context
                Toast.makeText(
                    ctx,
                    ctx.getString(if (!wasFav) R.string.added_to_favorites else R.string.removed_from_favorites),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            true
        }

        var longPressHandled = false
        holder.root.setOnKeyListener { v, keyCode, event ->
            val rv = v.parent as? RecyclerView
            if (event.action == KeyEvent.ACTION_DOWN && rv != null) {
                if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    return@setOnKeyListener handleGridVerticalDpad(
                        rv = rv,
                        adapterPos = holder.bindingAdapterPosition,
                        itemCount = items.size,
                        keyCode = keyCode,
                        repeatCount = event.repeatCount,
                        onLoadMore = onLoadMore,
                    )
                }
                if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    return@setOnKeyListener handleGridHorizontalDpad(
                        rv = rv,
                        adapterPos = holder.bindingAdapterPosition,
                        itemCount = items.size,
                        keyCode = keyCode,
                        onRequestSidebarFocus = onRequestSidebarFocus,
                    )
                }
            }

            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            longPressHandled = false
                            false
                        } else if (!longPressHandled && event.isLongPress) {
                            longPressHandled = true
                            v.performLongClick()
                            true
                        } else {
                            longPressHandled
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        if (longPressHandled) {
                            longPressHandled = false
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            } else {
                false
            }
        }

        holder.root.setOnFocusChangeListener { v, hasFocus ->
            applyFocusScale(v, hasFocus, FOCUS_SCALE_CARD, lowEndMode = lowEndMode)
            if (hasFocus) {
                lastFocusedId = item.id
                onFocused(item.id)
            }
            (v.parent as? RecyclerView)?.let { rv ->
                notifyFocusInsideChanged(rv, onFocusInsideChanged)
            }
        }

        val shouldFocusThis = shouldRestoreFocusOnce && (
            (lastFocusedId.isNotBlank() && item.id == lastFocusedId) ||
                (lastFocusedId.isBlank() && position == 0)
            )
        if (shouldFocusThis) {
            shouldRestoreFocusOnce = false
            holder.root.post {
                val rv = holder.root.parent as? RecyclerView
                if (rv == null || !rv.hasFocus()) {
                    holder.root.requestFocus()
                }
            }
        }
    }
}

@Composable
fun TvVodGridRecyclerView(
    items: List<TvVodTileItem>,
    spanCount: Int,
    isTv: Boolean,
    showLogos: Boolean,
    selectedCategoryId: String,
    lastFocusedId: String,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onFocused: (String) -> Unit,
    onClick: (TvVodTileItem) -> Unit,
    onToggleFavorite: (TvVodTileItem) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((TvVodTileItem) -> Unit)? = null,
    lowEndMode: Boolean = false,
    onFocusInsideChanged: (Boolean) -> Unit = {},
    onRequestSidebarFocus: (() -> Unit)? = null,
    onViewReady: ((RecyclerView) -> Unit)? = null,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val rv = RecyclerView(ctx).apply {
                clipToPadding = false
                clipChildren = false
                itemAnimator = null
                setHasFixedSize(false)
                setItemViewCacheSize(if (lowEndMode) 6 else 14)
                overScrollMode = View.OVER_SCROLL_NEVER
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                val pad = ctx.dp(10)
                setPadding(pad, pad, pad, ctx.dp(20))
                layoutManager = GridLayoutManager(ctx, spanCount)
                adapter = VodGridAdapter(
                    isTv = isTv,
                    onClick = onClick,
                    onToggleFavorite = onToggleFavorite,
                    onLongPress = onLongPress,
                    onFocused = onFocused,
                    onFocusInsideChanged = { focused ->
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        st?.onFocusInsideChanged?.invoke(focused)
                    },
                    onLoadMore = {
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        if (st?.hasMore == true) st.onLoadMore()
                    },
                    onRequestSidebarFocus = {
                        val st = getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                        st?.onRequestNeighborFocus?.invoke()
                    },
                ).apply {
                    this.showLogos = showLogos
                    this.lowEndMode = lowEndMode
                    this.lastCategoryId = selectedCategoryId
                    this.lastFocusedId = lastFocusedId
                }
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val lm = recyclerView.layoutManager as? GridLayoutManager ?: return
                    val last = lm.findLastVisibleItemPosition()
                    val total = lm.itemCount
                    val st = recyclerView.getTag(R.id.tv_rv_load_more_tag) as? RvTagState
                    if (st != null && st.hasMore && last >= total - 8 && total > 0) {
                        st.onLoadMore()
                    }
                }
            })
            onViewReady?.invoke(rv)
            rv
        },
        update = { rv ->
            rv.setTag(
                R.id.tv_rv_load_more_tag,
                RvTagState(
                    hasMore = hasMore,
                    onLoadMore = onLoadMore,
                    onFocusInsideChanged = onFocusInsideChanged,
                    onRequestNeighborFocus = onRequestSidebarFocus,
                ),
            )
            val lm = rv.layoutManager as GridLayoutManager
            if (lm.spanCount != spanCount) {
                lm.spanCount = spanCount
            }
            val ad = rv.adapter as VodGridAdapter
            val oldItems = ad.items
            val logosChanged = ad.showLogos != showLogos
            val lowEndChanged = ad.lowEndMode != lowEndMode
            val categoryChanged = ad.lastCategoryId != selectedCategoryId
            ad.showLogos = showLogos
            ad.lowEndMode = lowEndMode
            if (lowEndChanged) {
                rv.setItemViewCacheSize(if (lowEndMode) 6 else 14)
            }
            if (categoryChanged) {
                ad.lastCategoryId = selectedCategoryId
                ad.lastFocusedId = ""
                ad.shouldRestoreFocusOnce = true
                lm.scrollToPositionWithOffset(0, 0)
            } else if (lastFocusedId.isNotBlank() && ad.lastFocusedId.isBlank()) {
                ad.lastFocusedId = lastFocusedId
            }

            when {
                oldItems == items && !logosChanged && !lowEndChanged && !categoryChanged -> Unit
                !logosChanged && !lowEndChanged && !categoryChanged &&
                    items.size > oldItems.size &&
                    oldItems.isNotEmpty() &&
                    items.subList(0, oldItems.size) == oldItems -> {
                    ad.items = items
                    ad.notifyItemRangeInserted(oldItems.size, items.size - oldItems.size)
                }
                logosChanged || lowEndChanged -> {
                    ad.items = items
                    if (items.isNotEmpty()) ad.notifyItemRangeChanged(0, items.size)
                }
                else -> {
                    val wasEmpty = oldItems.isEmpty()
                    val firstChanged = oldItems.isNotEmpty() && items.isNotEmpty() && oldItems.first().id != items.first().id
                    if (categoryChanged || (wasEmpty || firstChanged) && items.isNotEmpty() && !rv.hasFocus()) {
                        ad.shouldRestoreFocusOnce = true
                        if (categoryChanged || (firstChanged && items.none { it.id == ad.lastFocusedId })) {
                            ad.lastFocusedId = ""
                        }
                    }
                    val hadFocus = rv.hasFocus()
                    val keepId = ad.lastFocusedId
                    val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                        override fun getOldListSize(): Int = oldItems.size
                        override fun getNewListSize(): Int = items.size
                        override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean =
                            oldItems[oldPos].id == items[newPos].id
                        override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean =
                            oldItems[oldPos] == items[newPos]
                    }, false)
                    ad.items = items
                    diff.dispatchUpdatesTo(ad)
                    if (categoryChanged && items.isNotEmpty()) {
                        lm.scrollToPositionWithOffset(0, 0)
                        rv.post { focusAdapterPosition(rv, 0) }
                    } else if (hadFocus && items.isNotEmpty()) {
                        val restoreIdx = items.indexOfFirst { it.id == keepId }
                            .takeIf { it >= 0 } ?: 0
                        rv.post {
                            if (!rv.hasFocus()) focusAdapterPosition(rv, restoreIdx)
                        }
                    }
                }
            }
        },
    )
}
