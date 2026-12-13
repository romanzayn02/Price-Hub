package com.rzlabs.pricehub.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rzlabs.pricehub.model.AccentPreset
import com.rzlabs.pricehub.model.AppThemeStyle
import com.rzlabs.pricehub.model.GroupSortOption
import com.rzlabs.pricehub.model.RoundingRule
import com.rzlabs.pricehub.model.SortOption
import com.rzlabs.pricehub.model.UiDesignStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "prism_sync_prefs")

data class SyncSettings(
    val shopTitle: String = "Price Hub",
    val themeStyle: AppThemeStyle = AppThemeStyle.LIGHT_FROST,
    val designStyle: UiDesignStyle = UiDesignStyle.M3_EXPRESSIVE,
    val accentPreset: AccentPreset = AccentPreset.OCEAN_BLUE,
    val showColorBlobs: Boolean = true,
    val phoneMarginPercent: Int = 10,
    val accessoryMarginPercent: Int = 20,
    val roundingRule: RoundingRule = RoundingRule.CEIL_10,
    val brandGridColumns: Int = 2,
    val productGridColumns: Int = 1,
    val cardCornerRadiusDp: Int = 18,
    val hideBuyingCostInDetails: Boolean = false,
    val currencySymbol: String = "৳",
    val defaultSortOption: SortOption = SortOption.PRICE_ASC,
    val brandSortOption: GroupSortOption = GroupSortOption.QUANTITY_DESC,
    val googleDocId: String = "",
    val googleDocTitle: String = "Price Hub - Catalog",
    val signedInEmail: String = "",
    val oauthAccessToken: String = "",
    val lastSyncedTimestamp: Long = 0L,
    val lastSyncMessage: String = "Ready to sync with Google Docs",
    val autoSyncOnEdit: Boolean = true,
    val hasPendingLocalChanges: Boolean = false
)

class SyncPreferences(private val context: Context) {
  companion object {
    private val KEY_SHOP_TITLE = stringPreferencesKey("shop_title")
    private val KEY_THEME_STYLE = stringPreferencesKey("theme_style")
    private val KEY_DESIGN_STYLE = stringPreferencesKey("ui_design_style")
    private val KEY_ACCENT_PRESET = stringPreferencesKey("accent_preset")
    private val KEY_SHOW_COLOR_BLOBS = booleanPreferencesKey("show_color_blobs")
    private val KEY_PHONE_MARGIN = intPreferencesKey("phone_margin_percent")
    private val KEY_ACCESSORY_MARGIN = intPreferencesKey("accessory_margin_percent")
    private val KEY_ROUNDING_RULE = stringPreferencesKey("rounding_rule")
    private val KEY_BRAND_GRID_COLS = intPreferencesKey("brand_grid_cols")
    private val KEY_PRODUCT_GRID_COLS = intPreferencesKey("product_grid_cols")
    private val KEY_CARD_CORNER_DP = intPreferencesKey("card_corner_dp")
    private val KEY_HIDE_BUYING_IN_DETAILS = booleanPreferencesKey("hide_buying_in_details")
    private val KEY_CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    private val KEY_DEFAULT_SORT = stringPreferencesKey("default_sort")
    private val KEY_BRAND_SORT = stringPreferencesKey("brand_sort")

    private val KEY_GOOGLE_DOC_ID = stringPreferencesKey("google_doc_id")
    private val KEY_GOOGLE_DOC_TITLE = stringPreferencesKey("google_doc_title")
    private val KEY_SIGNED_IN_EMAIL = stringPreferencesKey("signed_in_email")
    private val KEY_OAUTH_ACCESS_TOKEN = stringPreferencesKey("oauth_access_token")
    private val KEY_LAST_SYNCED_TS = longPreferencesKey("last_synced_ts")
    private val KEY_LAST_SYNC_MSG = stringPreferencesKey("last_sync_msg")
    private val KEY_AUTO_SYNC = booleanPreferencesKey("auto_sync_on_edit")
    private val KEY_HAS_PENDING_LOCAL_CHANGES = booleanPreferencesKey("has_pending_local_changes")

    fun extractDocumentId(input: String): String {
      val trimmed = input.trim()
      val regex = Regex("""/document/d/([a-zA-Z0-9_-]+)""")
      val match = regex.find(trimmed)
      if (match != null) {
        return match.groupValues[1]
      }
      return trimmed.substringBefore("/").substringBefore("?").trim()
    }
  }

  val settingsFlow: Flow<SyncSettings> = context.dataStore.data.map { prefs ->
    val rawTitle = prefs[KEY_SHOP_TITLE] ?: "Price Hub"
    val cleanTitle = if (rawTitle == "Prism Price Hub") "Price Hub" else rawTitle
    SyncSettings(
        shopTitle = cleanTitle,
        themeStyle = AppThemeStyle.fromKey(prefs[KEY_THEME_STYLE] ?: AppThemeStyle.LIGHT_FROST.key),
        designStyle = UiDesignStyle.fromKey(prefs[KEY_DESIGN_STYLE] ?: UiDesignStyle.M3_EXPRESSIVE.key),
        accentPreset = AccentPreset.fromKey(prefs[KEY_ACCENT_PRESET] ?: AccentPreset.OCEAN_BLUE.key),
        showColorBlobs = prefs[KEY_SHOW_COLOR_BLOBS] ?: true,
        phoneMarginPercent = prefs[KEY_PHONE_MARGIN] ?: 10,
        accessoryMarginPercent = prefs[KEY_ACCESSORY_MARGIN] ?: 20,
        roundingRule = RoundingRule.fromKey(prefs[KEY_ROUNDING_RULE] ?: RoundingRule.CEIL_10.key),
        brandGridColumns = (prefs[KEY_BRAND_GRID_COLS] ?: 2).coerceIn(1, 3),
        productGridColumns = (prefs[KEY_PRODUCT_GRID_COLS] ?: 1).coerceIn(1, 2),
        cardCornerRadiusDp = (prefs[KEY_CARD_CORNER_DP] ?: 18).coerceIn(8, 28),
        hideBuyingCostInDetails = prefs[KEY_HIDE_BUYING_IN_DETAILS] ?: false,
        currencySymbol = prefs[KEY_CURRENCY_SYMBOL] ?: "৳",
        defaultSortOption = SortOption.fromKey(prefs[KEY_DEFAULT_SORT] ?: SortOption.PRICE_ASC.key),
        brandSortOption = GroupSortOption.fromKey(prefs[KEY_BRAND_SORT] ?: GroupSortOption.QUANTITY_DESC.key),
        googleDocId = prefs[KEY_GOOGLE_DOC_ID] ?: "",
        googleDocTitle = prefs[KEY_GOOGLE_DOC_TITLE] ?: "Price Hub - Catalog",
        signedInEmail = prefs[KEY_SIGNED_IN_EMAIL] ?: "",
        oauthAccessToken = TokenCipher.decrypt(prefs[KEY_OAUTH_ACCESS_TOKEN] ?: ""),
        lastSyncedTimestamp = prefs[KEY_LAST_SYNCED_TS] ?: 0L,
        lastSyncMessage = prefs[KEY_LAST_SYNC_MSG] ?: "Ready to sync with Google Docs",
        autoSyncOnEdit = prefs[KEY_AUTO_SYNC] ?: true,
        hasPendingLocalChanges = prefs[KEY_HAS_PENDING_LOCAL_CHANGES] ?: false
    )
  }

  suspend fun updateShopTitle(title: String) {
    context.dataStore.edit { prefs ->
      prefs[KEY_SHOP_TITLE] = title.ifBlank { "Price Hub" }
    }
  }

  suspend fun updateThemeStyle(style: AppThemeStyle) {
    context.dataStore.edit { prefs ->
      prefs[KEY_THEME_STYLE] = style.key
    }
  }

  suspend fun updateDesignStyle(style: UiDesignStyle) {
    context.dataStore.edit { prefs ->
      prefs[KEY_DESIGN_STYLE] = style.key
    }
  }

  suspend fun updateAccentPreset(preset: AccentPreset) {
    context.dataStore.edit { prefs ->
      prefs[KEY_ACCENT_PRESET] = preset.key
    }
  }

  suspend fun updateShowColorBlobs(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[KEY_SHOW_COLOR_BLOBS] = enabled
    }
  }

  suspend fun updateProfitRules(
      phoneMargin: Int,
      accessoryMargin: Int,
      roundingRule: RoundingRule
  ) {
    context.dataStore.edit { prefs ->
      prefs[KEY_PHONE_MARGIN] = phoneMargin.coerceIn(0, 500)
      prefs[KEY_ACCESSORY_MARGIN] = accessoryMargin.coerceIn(0, 500)
      prefs[KEY_ROUNDING_RULE] = roundingRule.key
    }
  }

  suspend fun updateLayoutPreferences(
      brandCols: Int,
      productCols: Int,
      cornerRadiusDp: Int
  ) {
    context.dataStore.edit { prefs ->
      prefs[KEY_BRAND_GRID_COLS] = brandCols.coerceIn(1, 3)
      prefs[KEY_PRODUCT_GRID_COLS] = productCols.coerceIn(1, 2)
      prefs[KEY_CARD_CORNER_DP] = cornerRadiusDp.coerceIn(8, 28)
    }
  }

  suspend fun setHideBuyingCostInDetails(hide: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[KEY_HIDE_BUYING_IN_DETAILS] = hide
    }
  }

  suspend fun setCurrencySymbol(symbol: String) {
    context.dataStore.edit { prefs ->
      prefs[KEY_CURRENCY_SYMBOL] = symbol
    }
  }

  suspend fun setDefaultSortOption(option: SortOption) {
    context.dataStore.edit { prefs ->
      prefs[KEY_DEFAULT_SORT] = option.key
    }
  }

  suspend fun setBrandSortOption(option: GroupSortOption) {
    context.dataStore.edit { prefs ->
      prefs[KEY_BRAND_SORT] = option.key
    }
  }

  suspend fun updateGoogleDocLink(rawInput: String, title: String? = null) {
    val docId = extractDocumentId(rawInput)
    context.dataStore.edit { prefs ->
      prefs[KEY_GOOGLE_DOC_ID] = docId
      if (!title.isNullOrBlank()) {
        prefs[KEY_GOOGLE_DOC_TITLE] = title
      }
    }
  }

  suspend fun updateSignedInAccount(email: String) {
    context.dataStore.edit { prefs ->
      prefs[KEY_SIGNED_IN_EMAIL] = email.trim()
    }
  }

  suspend fun updateAccessToken(token: String) {
    val clean = token.trim()
    val stored = if (clean.isEmpty()) "" else TokenCipher.encrypt(clean)
    context.dataStore.edit { prefs ->
      prefs[KEY_OAUTH_ACCESS_TOKEN] = stored
    }
  }

  suspend fun recordSyncStatus(message: String, timestamp: Long = System.currentTimeMillis()) {
    context.dataStore.edit { prefs ->
      prefs[KEY_LAST_SYNC_MSG] = message
      if (timestamp > 0L) {
        prefs[KEY_LAST_SYNCED_TS] = timestamp
      }
    }
  }

  suspend fun setAutoSync(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[KEY_AUTO_SYNC] = enabled
    }
  }

  suspend fun setHasPendingLocalChanges(pending: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[KEY_HAS_PENDING_LOCAL_CHANGES] = pending
    }
  }
}
