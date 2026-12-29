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

private val RahaalDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextPrimary,
    primaryContainer = PurpleContainer,
    onPrimaryContainer = SoftOrchid,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = CardSurfaceHighest,
    onSecondaryContainer = SoftOrchid,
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

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection,
        LocalIsTv provides isTv,
        LocalLowEndMode provides lowEndMode,
    ) {
        MaterialTheme(
            colorScheme = RahaalDarkColorScheme,
            typography = buildAppTypography(isArabic, isTv),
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
