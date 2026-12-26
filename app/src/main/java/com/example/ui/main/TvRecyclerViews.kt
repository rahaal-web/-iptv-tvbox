package com.example.ui.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import coil.load
import coil.size.Precision
import com.example.R
import com.example.data.local.LiveChannelEntity

private const val BG_CARD = 0xFF17171F.toInt()
private const val BG_CARD_HIGH = 0xFF232330.toInt()
private const val BG_MEDIA = 0xFF111118.toInt()
private const val BORDER_SUBTLE = 0xFF2A2A36.toInt()
private const val BORDER_FOCUSED = 0xFFFFFFFF.toInt()
private const val COLOR_PRIMARY = 0xFFE50914.toInt()
private const val COLOR_TEXT_PRIMARY = 0xFFFFFFFF.toInt()
private const val COLOR_TEXT_SECONDARY = 0xFFA1A1AA.toInt()
private const val COLOR_AMBER = 0xFFF59E0B.toInt()
private const val COLOR_BADGE_BG = 0xB8000000.toInt()

private fun Context.dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

private fun makeCardSelector(
    ctx: Context,
    normalFill: Int,
    focusedFill: Int,
    radiusDp: Int,
    strokeDp: Int = 1,
    focusStrokeDp: Int = 3,
): StateListDrawable {
    val radius = ctx.dp(radiusDp).toFloat()
    val focused = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(focusedFill)
        setStroke(ctx.dp(focusStrokeDp), BORDER_FOCUSED)
    }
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
) : RecyclerView.Adapter<CategoryAdapter.VH>() {

    var items: List<TvCategoryItem> = emptyList()
    var selectedId: String = CAT_ALL
    var lastFocusedId: String = ""
    var pendingRestoreFocus: Boolean = false

    class VH(val view: TextView) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val tv = TextView(ctx).apply {
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL or if (isHorizontal) Gravity.CENTER_HORIZONTAL else Gravity.START
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isTv) 17f else 14f)
            minHeight = ctx.dp(48)
            val hPad = ctx.dp(if (isHorizontal) 16 else 12)
            val vPad = ctx.dp(10)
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
                ).apply { bottomMargin = ctx.dp(6) }
            }
        }
        return VH(tv)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val isSelected = item.id == selectedId
        val tv = holder.view
        tv.text = item.name
        tv.setTextColor(if (isSelected) COLOR_TEXT_PRIMARY else COLOR_TEXT_SECONDARY)
        tv.setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
        tv.background = makeCardSelector(
            ctx = tv.context,
            normalFill = if (isSelected) COLOR_PRIMARY else if (isHorizontal) BG_CARD_HIGH else Color.TRANSPARENT,
            focusedFill = if (isSelected) COLOR_PRIMARY else BG_CARD_HIGH,
            radiusDp = if (isHorizontal) 22 else 10,
            strokeDp = if (isHorizontal) 1 else 0,
            focusStrokeDp = if (isTv) 4 else 3,
        )
        tv.setOnClickListener {
            lastFocusedId = item.id
            onSelect(item.id)
        }
        tv.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                lastFocusedId = item.id
                onFocused(item.id)
            }
        }
        if (pendingRestoreFocus && (item.id == lastFocusedId || (lastFocusedId.isBlank() && isSelected))) {
            pendingRestoreFocus = false
            tv.post { tv.requestFocus() }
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
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val rv = RecyclerView(ctx).apply {
                clipToPadding = false
                itemAnimator = null // Zero animations for weak TV CPUs
                setHasFixedSize(!isHorizontal)
                overScrollMode = View.OVER_SCROLL_NEVER
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                val pad = ctx.dp(if (isHorizontal) 4 else 8)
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
                )
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val lm = recyclerView.layoutManager as? LinearLayoutManager ?: return
                    val last = lm.findLastVisibleItemPosition()
                    val total = lm.itemCount
                    val tagState = recyclerView.getTag(R.id.tv_rv_load_more_tag) as? Pair<Boolean, () -> Unit>
                    if (tagState != null && tagState.first && last >= total - 8 && total > 0) {
                        tagState.second()
                    }
                }
            })
            rv
        },
        update = { rv ->
            rv.setTag(R.id.tv_rv_load_more_tag, hasMore to onLoadMore)
            val ad = rv.adapter as CategoryAdapter
            val changed = ad.items != items || ad.selectedId != selectedId
            ad.items = items
            ad.selectedId = selectedId
            if (changed) {
                ad.notifyDataSetChanged()
            }
        },
    )
}

// ==================== LIVE CHANNEL GRID RECYCLER VIEW ====================

private class ChannelGridAdapter(
    private val isTv: Boolean,
    private val onPlay: (LiveChannelEntity) -> Unit,
    private val onToggleFavorite: (LiveChannelEntity) -> Unit,
    private val onFocused: (String) -> Unit,
) : RecyclerView.Adapter<ChannelGridAdapter.VH>() {

    var items: List<LiveChannelEntity> = emptyList()
    var showLogos: Boolean = true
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
                focusedFill = BG_CARD_HIGH,
                radiusDp = 12,
                strokeDp = 1,
                focusStrokeDp = if (isTv) 4 else 3,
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
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ).apply {
                val m = ctx.dp(8)
                setMargins(m, m, m, m)
            }
            layoutParams = lp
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
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ch = items[position]
        holder.title.text = ch.name
        holder.numBadge.visibility = if (ch.num > 0) View.VISIBLE else View.GONE
        holder.numBadge.text = "#${ch.num}"
        holder.favText.text = if (ch.isFavorite) "♥" else "♡"
        holder.favText.setTextColor(if (ch.isFavorite) COLOR_PRIMARY else COLOR_TEXT_SECONDARY)

        if (showLogos && ch.streamIcon.isNotBlank()) {
            holder.fallbackLabel.visibility = View.GONE
            holder.logo.visibility = View.VISIBLE
            holder.logo.load(ch.streamIcon) {
                size(160, 100)
                precision(Precision.INEXACT)
                bitmapConfig(Bitmap.Config.RGB_565)
                allowHardware(false)
                crossfade(false)
                error(android.R.color.transparent)
            }
        } else {
            holder.logo.dispose()
            holder.logo.setImageDrawable(null)
            holder.logo.visibility = View.GONE
            holder.fallbackLabel.visibility = View.VISIBLE
        }

        // OK plays the channel
        holder.root.setOnClickListener {
            lastFocusedId = ch.streamId
            onFocused(ch.streamId)
            onPlay(ch)
        }

        // Long-press OK toggles favorite with Toast feedback
        val handleFavoriteToggle = {
            val wasFav = ch.isFavorite
            onToggleFavorite(ch)
            val ctx = holder.root.context
            Toast.makeText(
                ctx,
                ctx.getString(if (!wasFav) R.string.added_to_favorites else R.string.removed_from_favorites),
                Toast.LENGTH_SHORT,
            ).show()
            true
        }
        holder.root.setOnLongClickListener { handleFavoriteToggle() }

        // Ensure remote DPAD_CENTER / ENTER long-press fires exactly once without also triggering click on release
        var longPressHandled = false
        holder.root.setOnKeyListener { v, keyCode, event ->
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

        holder.root.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                lastFocusedId = ch.streamId
                onFocused(ch.streamId)
            }
        }

        if (shouldRestoreFocusOnce && lastFocusedId.isNotBlank() && ch.streamId == lastFocusedId) {
            shouldRestoreFocusOnce = false
            holder.root.post { holder.root.requestFocus() }
        }
    }
}

@Composable
fun TvChannelGridRecyclerView(
    channels: List<LiveChannelEntity>,
    spanCount: Int,
    isTv: Boolean,
    showLogos: Boolean,
    lastFocusedId: String,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onFocused: (String) -> Unit,
    onPlay: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val rv = RecyclerView(ctx).apply {
                clipToPadding = false
                itemAnimator = null // Zero animations for weak TV CPUs
                setHasFixedSize(false)
                setItemViewCacheSize(12)
                overScrollMode = View.OVER_SCROLL_NEVER
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                val pad = ctx.dp(4)
                setPadding(pad, pad, pad, ctx.dp(16))
                layoutManager = GridLayoutManager(ctx, spanCount)
                adapter = ChannelGridAdapter(
                    isTv = isTv,
                    onPlay = onPlay,
                    onToggleFavorite = onToggleFavorite,
                    onFocused = onFocused,
                ).apply {
                    this.showLogos = showLogos
                    this.lastFocusedId = lastFocusedId
                }
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val lm = recyclerView.layoutManager as? GridLayoutManager ?: return
                    val last = lm.findLastVisibleItemPosition()
                    val total = lm.itemCount
                    val tagState = recyclerView.getTag(R.id.tv_rv_load_more_tag) as? Pair<Boolean, () -> Unit>
                    if (tagState != null && tagState.first && last >= total - 8 && total > 0) {
                        tagState.second()
                    }
                }
            })
            rv
        },
        update = { rv ->
            rv.setTag(R.id.tv_rv_load_more_tag, hasMore to onLoadMore)
            val lm = rv.layoutManager as GridLayoutManager
            if (lm.spanCount != spanCount) {
                lm.spanCount = spanCount
            }
            val ad = rv.adapter as ChannelGridAdapter
            val needsUpdate = ad.items != channels || ad.showLogos != showLogos
            ad.items = channels
            ad.showLogos = showLogos
            if (lastFocusedId.isNotBlank() && ad.lastFocusedId.isBlank()) {
                ad.lastFocusedId = lastFocusedId
            }
            if (needsUpdate) {
                ad.notifyDataSetChanged()
            }
        },
    )
}

// ==================== VOD POSTER GRID RECYCLER VIEW ====================

private class VodGridAdapter(
    private val isTv: Boolean,
    private val onClick: (TvVodTileItem) -> Unit,
    private val onToggleFavorite: (TvVodTileItem) -> Unit,
    private val onFocused: (String) -> Unit,
) : RecyclerView.Adapter<VodGridAdapter.VH>() {

    var items: List<TvVodTileItem> = emptyList()
    var showLogos: Boolean = true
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

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            isFocusable = true
            isFocusableInTouchMode = false
            isClickable = true
            isLongClickable = true
            background = makeCardSelector(
                ctx = ctx,
                normalFill = BG_CARD,
                focusedFill = BG_CARD_HIGH,
                radiusDp = 12,
                strokeDp = 1,
                focusStrokeDp = if (isTv) 4 else 3,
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
                    ctx.dp(12).toFloat(), ctx.dp(12).toFloat(),
                    ctx.dp(12).toFloat(), ctx.dp(12).toFloat(),
                    0f, 0f, 0f, 0f,
                )
                setColor(BG_MEDIA)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ctx.dp(if (isTv) 170 else 148),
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
            val p = ctx.dp(8)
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
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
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
            holder.poster.load(item.imageUrl) {
                size(180, 220)
                precision(Precision.INEXACT)
                bitmapConfig(Bitmap.Config.RGB_565)
                allowHardware(false)
                crossfade(false)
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
            val wasFav = item.isFavorite
            onToggleFavorite(item)
            val ctx = holder.root.context
            Toast.makeText(
                ctx,
                ctx.getString(if (!wasFav) R.string.added_to_favorites else R.string.removed_from_favorites),
                Toast.LENGTH_SHORT,
            ).show()
            true
        }
        var longPressHandled = false
        holder.root.setOnKeyListener { v, keyCode, event ->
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
        holder.root.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                lastFocusedId = item.id
                onFocused(item.id)
            }
        }
        if (shouldRestoreFocusOnce && lastFocusedId.isNotBlank() && item.id == lastFocusedId) {
            shouldRestoreFocusOnce = false
            holder.root.post { holder.root.requestFocus() }
        }
    }
}

@Composable
fun TvVodGridRecyclerView(
    items: List<TvVodTileItem>,
    spanCount: Int,
    isTv: Boolean,
    showLogos: Boolean,
    lastFocusedId: String,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onFocused: (String) -> Unit,
    onClick: (TvVodTileItem) -> Unit,
    onToggleFavorite: (TvVodTileItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val rv = RecyclerView(ctx).apply {
                clipToPadding = false
                itemAnimator = null
                setHasFixedSize(false)
                setItemViewCacheSize(12)
                overScrollMode = View.OVER_SCROLL_NEVER
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                val pad = ctx.dp(4)
                setPadding(pad, pad, pad, ctx.dp(16))
                layoutManager = GridLayoutManager(ctx, spanCount)
                adapter = VodGridAdapter(
                    isTv = isTv,
                    onClick = onClick,
                    onToggleFavorite = onToggleFavorite,
                    onFocused = onFocused,
                ).apply {
                    this.showLogos = showLogos
                    this.lastFocusedId = lastFocusedId
                }
            }
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val lm = recyclerView.layoutManager as? GridLayoutManager ?: return
                    val last = lm.findLastVisibleItemPosition()
                    val total = lm.itemCount
                    val tagState = recyclerView.getTag(R.id.tv_rv_load_more_tag) as? Pair<Boolean, () -> Unit>
                    if (tagState != null && tagState.first && last >= total - 8 && total > 0) {
                        tagState.second()
                    }
                }
            })
            rv
        },
        update = { rv ->
            rv.setTag(R.id.tv_rv_load_more_tag, hasMore to onLoadMore)
            val lm = rv.layoutManager as GridLayoutManager
            if (lm.spanCount != spanCount) {
                lm.spanCount = spanCount
            }
            val ad = rv.adapter as VodGridAdapter
            val needsUpdate = ad.items != items || ad.showLogos != showLogos
            ad.items = items
            ad.showLogos = showLogos
            if (lastFocusedId.isNotBlank() && ad.lastFocusedId.isBlank()) {
                ad.lastFocusedId = lastFocusedId
            }
            if (needsUpdate) {
                ad.notifyDataSetChanged()
            }
        },
    )
}
