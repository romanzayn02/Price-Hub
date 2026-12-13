package com.rzlabs.pricehub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzlabs.pricehub.model.PricingCalculator
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.ProductType
import com.rzlabs.pricehub.model.RoundingRule
import com.rzlabs.pricehub.model.UiDesignStyle
import com.rzlabs.pricehub.ui.theme.EmeraldGreen
import com.rzlabs.pricehub.ui.theme.LocalExpressiveTokens
import com.rzlabs.pricehub.ui.theme.LocalUiDesignStyle
import com.rzlabs.pricehub.ui.theme.SpaceGroteskFamily
import com.rzlabs.pricehub.ui.theme.SunsetCoral
import com.rzlabs.pricehub.ui.theme.accentColorForGroup
import java.text.NumberFormat
import java.util.Locale

/**
 * Clean Product Details sheet shown when the user taps on any product card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsSheet(
    product: ProductEntity,
    currencySymbol: String,
    hideBuyingCostByDefault: Boolean,
    isOnline: Boolean = true,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val accent = remember(product.groupName) { accentColorForGroup(product.groupName) }
  val numberFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
  var costRevealed by remember(hideBuyingCostByDefault) { mutableStateOf(!hideBuyingCostByDefault) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = sheetState,
      containerColor = if (isLiquidGlass) {
        lerp(tokens.surfaceContainerLowest, accent, 0.05f)
      } else {
        tokens.surfaceContainerLowest
      },
      contentColor = MaterialTheme.colorScheme.onSurface,
      shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .navigationBarsPadding()
            .padding(bottom = 28.dp)
    ) {
      // Top Pill & Close
      Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
        ) {
          Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
                imageVector = if (product.productType == ProductType.PHONE) Icons.Default.Smartphone else Icons.Default.Headphones,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${product.productType.displayName} • ${product.groupName}",
                style = MaterialTheme.typography.labelLarge.copy(color = accent)
            )
          }
        }

        IconButton(onClick = onDismiss) {
          Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close details",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Product Title
      Text(
          text = product.title,
          style = MaterialTheme.typography.headlineLarge.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
          )
      )

      Spacer(modifier = Modifier.height(20.dp))

      // Prominent Selling Price Hero Box
      Surface(
          shape = RoundedCornerShape(24.dp),
          color = if (isLiquidGlass) tokens.glassFillTop.copy(alpha = 0.72f) else accent.copy(alpha = 0.11f),
          border = BorderStroke(
              if (isLiquidGlass) 1.25.dp else 1.dp,
              if (isLiquidGlass) {
                tokens.glassBorderTop
              } else {
                accent.copy(alpha = 0.25f)
              }
          ),
          modifier = Modifier.fillMaxWidth()
      ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text(
                text = "Selling Price",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Text(
                text = "Customer retail price",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            )
          }
          Text(
              text = "$currencySymbol${numberFormatter.format(product.sellingPrice)}",
              style = MaterialTheme.typography.displayLarge.copy(
                  fontFamily = SpaceGroteskFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 34.sp,
                  color = accent
              )
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Buying Cost & Profit Section (can be tapped to hide/reveal)
      Surface(
          shape = RoundedCornerShape(22.dp),
          color = if (isLiquidGlass) tokens.glassFillBottom else tokens.surfaceContainer,
          border = BorderStroke(
              1.dp,
              if (isLiquidGlass) tokens.glassBorderTop else MaterialTheme.colorScheme.outlineVariant
          ),
          modifier = Modifier
              .fillMaxWidth()
              .clickable { costRevealed = !costRevealed }
              .testTag("details_cost_card")
      ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
          Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
                text = "Cost & Profit Breakdown",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                  imageVector = if (costRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
              )
              Text(
                  text = if (costRevealed) "Hide" else "Tap to Reveal",
                  style = MaterialTheme.typography.labelMedium.copy(
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold
                  )
              )
            }
          }

          AnimatedVisibility(visible = costRevealed) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              Spacer(modifier = Modifier.height(12.dp))
              Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column {
                  Text(
                      text = "Buying Price (Cost)",
                      style = MaterialTheme.typography.bodyMedium.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                      text = "$currencySymbol${numberFormatter.format(product.buyingPrice)}",
                      style = MaterialTheme.typography.headlineMedium.copy(
                          fontFamily = SpaceGroteskFamily,
                          fontSize = 20.sp,
                          color = MaterialTheme.colorScheme.onSurface
                      )
                  )
                }

                Column(horizontalAlignment = Alignment.End) {
                  Text(
                      text = "Net Profit",
                      style = MaterialTheme.typography.bodyMedium.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  val sign = if (product.profit >= 0) "+" else ""
                  Text(
                      text = "$sign$currencySymbol${numberFormatter.format(product.profit)} (${
                        String.format(Locale.US, "%.1f", product.profitPercentage)
                      }%)",
                      style = MaterialTheme.typography.headlineMedium.copy(
                          fontFamily = SpaceGroteskFamily,
                          fontSize = 20.sp,
                          color = if (product.profit >= 0) EmeraldGreen else SunsetCoral
                      )
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      if (!isOnline) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SunsetCoral.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, SunsetCoral.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
          Text(
              text = "Offline Mode • Editing and deleting are disabled while offline.",
              style = MaterialTheme.typography.labelLarge.copy(
                  color = SunsetCoral,
                  fontWeight = FontWeight.SemiBold
              ),
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
          )
        }
      }

      // Edit & Delete Action Row
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedButton(
            onClick = { showDeleteConfirm = true },
            enabled = isOnline,
            border = BorderStroke(
                1.dp,
                if (isOnline) SunsetCoral.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = SunsetCoral,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .height(52.dp)
                .testTag("details_delete_button")
        ) {
          Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "Delete",
              modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Delete", fontWeight = FontWeight.SemiBold)
        }

        Button(
            onClick = onEditClick,
            enabled = isOnline,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("details_edit_button")
        ) {
          Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
              text = if (isOnline) "Edit Price / Details" else "Offline (Read-Only)",
              fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
        onDismissRequest = { showDeleteConfirm = false },
        title = { Text("Delete Product?") },
        text = { Text("Remove \"${product.title}\" from your catalog and synced Google Doc?") },
        confirmButton = {
          TextButton(
              onClick = {
                showDeleteConfirm = false
                onDeleteClick()
              }
          ) {
            Text("Delete", color = SunsetCoral, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showDeleteConfirm = false }) {
            Text("Cancel")
          }
        }
    )
  }
}

/**
 * Clean Add / Edit Product sheet supporting customizable profit margins (+10% phones, +20% accessories by default)
 * and rounding rules.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductEditorSheet(
    initialProduct: ProductEntity?,
    defaultProductType: ProductType,
    prefilledGroupName: String?,
    existingPhoneBrands: List<String>,
    existingAccessoryCategories: List<String>,
    phoneMarginPercent: Int,
    accessoryMarginPercent: Int,
    roundingRule: RoundingRule,
    currencySymbol: String,
    isOnline: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEditing = initialProduct != null
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS

  var selectedType by remember(initialProduct, defaultProductType) {
    mutableStateOf(initialProduct?.productType ?: defaultProductType)
  }
  var groupName by remember(initialProduct, prefilledGroupName) {
    mutableStateOf(
        initialProduct?.groupName
            ?: prefilledGroupName
            ?: if (selectedType == ProductType.PHONE) {
              existingPhoneBrands.firstOrNull().orEmpty()
            } else {
              existingAccessoryCategories.firstOrNull().orEmpty()
            }
    )
  }
  var title by remember(initialProduct) {
    mutableStateOf(initialProduct?.title ?: "")
  }
  var buyingPriceText by remember(initialProduct) {
    mutableStateOf(initialProduct?.buyingPrice?.takeIf { it > 0 }?.toString() ?: "")
  }
  var autoCalculateSelling by remember(initialProduct) {
    mutableStateOf(initialProduct == null)
  }
  var sellingPriceText by remember(initialProduct) {
    mutableStateOf(initialProduct?.sellingPrice?.takeIf { it > 0 }?.toString() ?: "")
  }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val activeMarginPercent = if (selectedType == ProductType.PHONE) {
    phoneMarginPercent
  } else {
    accessoryMarginPercent
  }

  val buyingPriceInt = buyingPriceText.trim().toIntOrNull() ?: 0
  val formulaSellingPrice = remember(buyingPriceInt, selectedType, activeMarginPercent, roundingRule) {
    PricingCalculator.calculateSellingPrice(
        buyingPrice = buyingPriceInt,
        type = selectedType,
        customMarginPercent = activeMarginPercent,
        roundingRule = roundingRule
    )
  }
  val rawMarginValue = remember(buyingPriceInt, selectedType, activeMarginPercent) {
    PricingCalculator.calculateRawWithMargin(
        buyingPrice = buyingPriceInt,
        type = selectedType,
        customMarginPercent = activeMarginPercent
    )
  }

  val effectiveSellingPriceText = if (autoCalculateSelling) {
    if (buyingPriceInt > 0) formulaSellingPrice.toString() else ""
  } else {
    sellingPriceText
  }

  val availableGroups = if (selectedType == ProductType.PHONE) {
    existingPhoneBrands
  } else {
    existingAccessoryCategories
  }

  ModalBottomSheet(
      onDismissRequest = onDismiss,
      sheetState = sheetState,
      containerColor = if (isLiquidGlass) {
        lerp(tokens.surfaceContainerLowest, MaterialTheme.colorScheme.primary, 0.04f)
      } else {
        tokens.surfaceContainerLowest
      },
      contentColor = MaterialTheme.colorScheme.onSurface,
      shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
  ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .imePadding()
            .navigationBarsPadding()
            .padding(bottom = 24.dp)
    ) {
      Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(
              text = if (isEditing) "Edit Product" else "Add New Product",
              style = MaterialTheme.typography.headlineMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface
              )
          )
          Text(
              text = "+$activeMarginPercent% profit • ${roundingRule.label}",
              style = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.primary
              )
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Type Selector (Phone vs Accessory) with M3E shape morph / Liquid Glass specular border
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        ProductType.entries.forEach { type ->
          val isSelected = selectedType == type
          val marginForType = if (type == ProductType.PHONE) phoneMarginPercent else accessoryMarginPercent
          val pillCorner by animateDpAsState(
              targetValue = if (isSelected) 24.dp else 14.dp,
              animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
              label = "editor_type_corner"
          )
          Surface(
              onClick = {
                selectedType = type
                if (!isEditing && prefilledGroupName == null) {
                  groupName = if (type == ProductType.PHONE) {
                    existingPhoneBrands.firstOrNull().orEmpty()
                  } else {
                    existingAccessoryCategories.firstOrNull().orEmpty()
                  }
                }
              },
              shape = RoundedCornerShape(pillCorner),
              color = when {
                isSelected && isLiquidGlass -> tokens.glassFillTop
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                isLiquidGlass -> tokens.glassFillBottom
                else -> tokens.surfaceContainerHigh
              },
              border = if (isLiquidGlass) {
                BorderStroke(
                    if (isSelected) 1.5.dp else 1.dp,
                    if (isSelected) {
                      Brush.linearGradient(listOf(tokens.glassBorderTop, MaterialTheme.colorScheme.primary))
                    } else {
                      Brush.linearGradient(listOf(tokens.glassBorderTop, tokens.glassBorderBottom))
                    }
                )
              } else {
                BorderStroke(
                    1.5.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                )
              },
              modifier = Modifier
                  .weight(1f)
                  .testTag("type_selector_${type.key.lowercase()}")
          ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                  imageVector = if (type == ProductType.PHONE) Icons.Default.Smartphone else Icons.Default.Headphones,
                  contentDescription = null,
                  tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = "+$marginForType% Profit",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Quick Brand / Category chips
      Text(
          text = if (selectedType == ProductType.PHONE) "Phone Brand" else "Accessory Category",
          style = MaterialTheme.typography.labelLarge.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
          )
      )
      Spacer(modifier = Modifier.height(8.dp))

      FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        availableGroups.take(12).forEach { existingGroup ->
          val selected = groupName.equals(existingGroup, ignoreCase = true)
          val chipAccent = accentColorForGroup(existingGroup)
          Surface(
              onClick = { groupName = existingGroup },
              shape = RoundedCornerShape(50),
              color = if (selected) chipAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(
                  1.dp,
                  if (selected) chipAccent else Color.Transparent
              )
          ) {
            Text(
                text = existingGroup,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) chipAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
          value = groupName,
          onValueChange = { groupName = it },
          label = {
            Text(if (selectedType == ProductType.PHONE) "Brand Name (or type new brand)" else "Category Name (or type new category)")
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          modifier = Modifier
              .fillMaxWidth()
              .testTag("input_group_name")
      )

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            errorMessage = null
          },
          label = {
            Text(if (selectedType == ProductType.PHONE) "Phone Model Name" else "Accessory Name")
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          modifier = Modifier
              .fillMaxWidth()
              .testTag("input_product_title")
      )

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
          value = buyingPriceText,
          onValueChange = { newVal ->
            val filtered = newVal.filter { it.isDigit() }.take(8)
            buyingPriceText = filtered
            errorMessage = null
            if (autoCalculateSelling) {
              val b = filtered.toIntOrNull() ?: 0
              sellingPriceText = if (b > 0) {
                PricingCalculator.calculateSellingPrice(
                    buyingPrice = b,
                    type = selectedType,
                    customMarginPercent = activeMarginPercent,
                    roundingRule = roundingRule
                ).toString()
              } else {
                ""
              }
            }
          },
          label = { Text("Buying Price ($currencySymbol)") },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
              .fillMaxWidth()
              .testTag("input_buying_price")
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Adaptive Auto-Price Rule Bar
      Surface(
          shape = RoundedCornerShape(20.dp),
          color = if (isLiquidGlass) {
            tokens.glassFillTop
          } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
          },
          border = BorderStroke(
              1.dp,
              if (isLiquidGlass) {
                tokens.glassBorderTop
              } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
              }
          ),
          modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                  imageVector = Icons.Default.AutoFixHigh,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
              )
              Text(
                  text = "Auto Selling Price (+$activeMarginPercent%)",
                  style = MaterialTheme.typography.labelLarge.copy(
                      color = MaterialTheme.colorScheme.onSurface
                  )
              )
            }
            Switch(
                checked = autoCalculateSelling,
                onCheckedChange = { enabled ->
                  autoCalculateSelling = enabled
                  if (enabled && buyingPriceInt > 0) {
                    sellingPriceText = formulaSellingPrice.toString()
                  }
                },
                modifier = Modifier.testTag("switch_auto_price")
            )
          }

          if (buyingPriceInt > 0) {
            val formulaProfit = formulaSellingPrice - buyingPriceInt
            Text(
                text = "$currencySymbol$buyingPriceInt + $activeMarginPercent% = $currencySymbol${
                  String.format(Locale.US, "%.1f", rawMarginValue)
                } ➔ $currencySymbol$formulaSellingPrice (Profit: +$currencySymbol$formulaProfit)",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    color = EmeraldGreen,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.testTag("formula_preview_text")
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
          value = effectiveSellingPriceText,
          onValueChange = { newVal ->
            autoCalculateSelling = false
            sellingPriceText = newVal.filter { it.isDigit() }.take(8)
            errorMessage = null
          },
          label = {
            Text(
                if (autoCalculateSelling) "Selling Price ($currencySymbol) • Auto"
                else "Selling Price ($currencySymbol) • Custom"
            )
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
              .fillMaxWidth()
              .testTag("input_selling_price")
      )

      AnimatedVisibility(visible = errorMessage != null) {
        Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodyMedium.copy(color = SunsetCoral),
            modifier = Modifier.padding(top = 8.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Button(
          onClick = {
            if (!isOnline) {
              errorMessage = "Cannot save while offline. Please connect to the internet."
              return@Button
            }
            val cleanGroup = groupName.trim()
            val cleanTitle = title.trim()
            val buyVal = buyingPriceText.trim().toIntOrNull() ?: 0
            val sellVal = effectiveSellingPriceText.trim().toIntOrNull() ?: 0

            if (cleanGroup.isEmpty()) {
              errorMessage = "Please enter a brand or category."
              return@Button
            }
            if (cleanTitle.isEmpty()) {
              errorMessage = "Please enter a model or product name."
              return@Button
            }
            if (buyVal <= 0 && sellVal <= 0) {
              errorMessage = "Please enter a buying price or selling price greater than 0."
              return@Button
            }
            val finalSelling = if (sellVal > 0) {
              sellVal
            } else {
              PricingCalculator.calculateSellingPrice(
                  buyingPrice = buyVal,
                  type = selectedType,
                  customMarginPercent = activeMarginPercent,
                  roundingRule = roundingRule
              )
            }

            val id = initialProduct?.id?.takeIf { it.isNotBlank() }
                ?: "${selectedType.idPrefix}_${cleanGroup.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${System.currentTimeMillis()}"
            onSave(
                ProductEntity(
                    id = id,
                    type = selectedType.key,
                    groupName = cleanGroup,
                    title = cleanTitle,
                    buyingPrice = buyVal,
                    sellingPrice = finalSelling,
                    updatedAt = System.currentTimeMillis()
                )
            )
            onDismiss()
          },
          enabled = isOnline,
          colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("save_product_button")
      ) {
        Text(
            text = when {
              !isOnline -> "Offline (Editing Disabled)"
              isEditing -> "Save Changes"
              else -> "Add Product"
            },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
      }
    }
  }
}
