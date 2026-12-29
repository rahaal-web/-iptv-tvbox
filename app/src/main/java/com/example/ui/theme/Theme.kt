package com.example.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import java.util.Locale

val LocalIsTv = compositionLocalOf { false }
val LocalLowEndMode = compositionLocalOf { false }
val LocalAccentColor = compositionLocalOf { ElectricPurple }
val LocalAccentSoft = compositionLocalOf { SoftOrchid }
val LocalAccentDeep = compositionLocalOf { NeonMagenta }
val LocalThemeMode = compositionLocalOf { com.example.core.preferences.ThemeMode.DARK }

private fun buildRahaalColorScheme(
    themeMode: com.example.core.preferences.ThemeMode,
    accent: com.example.core.preferences.AccentColorPreset,
) = if (themeMode == com.example.core.preferences.ThemeMode.AMOLED) {
    darkColorScheme(
        primary = Color(accent.primaryHex),
        onPrimary = TextPrimary,
        primaryContainer = Color(accent.containerHex),
        onPrimaryContainer = Color(accent.softHex),
        secondary = Color(accent.deepHex),
        onSecondary = TextPrimary,
        secondaryContainer = Color(0xFF1A1A22),
        onSecondaryContainer = Color(accent.softHex),
        tertiary = IndigoAccent,
        onTertiary = TextPrimary,
        background = PureBlack,
        onBackground = TextPrimary,
        surface = Color(0xFF060608),
        onSurface = TextPrimary,
        surfaceVariant = Color(0xFF0E0E13),
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = PureBlack,
        surfaceContainerLow = Color(0xFF060608),
        surfaceContainer = Color(0xFF0E0E13),
        surfaceContainerHigh = Color(0xFF16161E),
        surfaceContainerHighest = Color(0xFF1F1F29),
        outline = Color(0xFF23232E),
        outlineVariant = Color(0xFF1A1A23),
        error = ErrorCoral,
        onError = TextPrimary,
    )
} else {
    darkColorScheme(
        primary = Color(accent.primaryHex),
        onPrimary = TextPrimary,
        primaryContainer = Color(accent.containerHex),
        onPrimaryContainer = Color(accent.softHex),
        secondary = Color(accent.deepHex),
        onSecondary = TextPrimary,
        secondaryContainer = CardSurfaceHighest,
        onSecondaryContainer = Color(accent.softHex),
        tertiary = IndigoAccent,
        onTertiary = TextPrimary,
        background = VoidBackground,
        onBackground = TextPrimary,
        surface = DeepSurface,
        onSurface = TextPrimary,
        surfaceVariant = CardSurface,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = VoidBackground,
        surfaceContainerLow = DeepSurface,
        surfaceContainer = CardSurface,
        surfaceContainerHigh = CardSurfaceHigh,
        surfaceContainerHighest = CardSurfaceHighest,
        outline = BorderSubtle,
        outlineVariant = ColorBorderVariant,
        error = ErrorCoral,
        onError = TextPrimary,
    )
}

private val RahaalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

/**
 * Crisp solid fixed remote focus frame (zero blur, zero pulsing, zero heavy shadows).
 * Immediately visible on dim TV screens and ultra-lightweight on 1–2 GB RAM TV boxes.
 */
@Composable
fun Modifier.remoteFocus(
    focused: Boolean,
    shape: Shape,
    unfocusedBorderWidth: Dp = 0.dp,
    unfocusedBorderColor: Color = Color.Transparent,
    scaleWhenFocused: Float = 1.0f,
): Modifier {
    val isTv = LocalIsTv.current
    val lowEndMode = LocalLowEndMode.current
    val borderWidth = if (isTv && !lowEndMode) 2.5.dp else 2.dp
    return this
        .zIndex(if (focused) 4f else 0f)
        .then(
            if (focused) {
                Modifier
                    .border(width = borderWidth, color = BorderFocused, shape = shape)
                    .then(
                        if (lowEndMode) {
                            Modifier
                        } else {
                            Modifier.drawWithContent {
                                drawContent()
                                val outline = shape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    color = FocusSurfaceTint,
                                )
                            }
                        }
                    )
            } else if (unfocusedBorderWidth > 0.dp) {
                Modifier.border(width = unfocusedBorderWidth, color = unfocusedBorderColor, shape = shape)
            } else {
                Modifier
            }
        )
}

@Composable
fun RahaalTvTheme(
    languageCode: String = "en",
    isTv: Boolean = false,
    lowEndMode: Boolean = false,
    themeMode: com.example.core.preferences.ThemeMode = com.example.core.preferences.ThemeMode.DARK,
    accentColor: com.example.core.preferences.AccentColorPreset = com.example.core.preferences.AccentColorPreset.CRIMSON,
    fontScalePreset: com.example.core.preferences.FontScalePreset = com.example.core.preferences.FontScalePreset.NORMAL,
    content: @Composable () -> Unit,
) {
    val isArabic = languageCode == "ar"
    val locale = remember(languageCode) { Locale.forLanguageTag(languageCode) }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current

    val localizedContext = remember(baseContext, locale) {
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        val wrapped = baseContext.createConfigurationContext(config)
        object : ContextWrapper(wrapped) {
            override fun getSystemService(name: String): Any? =
                baseContext.getSystemService(name)
        }
    }

    val localizedConfig = remember(baseConfig, locale) {
        Configuration(baseConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }

    val colorScheme = remember(themeMode, accentColor) {
        buildRahaalColorScheme(themeMode, accentColor)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection,
        LocalIsTv provides isTv,
        LocalLowEndMode provides lowEndMode,
        LocalAccentColor provides Color(accentColor.primaryHex),
        LocalAccentSoft provides Color(accentColor.softHex),
        LocalAccentDeep provides Color(accentColor.deepHex),
        LocalThemeMode provides themeMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isArabic, isTv, fontScalePreset.multiplier),
            shapes = RahaalShapes,
            content = content,
        )
    }
}

fun Context.findActivity(): android.app.Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
