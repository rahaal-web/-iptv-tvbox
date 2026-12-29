package com.example.ui.main

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.MediaPlaceholderBottom
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseLive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.remoteFocus

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosterCard(
    title: String,
    posterUrl: String,
    rating: String,
    isFavorite: Boolean,
    tag: String,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    subtitle: String? = null,
    progressFraction: Float? = null,
    showLogos: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lowEndMode = com.example.ui.theme.LocalLowEndMode.current
    var focused by remember { mutableStateOf(false) }
    val posterShape = RoundedCornerShape(14.dp)

    val imageRequest = remember(posterUrl, showLogos, lowEndMode) {
        if (showLogos && posterUrl.isNotBlank()) {
            val dm = context.resources.displayMetrics
            val scale = if (lowEndMode) 0.72f else 1.0f
            val w = (132f * dm.density * scale).toInt().coerceIn(72, if (lowEndMode) 144 else 220)
            val h = (140f * dm.density * scale).toInt().coerceIn(72, if (lowEndMode) 160 else 240)
            ImageRequest.Builder(context)
                .data(posterUrl)
                .size(w, h)
                .precision(Precision.INEXACT)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .allowHardware(false)
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        } else null
    }

    Surface(
        modifier = modifier
            .testTag(tag)
            .onFocusChanged { focused = it.hasFocus }
            .remoteFocus(
                focused = focused,
                shape = posterShape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = BorderSubtle,
            )
            .clip(posterShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onToggleFavorite != null) {
                    {
                        val wasFav = isFavorite
                        onToggleFavorite()
                        Toast.makeText(
                            context,
                            context.getString(
                                if (!wasFav) R.string.added_to_favorites else R.string.removed_from_favorites
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } else null,
            ),
        color = if (focused) CardSurfaceHigh else CardSurface,
        shape = posterShape,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .background(MediaPlaceholderBottom),
                contentAlignment = Alignment.Center,
            ) {
                if (imageRequest != null) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = title,
                        tint = TextMuted,
                        modifier = Modifier.size(36.dp),
                    )
                }

                val cleanRating = rating.trim()
                if (cleanRating.isNotEmpty() && cleanRating != "0" && cleanRating != "0.0") {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        color = PureBlack.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = cleanRating.take(4),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = PureWhite,
                            )
                        }
                    }
                }

                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(PureBlack.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.toggle_favorite),
                                tint = if (isFavorite) RoseLive else PureWhite,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                if (progressFraction != null && progressFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.BottomCenter)
                            .background(PureBlack.copy(alpha = 0.6f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction.coerceIn(0.03f, 1f))
                                .height(4.dp)
                                .background(ElectricPurple)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun PosterSkeletonCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
        color = CardSurface,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .background(CardSurfaceHigh)
            )
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth(0.75f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CardSurfaceHigh)
            )
        }
    }
}
