package com.rzlabs.pricehub.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

// M3 Expressive Neutral Canvas & Elevated Card Surfaces
val LightCanvasBg = Color(0xFFF1F4F9)
val LightElevatedCard = Color(0xFFFFFFFF)
val WarmCanvasBg = Color(0xFFF6F2EA)
val WarmElevatedCard = Color(0xFFFFFDF9)
val MinimalCanvasBg = Color(0xFFF7F8FA)
val MinimalElevatedCard = Color(0xFFFFFFFF)

val DarkCanvasBg = Color(0xFF0C1017)
val DarkElevatedCard = Color(0xFF161C27)
val DarkSurfaceHigh = Color(0xFF1F2736)

// Legacy aliases kept for compatibility
val DaylightBgTop = LightCanvasBg
val DaylightBgBottom = Color(0xFFE7EDF6)
val WarmDaylightBg = WarmCanvasBg
val PureWhiteBg = MinimalCanvasBg
val LightCardSurface = LightElevatedCard
val LightCardBorder = Color(0xFFD6DFEC)
val LightSheetBg = Color(0xFFFFFFFF)

val TextDarkPrimary = Color(0xFF0F172A)
val TextDarkSecondary = Color(0xFF475569)
val TextDarkMuted = Color(0xFF64748B)

// Dark Theme Palette
val DeepSpaceBg = DarkCanvasBg
val MidnightIndigo = DarkElevatedCard
val TextPrimaryLight = Color(0xFFF1F5F9)
val TextSecondaryLight = Color(0xFFCBD5E1)
val TextMutedLight = Color(0xFF94A3B8)

// Semantic Accents (Crisp, readable on light & dark)
val OceanBlue = Color(0xFF0284C7)
val RoyalIndigo = Color(0xFF4F46E5)
val EmeraldGreen = Color(0xFF059669)
val VioletOrchid = Color(0xFF7C3AED)
val SunsetCoral = Color(0xFFE11D48)
val AmberGold = Color(0xFFD97706)

// Vivid Liquid Glass Aurora Orb Colors
val AuroraSky = Color(0xFF38BDF8)
val AuroraViolet = Color(0xFFA855F7)
val AuroraMint = Color(0xFF10B981)
val AuroraAmber = Color(0xFFF59E0B)
val AuroraRose = Color(0xFFF43F5E)

private val BrandAccentPalette = listOf(
    Color(0xFF0284C7), // Sky Blue
    Color(0xFF4F46E5), // Indigo
    Color(0xFF059669), // Emerald
    Color(0xFF7C3AED), // Violet
    Color(0xFFE11D48), // Rose
    Color(0xFFD97706), // Amber
    Color(0xFF0D9488), // Teal
    Color(0xFF2563EB), // Royal Blue
    Color(0xFF9333EA), // Purple
    Color(0xFFEA580C)  // Orange
)

/**
 * Returns a clean, vibrant accent color for brand/category badges and cards.
 */
fun accentColorForGroup(groupName: String): Color {
  return when (groupName.trim().lowercase()) {
    "gdl" -> Color(0xFF0284C7)
    "itel" -> Color(0xFFE11D48)
    "nokia" -> Color(0xFF2563EB)
    "symphony" -> Color(0xFF7C3AED)
    "5star" -> Color(0xFFD97706)
    "samsung" -> Color(0xFF1D4ED8)
    "lava" -> Color(0xFFEA580C)
    "revo" -> Color(0xFF059669)
    "chargers" -> Color(0xFF059669)
    "cables" -> Color(0xFF0284C7)
    "batteries" -> Color(0xFFD97706)
    "storage" -> Color(0xFF7C3AED)
    "audio" -> Color(0xFFE11D48)
    "miscellaneous" -> Color(0xFF0D9488)
    else -> {
      val idx = abs(groupName.trim().lowercase().hashCode()) % BrandAccentPalette.size
      BrandAccentPalette[idx]
    }
  }
}
