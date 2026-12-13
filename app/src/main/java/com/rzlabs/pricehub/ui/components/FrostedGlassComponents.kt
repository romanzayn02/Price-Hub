package com.rzlabs.pricehub.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzlabs.pricehub.model.AppThemeStyle
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.ProductType
import com.rzlabs.pricehub.model.UiDesignStyle
import com.rzlabs.pricehub.ui.theme.LocalExpressiveTokens
import com.rzlabs.pricehub.ui.theme.LocalUiDesignStyle
import com.rzlabs.pricehub.ui.theme.OceanBlue
import com.rzlabs.pricehub.ui.theme.SpaceGroteskFamily
import com.rzlabs.pricehub.ui.theme.accentColorForGroup
import java.util.Locale

private fun formatIntegerPrice(value: Int): String = String.format(Locale.US, "%,d", value)

@Composable
fun AnimatedPrismBackground(
    themeStyle: AppThemeStyle = AppThemeStyle.LIGHT_FROST,
    showColorBlobs: Boolean = true,
    primaryAccent: Color = OceanBlue,
    designStyle: UiDesignStyle = LocalUiDesignStyle.current,
    modifier: Modifier = Modifier
) {
  val tokens = LocalExpressiveTokens.current
  val isDark = themeStyle == AppThemeStyle.DARK_FROST
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val shouldShowWash = showColorBlobs && themeStyle != AppThemeStyle.PURE_LIGHT
  val shouldAnimateBlobs = isLiquidGlass && shouldShowWash

  val drift1: Float
  val drift2: Float
  if (shouldAnimateBlobs) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_glass_aurora")
    drift1 = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift1"
    ).value
    drift2 = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift2"
    ).value
  } else {
    drift1 = 0f
    drift2 = 1f
  }

  val bgColors = remember(themeStyle, isLiquidGlass, tokens) {
    if (isLiquidGlass) {
      listOf(
          lerp(tokens.surfaceContainer, tokens.auroraPrimary, if (isDark) 0.14f else 0.08f),
          tokens.surfaceContainer,
          lerp(tokens.surfaceContainer, tokens.auroraSecondary, if (isDark) 0.12f else 0.07f)
      )
    } else {
      listOf(tokens.surfaceContainer, tokens.surfaceContainer)
    }
  }

  Box(
      modifier = modifier
          .fillMaxSize()
          .background(brush = Brush.verticalGradient(colors = bgColors))
  ) {
    if (shouldShowWash) {
      if (isLiquidGlass) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          Modifier.blur(56.dp, BlurredEdgeTreatment.Unbounded)
        } else {
          Modifier
        }
        Canvas(modifier = Modifier.fillMaxSize().then(blurModifier)) {
          val w = size.width
          val h = size.height
          val primaryAlpha = if (isDark) 0.44f else 0.36f
          val secondaryAlpha = if (isDark) 0.40f else 0.32f
          val tertiaryAlpha = if (isDark) 0.36f else 0.28f

          val c1 = Offset(w * (0.14f + 0.24f * drift1), h * (0.11f + 0.09f * drift2))
          drawCircle(
              brush = Brush.radialGradient(
                  colors = listOf(tokens.auroraPrimary.copy(alpha = primaryAlpha), Color.Transparent),
                  center = c1,
                  radius = w * 0.64f
              ),
              center = c1,
              radius = w * 0.64f
          )

          val c2 = Offset(w * (0.86f - 0.20f * drift2), h * (0.44f + 0.12f * drift1))
          drawCircle(
              brush = Brush.radialGradient(
                  colors = listOf(tokens.auroraSecondary.copy(alpha = secondaryAlpha), Color.Transparent),
                  center = c2,
                  radius = w * 0.60f
              ),
              center = c2,
              radius = w * 0.60f
          )

          val c3 = Offset(w * (0.24f + 0.26f * drift2), h * (0.86f - 0.10f * drift1))
          drawCircle(
              brush = Brush.radialGradient(
                  colors = listOf(tokens.auroraTertiary.copy(alpha = tertiaryAlpha), Color.Transparent),
                  center = c3,
                  radius = w * 0.56f
              ),
              center = c3,
              radius = w * 0.56f
          )
        }
      } else {
        // M3 Expressive: calm static tonal top wash with zero ongoing animation ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
          val washAlpha = if (isDark) 0.14f else 0.07f
          val center = Offset(size.width * 0.5f, 0f)
          drawCircle(
              brush = Brush.radialGradient(
                  colors = listOf(primaryAccent.copy(alpha = washAlpha), Color.Transparent),
                  center = center,
                  radius = size.width * 0.90f
              ),
              center = center,
              radius = size.width * 0.90f
          )
        }
      }
    }
  }
}

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = OceanBlue,
    cornerRadius: Dp = 20.dp,
    isDark: Boolean = false,
    designStyle: UiDesignStyle = LocalUiDesignStyle.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by animateFloatAsState(
      targetValue = when {
        isPressed && onClick != null && isLiquidGlass -> 0.975f
        isPressed && onClick != null -> 0.985f
        else -> 1f
      },
      animationSpec = spring(
          dampingRatio = if (isLiquidGlass) 0.56f else 0.62f,
          stiffness = if (isLiquidGlass) 340f else 420f
      ),
      label = "card_press_scale"
  )

  val morphedCorner by animateDpAsState(
      targetValue = if (!isLiquidGlass && isPressed && onClick != null) {
        (cornerRadius - 7.dp).coerceAtLeast(10.dp)
      } else {
        cornerRadius
      },
      animationSpec = spring(
          dampingRatio = 0.58f,
          stiffness = Spring.StiffnessMedium
      ),
      label = "m3e_corner_morph"
  )

  val shape: Shape = RoundedCornerShape(morphedCorner)

  val fillBrush = remember(accentColor, isDark, isLiquidGlass, tokens) {
    if (isLiquidGlass) {
      Brush.verticalGradient(
          colors = listOf(
              tokens.glassFillTop,
              lerp(tokens.glassFillBottom, accentColor, if (isDark) 0.12f else 0.06f)
          )
      )
    } else {
      val surface = tokens.surfaceContainerLowest
      Brush.verticalGradient(colors = listOf(surface, surface))
    }
  }

  val outlineVariant = MaterialTheme.colorScheme.outlineVariant
  val borderModifier = if (isLiquidGlass) {
    val borderBrush = remember(tokens, accentColor, isDark) {
      Brush.linearGradient(
          colors = listOf(
              tokens.glassBorderTop,
              accentColor.copy(alpha = if (isDark) 0.34f else 0.24f),
              tokens.glassBorderBottom
          )
      )
    }
    Modifier.border(width = 1.25.dp, brush = borderBrush, shape = shape)
  } else if (isDark) {
    Modifier.border(width = 0.5.dp, color = outlineVariant.copy(alpha = 0.65f), shape = shape)
  } else {
    Modifier
  }

  val clickModifier = if (onClick != null) {
    Modifier.clickable(
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        onClick = onClick
    )
  } else {
    Modifier
  }

  val sheenModifier = if (isLiquidGlass) {
    Modifier.drawWithContent {
      drawContent()
      drawRect(
          brush = Brush.verticalGradient(
              colors = listOf(
                  tokens.glassHighlight.copy(alpha = if (isDark) 0.20f else 0.52f),
                  Color.Transparent
              ),
              startY = 0f,
              endY = size.height * 0.28f
          ),
          size = Size(size.width, size.height * 0.28f)
      )
    }
  } else {
    Modifier
  }

  val elevation = when {
    isLiquidGlass -> if (isDark) 6.dp else 5.dp
    else -> if (isDark) 0.dp else 2.dp
  }

  Box(
      modifier = modifier
          .scale(scale)
          .shadow(
              elevation = elevation,
              shape = shape,
              ambientColor = if (isLiquidGlass) tokens.glassShadow else Color.Black.copy(alpha = 0.06f),
              spotColor = if (isLiquidGlass) accentColor.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)
          )
          .clip(shape)
          .background(brush = fillBrush, shape = shape)
          .then(sheenModifier)
          .then(borderModifier)
          .then(clickModifier),
      content = content
  )
}

/**
 * Adaptive Brand (for Phones) or Category (for Accessories) card shown on the Home page.
 */
@Composable
fun BrandOrCategoryGlassCard(
    groupName: String,
    itemCount: Int,
    productType: ProductType,
    cornerRadius: Dp,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val accent = remember(groupName) { accentColorForGroup(groupName) }
  val icon = remember(groupName, productType) { iconForGroup(groupName, productType) }

  val countLabel = "$itemCount ${
    if (productType == ProductType.PHONE) {
      if (itemCount == 1) "model" else "models"
    } else {
      if (itemCount == 1) "item" else "items"
    }
  }"

  FrostedGlassCard(
      modifier = modifier
          .fillMaxWidth()
          .testTag("group_card_${groupName.lowercase()}"),
      accentColor = accent,
      cornerRadius = cornerRadius,
      isDark = isDark,
      designStyle = designStyle,
      onClick = onClick
  ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f)
      ) {
        if (isLiquidGlass) {
          Box(
              modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(
                      Brush.linearGradient(
                          colors = listOf(
                              accent.copy(alpha = if (isDark) 0.28f else 0.18f),
                              accent.copy(alpha = if (isDark) 0.10f else 0.06f)
                          )
                      )
                  )
                  .border(
                      width = 1.dp,
                      brush = Brush.linearGradient(
                          colors = listOf(tokens.glassBorderTop, accent.copy(alpha = 0.35f))
                      ),
                      shape = CircleShape
                  ),
              contentAlignment = Alignment.Center
          ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
          }
        } else {
          Box(
              modifier = Modifier
                  .size(46.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(accent.copy(alpha = if (isDark) 0.20f else 0.12f)),
              contentAlignment = Alignment.Center
          ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
              text = groupName,
              style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(4.dp))
          if (isLiquidGlass) {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
          } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                  text = countLabel,
                  style = MaterialTheme.typography.labelMedium.copy(
                      color = accent,
                      fontWeight = FontWeight.SemiBold
                  ),
                  maxLines = 1,
                  softWrap = false
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Box(
          modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(
                  if (isLiquidGlass) tokens.glassFillTop.copy(alpha = if (isDark) 0.18f else 0.65f)
                  else accent.copy(alpha = if (isDark) 0.16f else 0.08f)
              ),
          contentAlignment = Alignment.Center
      ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open $groupName",
            tint = accent.copy(alpha = 0.90f),
            modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

/**
 * Adaptive product price card showing model/name and selling price.
 */
@Composable
fun CleanProductPriceCard(
    product: ProductEntity,
    currencySymbol: String,
    showGroupSubtitle: Boolean,
    cornerRadius: Dp,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val accent = remember(product.groupName) { accentColorForGroup(product.groupName) }

  FrostedGlassCard(
      modifier = modifier
          .fillMaxWidth()
          .testTag("product_card_${product.id}"),
      accentColor = accent,
      cornerRadius = cornerRadius,
      isDark = isDark,
      designStyle = designStyle,
      onClick = onClick
  ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f)
      ) {
        if (isLiquidGlass) {
          Box(
              modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(
                      Brush.radialGradient(
                          colors = listOf(accent, accent.copy(alpha = 0.45f))
                      )
                  )
          )
        } else {
          Box(
              modifier = Modifier
                  .width(4.dp)
                  .height(30.dp)
                  .clip(RoundedCornerShape(50))
                  .background(accent)
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
              text = product.title,
              style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 16.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface
              ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
          )
          if (showGroupSubtitle) {
            Text(
                text = product.groupName,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = accent,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      if (isLiquidGlass) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            tokens.glassFillTop.copy(alpha = if (isDark) 0.20f else 0.78f),
                            accent.copy(alpha = if (isDark) 0.20f else 0.10f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(tokens.glassBorderTop, accent.copy(alpha = 0.35f))
                    ),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
              text = "$currencySymbol${formatIntegerPrice(product.sellingPrice)}",
              style = MaterialTheme.typography.headlineMedium.copy(
                  fontFamily = SpaceGroteskFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 18.sp,
                  color = accent
              ),
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.testTag("selling_price_${product.id}")
          )
        }
      } else {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
              text = "$currencySymbol${formatIntegerPrice(product.sellingPrice)}",
              style = MaterialTheme.typography.headlineMedium.copy(
                  fontFamily = SpaceGroteskFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 19.sp,
                  color = accent
              ),
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.testTag("selling_price_${product.id}")
          )
        }
      }
    }
  }
}

private fun iconForGroup(groupName: String, productType: ProductType): ImageVector {
  if (productType == ProductType.PHONE) return Icons.Default.Smartphone
  return when (groupName.trim().lowercase()) {
    "chargers" -> Icons.Default.Power
    "cables" -> Icons.Default.Cable
    "batteries" -> Icons.Default.BatteryChargingFull
    "storage" -> Icons.Default.Memory
    "audio" -> Icons.Default.Headphones
    else -> Icons.Default.Category
  }
}
