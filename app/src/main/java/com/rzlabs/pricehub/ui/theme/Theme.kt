package com.rzlabs.pricehub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.rzlabs.pricehub.model.AccentPreset
import com.rzlabs.pricehub.model.AppThemeStyle
import com.rzlabs.pricehub.model.UiDesignStyle

@Immutable
data class ExpressiveTokens(
    val surfaceContainerLowest: Color = LightElevatedCard,
    val surfaceContainerLow: Color = Color(0xFFF8FAFD),
    val surfaceContainer: Color = LightCanvasBg,
    val surfaceContainerHigh: Color = Color(0xFFE6ECF5),
    val surfaceContainerHighest: Color = Color(0xFFD8E2F0),
    val glassFillTop: Color = Color(0x9EFFFFFF),
    val glassFillBottom: Color = Color(0x66FFFFFF),
    val glassBorderTop: Color = Color(0xF2FFFFFF),
    val glassBorderBottom: Color = Color(0x40FFFFFF),
    val glassHighlight: Color = Color(0xA6FFFFFF),
    val glassShadow: Color = Color(0x1C0F172A),
    val auroraPrimary: Color = AuroraSky,
    val auroraSecondary: Color = AuroraViolet,
    val auroraTertiary: Color = AuroraMint
)

val LocalUiDesignStyle = staticCompositionLocalOf { UiDesignStyle.M3_EXPRESSIVE }
val LocalExpressiveTokens = staticCompositionLocalOf { ExpressiveTokens() }

@Composable
fun PrismPriceHubTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.LIGHT_FROST,
    accentPreset: AccentPreset = AccentPreset.OCEAN_BLUE,
    designStyle: UiDesignStyle = UiDesignStyle.M3_EXPRESSIVE,
    content: @Composable () -> Unit
) {
  val isDark = themeStyle == AppThemeStyle.DARK_FROST
  val primaryAccent = Color(if (isDark) accentPreset.darkHex else accentPreset.hex)

  val (auroraSecondary, auroraTertiary) = when (accentPreset) {
    AccentPreset.OCEAN_BLUE -> AuroraViolet to AuroraMint
    AccentPreset.ROYAL_INDIGO -> AuroraSky to AuroraRose
    AccentPreset.EMERALD_MINT -> AuroraSky to AuroraAmber
    AccentPreset.VIOLET_ORCHID -> AuroraRose to AuroraSky
    AccentPreset.SUNSET_CORAL -> AuroraAmber to AuroraViolet
  }

  val tokens = if (isDark) {
    ExpressiveTokens(
        surfaceContainerLowest = DarkElevatedCard,
        surfaceContainerLow = lerp(DarkElevatedCard, DarkSurfaceHigh, 0.35f),
        surfaceContainer = DarkCanvasBg,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = lerp(DarkSurfaceHigh, primaryAccent, 0.14f),
        glassFillTop = Color.White.copy(alpha = 0.17f),
        glassFillBottom = Color.White.copy(alpha = 0.08f),
        glassBorderTop = Color.White.copy(alpha = 0.38f),
        glassBorderBottom = Color.White.copy(alpha = 0.09f),
        glassHighlight = Color.White.copy(alpha = 0.24f),
        glassShadow = Color.Black.copy(alpha = 0.42f),
        auroraPrimary = primaryAccent,
        auroraSecondary = auroraSecondary,
        auroraTertiary = auroraTertiary
    )
  } else {
    val canvasBg = when (themeStyle) {
      AppThemeStyle.WARM_DAYLIGHT -> WarmCanvasBg
      AppThemeStyle.PURE_LIGHT -> MinimalCanvasBg
      else -> LightCanvasBg
    }
    val cardBg = when (themeStyle) {
      AppThemeStyle.WARM_DAYLIGHT -> WarmElevatedCard
      AppThemeStyle.PURE_LIGHT -> MinimalElevatedCard
      else -> LightElevatedCard
    }
    val highSurface = when (themeStyle) {
      AppThemeStyle.WARM_DAYLIGHT -> Color(0xFFEDE6DA)
      AppThemeStyle.PURE_LIGHT -> Color(0xFFEBEEF3)
      else -> lerp(Color(0xFFE6ECF5), primaryAccent, 0.06f)
    }
    ExpressiveTokens(
        surfaceContainerLowest = cardBg,
        surfaceContainerLow = lerp(cardBg, canvasBg, 0.45f),
        surfaceContainer = canvasBg,
        surfaceContainerHigh = highSurface,
        surfaceContainerHighest = lerp(highSurface, primaryAccent, 0.10f),
        glassFillTop = Color.White.copy(alpha = 0.62f),
        glassFillBottom = Color.White.copy(alpha = 0.40f),
        glassBorderTop = Color.White.copy(alpha = 0.95f),
        glassBorderBottom = Color.White.copy(alpha = 0.25f),
        glassHighlight = Color.White.copy(alpha = 0.78f),
        glassShadow = primaryAccent.copy(alpha = 0.14f),
        auroraPrimary = primaryAccent,
        auroraSecondary = auroraSecondary,
        auroraTertiary = auroraTertiary
    )
  }

  val colorScheme = if (isDark) {
    darkColorScheme(
        primary = primaryAccent,
        onPrimary = Color(0xFF061A28),
        primaryContainer = lerp(DarkElevatedCard, primaryAccent, 0.34f),
        onPrimaryContainer = lerp(primaryAccent, Color.White, 0.72f),
        secondary = AuroraViolet,
        onSecondary = Color(0xFF1A0B2E),
        secondaryContainer = lerp(DarkElevatedCard, AuroraViolet, 0.30f),
        onSecondaryContainer = Color(0xFFF3E8FF),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF042117),
        background = DarkCanvasBg,
        onBackground = TextPrimaryLight,
        surface = tokens.surfaceContainerLowest,
        onSurface = TextPrimaryLight,
        surfaceVariant = tokens.surfaceContainerHigh,
        onSurfaceVariant = TextSecondaryLight,
        outline = Color(0xFF384457),
        outlineVariant = Color(0xFF242E3E),
        error = Color(0xFFFB7185)
    )
  } else {
    lightColorScheme(
        primary = primaryAccent,
        onPrimary = Color.White,
        primaryContainer = lerp(Color.White, primaryAccent, 0.16f),
        onPrimaryContainer = lerp(primaryAccent, TextDarkPrimary, 0.36f),
        secondary = VioletOrchid,
        onSecondary = Color.White,
        secondaryContainer = lerp(Color.White, VioletOrchid, 0.15f),
        onSecondaryContainer = lerp(VioletOrchid, TextDarkPrimary, 0.36f),
        tertiary = EmeraldGreen,
        onTertiary = Color.White,
        background = tokens.surfaceContainer,
        onBackground = TextDarkPrimary,
        surface = tokens.surfaceContainerLowest,
        onSurface = TextDarkPrimary,
        surfaceVariant = tokens.surfaceContainerHigh,
        onSurfaceVariant = TextDarkSecondary,
        outline = LightCardBorder,
        outlineVariant = Color(0xFFE2E8F0),
        error = SunsetCoral
    )
  }

  CompositionLocalProvider(
      LocalUiDesignStyle provides designStyle,
      LocalExpressiveTokens provides tokens
  ) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
  }
}
