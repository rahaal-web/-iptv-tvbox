package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Rahaal Tv Cinematic Dark Crimson Palette (single source of truth for all app colors)
val VoidBackground = Color(0xFF0B0B0F)       // Main background
val DeepSurface = Color(0xFF101016)          // Sidebar / bottom bar / subtle elevated layer
val CardSurface = Color(0xFF17171F)          // Cards
val CardSurfaceHigh = Color(0xFF1F1F2A)      // Slightly elevated cards / chips / inputs
val CardSurfaceHighest = Color(0xFF282836)   // Highest neutral surface
val InputSurface = Color(0xFF121218)         // Text fields & segmented control tracks
val BorderSubtle = Color(0xFF2A2A36)         // Default hairline border
val ColorBorderVariant = Color(0xFF22222D)   // M3 outlineVariant
val BorderFocused = Color(0x66FFFFFF)        // Remote focus: delicate luminous white rim (no red border)
val FocusRingOuter = Color(0x22FFFFFF)       // Remote focus: soft outer light glow
val FocusSurfaceTint = Color(0x1EFFFFFF)     // Remote focus: gentle bright surface illumination
val FocusInnerHighlight = Color(0x38FFFFFF)  // Remote focus: subtle inner sheen
val FocusGlow = Color(0x28FFFFFF)            // Remote focus: soft ambient illumination

// Brand Primary & Accents
val ElectricPurple = Color(0xFFE50914)       // Primary (buttons, active tab, progress bar)
val PurpleGlow = Color(0xFFFF2E3B)           // Bright primary highlight
val PurpleContainer = Color(0xFF3A0E12)      // Subtle crimson container
val NeonMagenta = Color(0xFFB20710)          // Deep crimson gradient companion
val SoftOrchid = Color(0xFFFF6B73)           // Soft crimson tint for labels/badges on dark
val IndigoAccent = Color(0xFF272733)         // Neutral slate-charcoal accent for secondary section cards
val AmberGold = Color(0xFFF59E0B)            // Ratings & warning status
val EmeraldLive = Color(0xFF22C55E)          // Active status
val RoseLive = Color(0xFFE50914)             // Live badge & favorites heart
val ErrorCoral = Color(0xFFFF4D4F)           // Error state text/borders

// Text Tokens
val TextPrimary = Color(0xFFFFFFFF)          // Main text
val TextSecondary = Color(0xFFA1A1AA)        // Secondary text
val TextMuted = Color(0xFF71717A)            // Muted helper text

// Scrims, Overlays & Media Surfaces (so screens never hardcode Color.Black / Color.White / hex)
val PureBlack = Color(0xFF000000)
val PureWhite = Color(0xFFFFFFFF)
val LogoScreenDark = Color(0xFF0B0B0F)
val LogoAccentDot = Color(0xFFFF6B73)
val MediaPlaceholderTop = Color(0xFF22222E)
val MediaPlaceholderBottom = Color(0xFF121219)

// Hero & Featured Card Gradient Stops
val HeroGradientStart = Color(0xFF2B0B10)
val HeroGradientMid = Color(0xFF171218)
val HeroGradientEnd = Color(0xFF0B0B0F)
val SectionLiveEnd = Color(0xFF8F060E)
val SectionMoviesStart = Color(0xFF2A2A38)
val SectionMoviesEnd = Color(0xFF14141C)
val SectionSeriesStart = Color(0xFF3A1A1E)
val SectionSeriesEnd = Color(0xFF17171F)
val SectionFavStart = Color(0xFFB20710)
val SectionFavEnd = Color(0xFF52080D)
