package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LogoAccentDot
import com.example.ui.theme.LogoScreenDark
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.RoseLive
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBackground
import com.example.ui.theme.remoteFocus

/**
 * Flat solid background (zero gradients / zero overdraw) tuned for weak Android TV GPUs.
 */
@Composable
fun RahaalAtmosphereBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        content()
    }
}

@Composable
fun RahaalBrandLogo(
    modifier: Modifier = Modifier,
    iconSize: Dp = 44.dp,
    showWordmark: Boolean = true,
    compactHorizontal: Boolean = false,
) {
    val accentPrimary = MaterialTheme.colorScheme.primary
    val accentSecondary = MaterialTheme.colorScheme.onPrimaryContainer
    val bgColor = MaterialTheme.colorScheme.background
    val logoIcon = @Composable {
        Canvas(modifier = Modifier.size(iconSize)) {
            val w = size.width
            val h = size.height

            drawLine(
                color = PureWhite,
                start = Offset(w * 0.30f, h * 0.08f),
                end = Offset(w * 0.50f, h * 0.27f),
                strokeWidth = w * 0.075f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = PureWhite,
                start = Offset(w * 0.70f, h * 0.08f),
                end = Offset(w * 0.50f, h * 0.27f),
                strokeWidth = w * 0.075f,
                cap = StrokeCap.Round,
            )

            drawRoundRect(
                color = accentPrimary,
                topLeft = Offset(w * 0.06f, h * 0.26f),
                size = Size(w * 0.88f, h * 0.66f),
                cornerRadius = CornerRadius(w * 0.17f, w * 0.17f),
            )

            drawRoundRect(
                color = bgColor,
                topLeft = Offset(w * 0.15f, h * 0.36f),
                size = Size(w * 0.58f, h * 0.46f),
                cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            )

            val playPath = Path().apply {
                moveTo(w * 0.37f, h * 0.47f)
                lineTo(w * 0.58f, h * 0.59f)
                lineTo(w * 0.37f, h * 0.71f)
                close()
            }
            drawPath(playPath, color = PureWhite)

            drawCircle(
                color = PureWhite,
                radius = w * 0.042f,
                center = Offset(w * 0.83f, h * 0.49f),
            )
            drawCircle(
                color = accentSecondary,
                radius = w * 0.042f,
                center = Offset(w * 0.83f, h * 0.66f),
            )
        }
    }

    val wordmark = @Composable {
        val brandText = buildAnnotatedString {
            withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                append(stringResource(R.string.brand_rahaal))
                append(" ")
            }
            withStyle(SpanStyle(color = accentPrimary, fontWeight = FontWeight.ExtraBold)) {
                append(stringResource(R.string.brand_tv))
            }
        }
        Text(
            text = brandText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = if (compactHorizontal) 19.sp else 24.sp,
                letterSpacing = (-0.5).sp,
            ),
            maxLines = 1,
        )
    }

    if (compactHorizontal) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            logoIcon()
            if (showWordmark) wordmark()
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            logoIcon()
            if (showWordmark) wordmark()
        }
    }
}

@Composable
fun LanguageToggleChip(
    currentLanguage: String,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextLang = if (currentLanguage == "ar") "en" else "ar"
    val label = if (currentLanguage == "ar") "EN" else "العربية"
    var isFocused by remember { mutableStateOf(false) }

    val pillShape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .testTag("language_toggle_button")
            .onFocusChanged { isFocused = it.hasFocus }
            .height(48.dp)
            .remoteFocus(
                focused = isFocused,
                shape = pillShape,
                unfocusedBorderWidth = 1.dp,
                unfocusedBorderColor = BorderSubtle,
            )
            .clip(pillShape)
            .clickable { onToggle(nextLang) },
        color = CardSurfaceHigh,
        shape = pillShape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = stringResource(R.string.settings_language),
                tint = PurpleGlow,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )
        }
    }
}

@Composable
fun AccountStatusPill(
    status: String,
    isExpired: Boolean,
    modifier: Modifier = Modifier,
) {
    val effectiveStatus = if (isExpired) "Expired" else status
    val (color, labelRes) = when {
        effectiveStatus.equals("Active", ignoreCase = true) -> EmeraldLive to R.string.status_active
        effectiveStatus.equals("Expired", ignoreCase = true) -> ErrorCoral to R.string.status_expired
        effectiveStatus.equals("Banned", ignoreCase = true) -> ErrorCoral to R.string.status_banned
        effectiveStatus.equals("Disabled", ignoreCase = true) -> AmberGold to R.string.status_disabled
        else -> AmberGold to R.string.status_unknown
    }
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(color, CircleShape)
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color,
            )
        }
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = RoseLive,
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(PureWhite, CircleShape)
            )
            Text(
                text = stringResource(R.string.badge_live),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                ),
                color = PureWhite,
            )
        }
    }
}
