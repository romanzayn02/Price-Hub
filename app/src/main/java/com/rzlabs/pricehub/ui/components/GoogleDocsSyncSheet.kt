package com.rzlabs.pricehub.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest
import com.rzlabs.pricehub.data.SyncPreferences
import com.rzlabs.pricehub.data.SyncSettings
import com.rzlabs.pricehub.model.AccentPreset
import com.rzlabs.pricehub.model.AppThemeStyle
import com.rzlabs.pricehub.model.GroupSortOption
import com.rzlabs.pricehub.model.RoundingRule
import com.rzlabs.pricehub.model.SortOption
import com.rzlabs.pricehub.model.UiDesignStyle
import com.rzlabs.pricehub.network.GoogleDocFileSummary
import com.rzlabs.pricehub.ui.theme.EmeraldGreen
import com.rzlabs.pricehub.ui.theme.LocalExpressiveTokens
import com.rzlabs.pricehub.ui.theme.LocalUiDesignStyle
import com.rzlabs.pricehub.ui.theme.OceanBlue
import com.rzlabs.pricehub.ui.theme.SpaceGroteskFamily
import com.rzlabs.pricehub.ui.theme.SunsetCoral
import com.rzlabs.pricehub.ui.theme.VioletOrchid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    syncSettings: SyncSettings,
    isOnline: Boolean = true,
    isSyncing: Boolean,
    recentDriveDocs: List<GoogleDocFileSummary>,
    statusBannerMessage: String?,
    onBack: () -> Unit,
    onDismissStatusBanner: () -> Unit = {},
    onUpdateShopTitle: (String) -> Unit,
    onUpdateThemeStyle: (AppThemeStyle) -> Unit,
    onUpdateDesignStyle: (UiDesignStyle) -> Unit = {},
    onUpdateAccentPreset: (AccentPreset) -> Unit,
    onUpdateShowColorBlobs: (Boolean) -> Unit,
    onUpdateProfitRules: (Int, Int, RoundingRule) -> Unit,
    onRecalculateAllPrices: (Int, Int, RoundingRule) -> Unit,
    onUpdateLayoutPreferences: (Int, Int, Int) -> Unit,
    onUpdateHideBuyingInDetails: (Boolean) -> Unit,
    onUpdateCurrencySymbol: (String) -> Unit,
    onUpdateDefaultSort: (SortOption) -> Unit,
    onUpdateBrandSort: (GroupSortOption) -> Unit,
    onRequestGoogleOAuth: () -> Unit,
    onUpdateManualToken: (String) -> Unit,
    onUpdateDocUrlOrId: (String) -> Unit,
    onPullFromGoogleDoc: (String) -> Unit,
    onPushToGoogleDoc: (String) -> Unit,
    onCreateNewGoogleDoc: (String) -> Unit,
    onListRecentDriveDocs: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onImportCustomJson: (String) -> Unit,
    onExportCatalogJson: ((String) -> Unit) -> Unit,
    onClearAllProducts: () -> Unit
) {
  val context = LocalContext.current
  val isDark = syncSettings.themeStyle == AppThemeStyle.DARK_FROST
  val cornerRadius = syncSettings.cardCornerRadiusDp.dp

  var shopTitleInput by remember(syncSettings.shopTitle) { mutableStateOf(syncSettings.shopTitle) }

  var phoneMarginText by remember {
    mutableStateOf(syncSettings.phoneMarginPercent.toString())
  }
  var accMarginText by remember {
    mutableStateOf(syncSettings.accessoryMarginPercent.toString())
  }
  var selectedRounding by remember(syncSettings.roundingRule) {
    mutableStateOf(syncSettings.roundingRule)
  }

  var docInput by remember(syncSettings.googleDocId) {
    mutableStateOf(syncSettings.googleDocId)
  }
  var showManualTokenField by remember { mutableStateOf(false) }
  var showTokenPlaintext by remember { mutableStateOf(false) }
  var manualTokenInput by remember(syncSettings.oauthAccessToken) {
    mutableStateOf(syncSettings.oauthAccessToken)
  }
  var showJsonImportBox by remember { mutableStateOf(false) }
  var rawJsonInput by remember { mutableStateOf("") }
  var localFeedback by remember { mutableStateOf<String?>(null) }
  var showRecalculateConfirm by remember { mutableStateOf(false) }
  var showClearDataConfirm by remember { mutableStateOf(false) }

  LaunchedEffect(statusBannerMessage) {
    if (statusBannerMessage != null) {
      localFeedback = null
    }
  }

  LaunchedEffect(localFeedback) {
    if (localFeedback != null) {
      delay(2_800L)
      localFeedback = null
    }
  }

  LaunchedEffect(syncSettings.phoneMarginPercent) {
    if (phoneMarginText.isNotEmpty() && phoneMarginText.toIntOrNull() != syncSettings.phoneMarginPercent) {
      phoneMarginText = syncSettings.phoneMarginPercent.toString()
    }
  }

  LaunchedEffect(syncSettings.accessoryMarginPercent) {
    if (accMarginText.isNotEmpty() && accMarginText.toIntOrNull() != syncSettings.accessoryMarginPercent) {
      accMarginText = syncSettings.accessoryMarginPercent.toString()
    }
  }

  LaunchedEffect(shopTitleInput) {
    delay(300)
    val normalized = shopTitleInput.ifBlank { "Price Hub" }
    if (normalized != syncSettings.shopTitle) {
      onUpdateShopTitle(shopTitleInput)
    }
  }

  LaunchedEffect(docInput) {
    delay(300)
    if (SyncPreferences.extractDocumentId(docInput) != syncSettings.googleDocId) {
      onUpdateDocUrlOrId(docInput)
    }
  }

  val hasToken = syncSettings.oauthAccessToken.isNotBlank()

  Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
  ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
      // Top Navigation Bar
      Row(
          modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("settings_back_button")
        ) {
          Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to Home",
              tint = MaterialTheme.colorScheme.onBackground
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column {
          Text(
              text = "Settings",
              style = MaterialTheme.typography.headlineMedium.copy(
                  fontSize = 24.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onBackground
              )
          )
          Text(
              text = "Design style, theme, pricing rules & Google Docs sync",
              style = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Offline Banner inside Settings
      AnimatedVisibility(visible = !isOnline) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SunsetCoral.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SunsetCoral.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
          Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = SunsetCoral,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Offline Mode • Cloud sync, bulk price updates, and database reset are disabled",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = SunsetCoral,
                    fontWeight = FontWeight.SemiBold
                )
            )
          }
        }
      }

      // Compact Local Action / Sync Progress Strip (server toasts float globally at bottom)
      val activeMessage = localFeedback
      AnimatedVisibility(visible = !activeMessage.isNullOrBlank() || isSyncing) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable(enabled = !isSyncing) {
                  localFeedback = null
                  onDismissStatusBanner()
                }
        ) {
          Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (isSyncing) {
              CircularProgressIndicator(
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(18.dp)
              )
            } else {
              Icon(
                  imageVector = Icons.Default.CloudDone,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
              )
            }
            Text(
                text = if (isSyncing) "Syncing with Google Docs…" else activeMessage.orEmpty(),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.weight(1f)
            )
            if (!isSyncing) {
              Text(
                  text = "OK",
                  style = MaterialTheme.typography.labelMedium.copy(
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold
                  )
              )
            }
          }
        }
      }

      Column(
          modifier = Modifier
              .fillMaxSize()
              .imePadding()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // 1. APPEARANCE, THEME & LAYOUT SECTION
        SettingsSectionCard(
            title = "Appearance & Layout",
            subtitle = "Design style, color mode, swatches & card layout",
            icon = Icons.Default.Palette,
            cornerRadius = cornerRadius,
            isDark = isDark
        ) {
          Text(
              text = "UI Design Style",
              style = MaterialTheme.typography.labelLarge.copy(
                  color = MaterialTheme.colorScheme.onSurface
              )
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            UiDesignStyle.entries.forEach { style ->
              DesignStyleOptionCard(
                  style = style,
                  selected = syncSettings.designStyle == style,
                  isDark = isDark,
                  onClick = { onUpdateDesignStyle(style) },
                  modifier = Modifier.weight(1f)
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Text(
              text = "Color Mode",
              style = MaterialTheme.typography.labelLarge.copy(
                  color = MaterialTheme.colorScheme.onSurface
              )
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            AppThemeStyle.entries.forEach { style ->
              val selected = syncSettings.themeStyle == style
              SelectablePill(
                  label = style.label,
                  selected = selected,
                  onClick = { onUpdateThemeStyle(style) },
                  modifier = Modifier.weight(1f)
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
                text = "Accent Color",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = syncSettings.accentPreset.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
          ) {
            AccentPreset.entries.forEach { preset ->
              val presetColor = Color(if (isDark) preset.darkHex else preset.hex)
              val selected = syncSettings.accentPreset == preset
              Box(
                  modifier = Modifier
                      .size(46.dp)
                      .clip(CircleShape)
                      .then(
                          if (selected) {
                            Modifier.border(2.5.dp, presetColor, CircleShape)
                          } else {
                            Modifier
                          }
                      )
                      .padding(if (selected) 4.dp else 2.dp)
                      .clip(CircleShape)
                      .background(presetColor)
                      .clickable { onUpdateAccentPreset(preset) },
                  contentAlignment = Alignment.Center
              ) {
                if (selected) {
                  Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = preset.label,
                      tint = if (isDark) Color(0xFF061A28) else Color.White,
                      modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          val isLiquidGlass = syncSettings.designStyle == UiDesignStyle.LIQUID_GLASS
          Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                  text = if (isLiquidGlass) "Aurora Mesh Glow" else "Subtle Header Tint",
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
              )
              Text(
                  text = if (isLiquidGlass) {
                    "Vivid blurred color orbs behind translucent glass"
                  } else {
                    "Gentle tonal accent wash at the top of the screen"
                  },
                  style = MaterialTheme.typography.bodyMedium.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
              )
            }
            Switch(
                checked = syncSettings.showColorBlobs,
                onCheckedChange = onUpdateShowColorBlobs
            )
          }

          HorizontalDivider(
              modifier = Modifier.padding(vertical = 12.dp),
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
          )

          // Grid columns customization
          Text(
              text = "Home Brand / Category Grid Columns",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(1 to "1 Col", 2 to "2 Cols", 3 to "3 Cols").forEach { (cols, label) ->
              SelectablePill(
                  label = label,
                  selected = syncSettings.brandGridColumns == cols,
                  onClick = {
                    onUpdateLayoutPreferences(
                        cols,
                        syncSettings.productGridColumns,
                        syncSettings.cardCornerRadiusDp
                    )
                  },
                  modifier = Modifier.weight(1f)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
              text = "Product Cards Layout",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(1 to "List (1 Col)", 2 to "Grid (2 Cols)").forEach { (cols, label) ->
              SelectablePill(
                  label = label,
                  selected = syncSettings.productGridColumns == cols,
                  onClick = {
                    onUpdateLayoutPreferences(
                        syncSettings.brandGridColumns,
                        cols,
                        syncSettings.cardCornerRadiusDp
                    )
                  },
                  modifier = Modifier.weight(1f)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
              text = "Card Corner Shape",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(10 to "Crisp", 18 to "Rounded", 26 to "Soft").forEach { (dpVal, label) ->
              SelectablePill(
                  label = label,
                  selected = syncSettings.cardCornerRadiusDp == dpVal,
                  onClick = {
                    onUpdateLayoutPreferences(
                        syncSettings.brandGridColumns,
                        syncSettings.productGridColumns,
                        dpVal
                    )
                  },
                  modifier = Modifier.weight(1f)
              )
            }
          }
        }

        // 2. PROFIT MARGIN & ROUNDING RULES SECTION
        SettingsSectionCard(
            title = "Profit & Rounding Rules",
            subtitle = "Customize automatic profit % for new phones and accessories",
            icon = Icons.Default.Calculate,
            cornerRadius = cornerRadius,
            isDark = isDark
        ) {
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            OutlinedTextField(
                value = phoneMarginText,
                onValueChange = { raw ->
                  val digits = raw.filter { it.isDigit() }.take(3)
                  phoneMarginText = digits
                  digits.toIntOrNull()?.let { p ->
                    val a = accMarginText.toIntOrNull() ?: syncSettings.accessoryMarginPercent
                    onUpdateProfitRules(p, a, selectedRounding)
                  }
                },
                label = { Text("Phone Profit %") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = accMarginText,
                onValueChange = { raw ->
                  val digits = raw.filter { it.isDigit() }.take(3)
                  accMarginText = digits
                  digits.toIntOrNull()?.let { a ->
                    val p = phoneMarginText.toIntOrNull() ?: syncSettings.phoneMarginPercent
                    onUpdateProfitRules(p, a, selectedRounding)
                  }
                },
                label = { Text("Accessory Profit %") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
              text = "Selling Price Rounding Rule",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            RoundingRule.entries.forEach { rule ->
              SelectablePill(
                  label = rule.label,
                  selected = selectedRounding == rule,
                  onClick = {
                    selectedRounding = rule
                    val p = phoneMarginText.toIntOrNull() ?: 10
                    val a = accMarginText.toIntOrNull() ?: 20
                    onUpdateProfitRules(p, a, rule)
                  }
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          OutlinedButton(
              onClick = { showRecalculateConfirm = true },
              enabled = isOnline && !isSyncing,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
          ) {
            Text(
                text = "Recalculate All Existing Products with These Rules",
                fontWeight = FontWeight.SemiBold
            )
          }
        }

        // 3. SHOP PREFERENCES & PRIVACY SECTION
        SettingsSectionCard(
            title = "Shop Display & Privacy",
            subtitle = "Shop header title, currency symbol, sorting & cost privacy",
            icon = Icons.Default.Storefront,
            cornerRadius = cornerRadius,
            isDark = isDark
        ) {
          OutlinedTextField(
              value = shopTitleInput,
              onValueChange = { shopTitleInput = it },
              label = { Text("Shop / App Header Name") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(12.dp))

          Text(
              text = "Currency Symbol",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf("৳", "Tk ", "$", "₹", "€", "").forEach { sym ->
              val label = sym.ifEmpty { "None" }
              SelectablePill(
                  label = label,
                  selected = syncSettings.currencySymbol == sym,
                  onClick = { onUpdateCurrencySymbol(sym) }
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
              text = "Phone Brands / Categories Sort Order",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            GroupSortOption.entries.forEach { option ->
              SelectablePill(
                  label = option.label,
                  selected = syncSettings.brandSortOption == option,
                  onClick = { onUpdateBrandSort(option) }
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
              text = "Default Product Sort Order",
              style = MaterialTheme.typography.labelLarge
          )
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SortOption.entries.forEach { option ->
              SelectablePill(
                  label = option.label,
                  selected = syncSettings.defaultSortOption == option,
                  onClick = { onUpdateDefaultSort(option) }
              )
            }
          }

          HorizontalDivider(
              modifier = Modifier.padding(vertical = 12.dp),
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
          )

          Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                  text = "Hide Buying Cost in Product Details by Default",
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
              )
              Text(
                  text = "Requires tapping 'Reveal' inside details popup to view buying price & profit",
                  style = MaterialTheme.typography.bodyMedium.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
              )
            }
            Switch(
                checked = syncSettings.hideBuyingCostInDetails,
                onCheckedChange = onUpdateHideBuyingInDetails
            )
          }
        }

        // 4. GOOGLE DOCS SYNC & DATABASE SECTION
        SettingsSectionCard(
            title = "Google Docs Sync & Database",
            subtitle = syncSettings.lastSyncMessage,
            icon = Icons.Default.CloudSync,
            cornerRadius = cornerRadius,
            isDark = isDark
        ) {
          if (syncSettings.lastSyncedTimestamp > 0L) {
            val formattedTime = remember(syncSettings.lastSyncedTimestamp) {
              SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(syncSettings.lastSyncedTimestamp))
            }
            Text(
                text = "Last synced: $formattedTime",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.padding(bottom = 8.dp)
            )
          }

          if (syncSettings.signedInEmail.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldGreen.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
              Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Signed in as ${syncSettings.signedInEmail}",
                    style = MaterialTheme.typography.labelLarge.copy(color = EmeraldGreen)
                )
              }
            }
          }

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
                onClick = onRequestGoogleOAuth,
                enabled = isOnline && !isSyncing,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_authorize_google")
            ) {
              Text(
                  text = when {
                    hasToken -> "Refresh Google Docs Access"
                    syncSettings.signedInEmail.isNotBlank() -> "Authorize Google Docs Access"
                    else -> "Sign in with Google"
                  },
                  fontWeight = FontWeight.Bold
              )
            }

            if (hasToken) {
              OutlinedButton(
                  onClick = onListRecentDriveDocs,
                  enabled = isOnline && !isSyncing,
                  shape = RoundedCornerShape(12.dp)
              ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Doc")
              }
            }
          }

          var showOAuthDiagnostics by remember { mutableStateOf(false) }
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
          ) {
            TextButton(onClick = { showOAuthDiagnostics = !showOAuthDiagnostics }) {
              Icon(
                  imageVector = Icons.Default.Info,
                  contentDescription = null,
                  modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                  text = if (showOAuthDiagnostics) "Hide App SHA-1" else "OAuth Setup Info",
                  style = MaterialTheme.typography.labelMedium
              )
            }

            TextButton(onClick = { showManualTokenField = !showManualTokenField }) {
              Icon(
                  imageVector = Icons.Default.Key,
                  contentDescription = null,
                  modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                  text = if (showManualTokenField) "Hide Token Input" else "Paste Token",
                  style = MaterialTheme.typography.labelMedium
              )
            }
          }

          AnimatedVisibility(visible = showOAuthDiagnostics) {
            val sha1 = remember(context) { getAppSigningSha1(context) }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Register in Google Cloud / Firebase Console:",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Package: ${context.packageName}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "SHA-1: $sha1",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = SpaceGroteskFamily
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                      clipboard.setPrimaryClip(ClipData.newPlainText("App SHA-1", sha1))
                      localFeedback = "Copied SHA-1 fingerprint to clipboard"
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(
                      imageVector = Icons.Default.ContentCopy,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Copy SHA-1", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }

          AnimatedVisibility(visible = showManualTokenField) {
            Column(modifier = Modifier.padding(bottom = 10.dp)) {
              OutlinedTextField(
                  value = manualTokenInput,
                  onValueChange = { manualTokenInput = it },
                  label = { Text("OAuth2 Bearer Token (ya29...)") },
                  singleLine = true,
                  visualTransformation = if (showTokenPlaintext) {
                    VisualTransformation.None
                  } else {
                    PasswordVisualTransformation()
                  },
                  trailingIcon = {
                    IconButton(onClick = { showTokenPlaintext = !showTokenPlaintext }) {
                      Icon(
                          imageVector = if (showTokenPlaintext) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                          contentDescription = if (showTokenPlaintext) "Hide token" else "Show token"
                      )
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth()
              )
              Spacer(modifier = Modifier.height(6.dp))
              Button(
                  onClick = {
                    onUpdateManualToken(manualTokenInput)
                    localFeedback = "Saved OAuth access token"
                  },
                  enabled = isOnline && !isSyncing,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.align(Alignment.End)
              ) {
                Text("Save Token")
              }
            }
          }

          AnimatedVisibility(visible = recentDriveDocs.isNotEmpty()) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
              Text(
                  text = "Recent Google Docs in your Drive:",
                  style = MaterialTheme.typography.labelLarge.copy(
                      color = MaterialTheme.colorScheme.primary
                  )
              )
              Spacer(modifier = Modifier.height(6.dp))
              recentDriveDocs.take(5).forEach { doc ->
                Surface(
                    onClick = {
                      docInput = doc.id
                      onUpdateDocUrlOrId(doc.id)
                      localFeedback = "Selected \"${doc.name}\""
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                  Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = doc.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (doc.isShared) {
                      Surface(
                          shape = RoundedCornerShape(6.dp),
                          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                      ) {
                        Text(
                            text = "Shared",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          OutlinedTextField(
              value = docInput,
              onValueChange = { docInput = it },
              label = { Text("Google Doc URL or Document ID") },
              placeholder = { Text("https://docs.google.com/document/d/.../edit") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_google_doc_id")
          )

          if (docInput.isNotBlank()) {
            val extractedId = SyncPreferences.extractDocumentId(docInput)
            Text(
                text = "Document ID: $extractedId",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(top = 4.dp)
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Button(
                onClick = { onPullFromGoogleDoc(docInput) },
                enabled = isOnline && !isSyncing && docInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_pull_doc")
            ) {
              Icon(
                  imageVector = Icons.Default.CloudDownload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Pull Doc", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { onPushToGoogleDoc(docInput) },
                enabled = isOnline && !isSyncing && docInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_push_doc")
            ) {
              Icon(
                  imageVector = Icons.Default.CloudUpload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Push Doc", fontWeight = FontWeight.Bold)
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedButton(
              onClick = { onCreateNewGoogleDoc(syncSettings.shopTitle + " - Catalog") },
              enabled = isOnline && !isSyncing,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                  .fillMaxWidth()
                  .testTag("btn_create_new_doc")
          ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Create New Google Doc with Current Prices", fontWeight = FontWeight.SemiBold)
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                  text = "Auto-Sync to Google Doc on Save/Edit",
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
              )
              Text(
                  text = "Automatically push updates when adding or editing prices",
                  style = MaterialTheme.typography.bodyMedium.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
              )
            }
            Switch(
                checked = syncSettings.autoSyncOnEdit,
                onCheckedChange = onToggleAutoSync
            )
          }

          HorizontalDivider(
              modifier = Modifier.padding(vertical = 12.dp),
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
          )

          // JSON Copy / Paste / Reload / Clear
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
                onClick = {
                  onExportCatalogJson { json ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Catalog JSON", json))
                    localFeedback = "Copied catalog JSON to clipboard"
                  }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
              Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Copy JSON")
            }

            OutlinedButton(
                onClick = { showJsonImportBox = !showJsonImportBox },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
              Icon(
                  imageVector = Icons.Default.ContentPaste,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Import JSON")
            }
          }

          AnimatedVisibility(visible = showJsonImportBox) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
              OutlinedTextField(
                  value = rawJsonInput,
                  onValueChange = { rawJsonInput = it },
                  label = { Text("Paste Catalog JSON {\"phones\": ..., \"accessories\": ...}") },
                  maxLines = 6,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                      .fillMaxWidth()
                      .height(120.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                  onClick = {
                    if (rawJsonInput.isNotBlank()) {
                      onImportCustomJson(rawJsonInput)
                      showJsonImportBox = false
                      rawJsonInput = ""
                    }
                  },
                  enabled = isOnline && !isSyncing && rawJsonInput.isNotBlank(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth()
              ) {
                Text("Import Pasted JSON")
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedButton(
              onClick = { showClearDataConfirm = true },
              enabled = isOnline && !isSyncing,
              border = BorderStroke(
                  1.dp,
                  if (isOnline) SunsetCoral.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
              ),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = SunsetCoral),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                  .fillMaxWidth()
                  .testTag("btn_clear_database")
          ) {
            Icon(
                imageVector = Icons.Default.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Clear All Local Data")
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  if (showRecalculateConfirm) {
    val p = phoneMarginText.toIntOrNull() ?: syncSettings.phoneMarginPercent
    val a = accMarginText.toIntOrNull() ?: syncSettings.accessoryMarginPercent
    AlertDialog(
        onDismissRequest = { showRecalculateConfirm = false },
        title = { Text("Recalculate All Prices?") },
        text = {
          Text(
              "This will overwrite custom selling prices for all existing products using +$p% (phones) / +$a% (accessories) with ${selectedRounding.label}."
          )
        },
        confirmButton = {
          TextButton(
              onClick = {
                showRecalculateConfirm = false
                onRecalculateAllPrices(p, a, selectedRounding)
              }
          ) {
            Text("Recalculate", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showRecalculateConfirm = false }) {
            Text("Cancel")
          }
        }
    )
  }

  if (showClearDataConfirm) {
    AlertDialog(
        onDismissRequest = { showClearDataConfirm = false },
        title = { Text("Clear All Local Data?") },
        text = {
          Text(
              "This will remove all phones and accessories from the local database on this device. Your Google Doc will not be deleted."
          )
        },
        confirmButton = {
          TextButton(
              onClick = {
                showClearDataConfirm = false
                onClearAllProducts()
              }
          ) {
            Text("Clear All", color = SunsetCoral, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showClearDataConfirm = false }) {
            Text("Cancel")
          }
        }
    )
  }
}

@Composable
private fun DesignStyleOptionCard(
    style: UiDesignStyle,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
  val tokens = LocalExpressiveTokens.current
  val activeDesign = LocalUiDesignStyle.current
  val primary = MaterialTheme.colorScheme.primary
  val isCardGlass = style == UiDesignStyle.LIQUID_GLASS
  val cardCorner by animateDpAsState(
      targetValue = if (selected) 22.dp else 16.dp,
      animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
      label = "style_card_corner"
  )

  Surface(
      onClick = onClick,
      shape = RoundedCornerShape(cardCorner),
      color = when {
        selected && activeDesign == UiDesignStyle.LIQUID_GLASS -> tokens.glassFillTop
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.72f)
        activeDesign == UiDesignStyle.LIQUID_GLASS -> tokens.glassFillBottom
        else -> tokens.surfaceContainerHigh.copy(alpha = 0.65f)
      },
      border = BorderStroke(
          width = if (selected) 2.dp else 1.dp,
          color = when {
            selected -> primary
            activeDesign == UiDesignStyle.LIQUID_GLASS -> tokens.glassBorderTop
            else -> MaterialTheme.colorScheme.outlineVariant
          }
      ),
      modifier = modifier.testTag("design_style_${style.key.lowercase()}")
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
      ) {
        if (isCardGlass) {
          // Vivid aurora mesh + translucent specular glass mini-preview
          Box(
              modifier = Modifier
                  .size(width = 56.dp, height = 36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(
                      Brush.linearGradient(
                          colors = listOf(
                              tokens.auroraPrimary.copy(alpha = 0.35f),
                              tokens.auroraSecondary.copy(alpha = 0.35f),
                              tokens.auroraTertiary.copy(alpha = 0.30f)
                          )
                      )
                  ),
              contentAlignment = Alignment.Center
          ) {
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.32f else 0.85f),
                                Color.White.copy(alpha = if (isDark) 0.12f else 0.48f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.95f), primary.copy(alpha = 0.35f))
                        ),
                        RoundedCornerShape(8.dp)
                    )
            )
          }
        } else {
          // M3 Expressive solid tonal card + bold filled pill mini-preview
          Box(
              modifier = Modifier
                  .size(width = 56.dp, height = 36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(tokens.surfaceContainer),
              contentAlignment = Alignment.Center
          ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                  modifier = Modifier
                      .size(width = 24.dp, height = 22.dp)
                      .clip(RoundedCornerShape(11.dp))
                      .background(primary)
              )
              Box(
                  modifier = Modifier
                      .size(width = 18.dp, height = 22.dp)
                      .clip(RoundedCornerShape(6.dp))
                      .background(tokens.surfaceContainerLowest)
              )
            }
          }
        }

        if (selected) {
          Box(
              modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(primary),
              contentAlignment = Alignment.Center
          ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
          text = style.label,
          style = MaterialTheme.typography.titleMedium.copy(
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
          text = style.tagline,
          style = MaterialTheme.typography.bodyMedium.copy(
              fontSize = 11.5.sp,
              lineHeight = 15.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
          ),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    cornerRadius: androidx.compose.ui.unit.Dp,
    isDark: Boolean,
    content: @Composable () -> Unit
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS

  FrostedGlassCard(
      accentColor = MaterialTheme.colorScheme.primary,
      cornerRadius = cornerRadius,
      isDark = isDark,
      designStyle = designStyle,
      modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(if (isLiquidGlass) CircleShape else RoundedCornerShape(12.dp))
                .background(
                    if (isLiquidGlass) {
                      tokens.glassFillTop.copy(alpha = if (isDark) 0.20f else 0.72f)
                    } else {
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    }
                )
                .then(
                    if (isLiquidGlass) {
                      Modifier.border(1.dp, tokens.glassBorderTop, CircleShape)
                    } else {
                      Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
          Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
          )
        }
        Column {
          Text(
              text = title,
              style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
              )
          )
          Text(
              text = subtitle,
              style = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      content()
    }
  }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val pillCorner by animateDpAsState(
      targetValue = if (selected || isLiquidGlass) 50.dp else 14.dp,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
      label = "pill_corner"
  )

  Surface(
      onClick = onClick,
      shape = RoundedCornerShape(pillCorner),
      color = when {
        selected && isLiquidGlass -> tokens.glassFillTop
        selected -> MaterialTheme.colorScheme.primary
        isLiquidGlass -> tokens.glassFillBottom
        else -> tokens.surfaceContainerHigh
      },
      border = if (isLiquidGlass) {
        BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else tokens.glassBorderTop
        )
      } else {
        null
      },
      modifier = modifier
  ) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.5.sp,
            color = when {
              selected && !isLiquidGlass -> MaterialTheme.colorScheme.onPrimary
              selected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        ),
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 9.dp)
    )
  }
}

private fun getAppSigningSha1(context: Context): String {
  return try {
    val sigBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val info = context.packageManager.getPackageInfo(
          context.packageName,
          PackageManager.GET_SIGNING_CERTIFICATES
      )
      info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
    } else {
      @Suppress("DEPRECATION")
      val info = context.packageManager.getPackageInfo(
          context.packageName,
          PackageManager.GET_SIGNATURES
      )
      @Suppress("DEPRECATION")
      info.signatures?.firstOrNull()?.toByteArray()
    }
    if (sigBytes == null) {
      "Unavailable"
    } else {
      MessageDigest.getInstance("SHA-1")
          .digest(sigBytes)
          .joinToString(":") { "%02X".format(it) }
    }
  } catch (_: Exception) {
    "Unavailable"
  }
}
