package com.rzlabs.pricehub.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rzlabs.pricehub.data.AppDatabase
import com.rzlabs.pricehub.data.CatalogRepository
import com.rzlabs.pricehub.data.SyncPreferences
import com.rzlabs.pricehub.data.SyncSettings
import com.rzlabs.pricehub.model.AccentPreset
import com.rzlabs.pricehub.model.AppThemeStyle
import com.rzlabs.pricehub.model.GroupSortOption
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.ProductType
import com.rzlabs.pricehub.model.RoundingRule
import com.rzlabs.pricehub.model.SortOption
import com.rzlabs.pricehub.model.UiDesignStyle
import com.rzlabs.pricehub.network.GoogleDocFileSummary
import com.rzlabs.pricehub.network.GoogleDocsSyncService
import com.rzlabs.pricehub.network.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class CatalogTab(val title: String, val productType: ProductType) {
  PHONES("Phones", ProductType.PHONE),
  ACCESSORIES("Accessories", ProductType.ACCESSORY)
}

data class CatalogUiState(
    val allProducts: List<ProductEntity> = emptyList(),
    val selectedTab: CatalogTab = CatalogTab.PHONES,
    val selectedGroup: String? = null,
    val searchQuery: String = "",
    val sortOptionOverride: SortOption? = null,
    val groupsWithCounts: List<Pair<String, Int>> = emptyList(),
    val displayedProducts: List<ProductEntity> = emptyList(),
    val existingPhoneBrands: List<String> = emptyList(),
    val existingAccessoryCategories: List<String> = emptyList(),
    val syncSettings: SyncSettings = SyncSettings(),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val statusBannerMessage: String? = null,
    val statusBannerId: Long = 0L,
    val statusBannerIsError: Boolean = false,
    val lastSyncSuccessPulseAt: Long = 0L,
    val recentDriveDocs: List<GoogleDocFileSummary> = emptyList(),
    val totalPhonesCount: Int = 0,
    val totalAccessoriesCount: Int = 0
) {
  val effectiveSortOption: SortOption
    get() = sortOptionOverride ?: syncSettings.defaultSortOption
}

private data class FilterParams(
    val tab: CatalogTab = CatalogTab.PHONES,
    val selectedGroup: String? = null,
    val query: String = "",
    val sortOverride: SortOption? = null
)

private data class TransientSyncUiState(
    val isSyncing: Boolean = false,
    val statusBannerMessage: String? = null,
    val statusBannerId: Long = 0L,
    val statusBannerIsError: Boolean = false,
    val lastSyncSuccessPulseAt: Long = 0L,
    val recentDriveDocs: List<GoogleDocFileSummary> = emptyList()
)

private data class CatalogProjection(
    val allProducts: List<ProductEntity> = emptyList(),
    val selectedTab: CatalogTab = CatalogTab.PHONES,
    val selectedGroup: String? = null,
    val searchQuery: String = "",
    val sortOptionOverride: SortOption? = null,
    val groupsWithCounts: List<Pair<String, Int>> = emptyList(),
    val displayedProducts: List<ProductEntity> = emptyList(),
    val existingPhoneBrands: List<String> = emptyList(),
    val existingAccessoryCategories: List<String> = emptyList(),
    val syncSettings: SyncSettings = SyncSettings(),
    val totalPhonesCount: Int = 0,
    val totalAccessoriesCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModel(application: Application) : AndroidViewModel(application) {
  private val database = AppDatabase.getDatabase(application)
  private val syncPreferences = SyncPreferences(application)
  private val docsSyncService = GoogleDocsSyncService(application)
  private val networkMonitor = NetworkMonitor(application)

  val repository = CatalogRepository(
      context = application,
      productDao = database.productDao(),
      syncPreferences = syncPreferences,
      docsSyncService = docsSyncService
  )

  private val filterParamsFlow = MutableStateFlow(FilterParams())
  private val transientStateFlow = MutableStateFlow(TransientSyncUiState())
  private val isForegroundFlow = MutableStateFlow(false)

  private val catalogProjectionFlow = combine(
      repository.allProducts,
      repository.syncSettings,
      filterParamsFlow
  ) { products, settings, filters ->
    val phones = products.filter { it.productType == ProductType.PHONE }
    val accessories = products.filter { it.productType == ProductType.ACCESSORY }

    val phonesByGroup = groupCaseInsensitively(phones)
    val accessoriesByGroup = groupCaseInsensitively(accessories)

    val phoneBrands = phonesByGroup.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, List<ProductEntity>>> { it.value.size }
                .thenBy { it.key.lowercase() }
        )
        .map { it.key }
    val accessoryCategories = accessoriesByGroup.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, List<ProductEntity>>> { it.value.size }
                .thenBy { it.key.lowercase() }
        )
        .map { it.key }

    val tabProducts = when (filters.tab) {
      CatalogTab.PHONES -> phones
      CatalogTab.ACCESSORIES -> accessories
    }
    val tabGroups = when (filters.tab) {
      CatalogTab.PHONES -> phonesByGroup
      CatalogTab.ACCESSORIES -> accessoriesByGroup
    }

    val rawGroupsWithCounts = tabGroups.map { (group, list) -> group to list.size }

    val groupsWithCounts = when (settings.brandSortOption) {
      GroupSortOption.QUANTITY_DESC ->
        rawGroupsWithCounts.sortedWith(
            compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() }
        )
      GroupSortOption.QUANTITY_ASC ->
        rawGroupsWithCounts.sortedWith(
            compareBy<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() }
        )
      GroupSortOption.NAME_ASC ->
        rawGroupsWithCounts.sortedBy { it.first.lowercase() }
      GroupSortOption.NAME_DESC ->
        rawGroupsWithCounts.sortedByDescending { it.first.lowercase() }
    }

    val activeSort = filters.sortOverride ?: settings.defaultSortOption
    val q = filters.query.trim().lowercase()

    val rawProductsToDisplay = when {
      q.isNotEmpty() -> {
        val searchPool = if (filters.selectedGroup != null) {
          tabProducts.filter { it.groupName.trim().equals(filters.selectedGroup.trim(), ignoreCase = true) }
        } else {
          products
        }
        val tokens = q.split(" ").filter { it.isNotBlank() }
        searchPool.filter { item ->
          val searchable = "${item.groupName} ${item.title} ${item.sellingPrice}".lowercase()
          tokens.all { token -> searchable.contains(token) }
        }
      }
      filters.selectedGroup != null -> {
        tabProducts.filter { it.groupName.trim().equals(filters.selectedGroup.trim(), ignoreCase = true) }
      }
      else -> emptyList()
    }

    val sortedProducts = when (activeSort) {
      SortOption.PRICE_ASC -> rawProductsToDisplay.sortedWith(compareBy({ it.sellingPrice }, { it.title }))
      SortOption.PRICE_DESC -> rawProductsToDisplay.sortedWith(
          compareByDescending<ProductEntity> { it.sellingPrice }.thenBy { it.title }
      )
      SortOption.NAME_ASC -> rawProductsToDisplay.sortedBy { it.title.lowercase() }
      SortOption.PROFIT_DESC -> rawProductsToDisplay.sortedByDescending { it.profit }
      SortOption.RECENT -> rawProductsToDisplay.sortedByDescending { it.updatedAt }
    }

    CatalogProjection(
        allProducts = products,
        selectedTab = filters.tab,
        selectedGroup = filters.selectedGroup,
        searchQuery = filters.query,
        sortOptionOverride = filters.sortOverride,
        groupsWithCounts = groupsWithCounts,
        displayedProducts = sortedProducts,
        existingPhoneBrands = phoneBrands,
        existingAccessoryCategories = accessoryCategories,
        syncSettings = settings,
        totalPhonesCount = phones.size,
        totalAccessoriesCount = accessories.size
    )
  }.flowOn(Dispatchers.Default)

  val uiState: StateFlow<CatalogUiState> = combine(
      catalogProjectionFlow,
      transientStateFlow,
      networkMonitor.isOnlineFlow
  ) { projection, transient, isOnline ->
    CatalogUiState(
        allProducts = projection.allProducts,
        selectedTab = projection.selectedTab,
        selectedGroup = projection.selectedGroup,
        searchQuery = projection.searchQuery,
        sortOptionOverride = projection.sortOptionOverride,
        groupsWithCounts = projection.groupsWithCounts,
        displayedProducts = projection.displayedProducts,
        existingPhoneBrands = projection.existingPhoneBrands,
        existingAccessoryCategories = projection.existingAccessoryCategories,
        syncSettings = projection.syncSettings,
        isOnline = isOnline,
        isSyncing = transient.isSyncing,
        statusBannerMessage = transient.statusBannerMessage,
        statusBannerId = transient.statusBannerId,
        statusBannerIsError = transient.statusBannerIsError,
        lastSyncSuccessPulseAt = transient.lastSyncSuccessPulseAt,
        recentDriveDocs = transient.recentDriveDocs,
        totalPhonesCount = projection.totalPhonesCount,
        totalAccessoriesCount = projection.totalAccessoriesCount
    )
  }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = CatalogUiState(isOnline = networkMonitor.isCurrentlyOnline())
  )

  init {
    viewModelScope.launch {
      triggerBackgroundPullIfConfigured()
    }

    // Watch network transitions: when device comes back online in foreground, sync with Google Docs
    viewModelScope.launch {
      var wasOnline = networkMonitor.isCurrentlyOnline()
      networkMonitor.isOnlineFlow.collect { online ->
        if (online && !wasOnline && isForegroundFlow.value) {
          triggerBackgroundPullIfConfigured()
        }
        wasOnline = online
      }
    }

    // Foreground-only background two-way polling so edits made in Google Docs appear automatically
    // without draining battery or hitting rate limits while backgrounded.
    viewModelScope.launch {
      isForegroundFlow.collectLatest { foreground ->
        if (!foreground) return@collectLatest
        while (isActive) {
          delay(30_000L)
          if (networkMonitor.isCurrentlyOnline() && !transientStateFlow.value.isSyncing) {
            triggerBackgroundPullIfConfigured()
          }
        }
      }
    }
  }

  fun onAppResumed() {
    isForegroundFlow.value = true
    if (networkMonitor.isCurrentlyOnline() && !transientStateFlow.value.isSyncing) {
      viewModelScope.launch {
        triggerBackgroundPullIfConfigured()
      }
    }
  }

  fun onAppPaused() {
    isForegroundFlow.value = false
  }

  private fun groupCaseInsensitively(items: List<ProductEntity>): Map<String, List<ProductEntity>> {
    return items
        .groupBy { it.groupName.trim().lowercase() }
        .values
        .associate { groupItems ->
          val displayName = groupItems.firstOrNull { it.groupName.isNotBlank() }?.groupName?.trim() ?: "Other"
          displayName to groupItems
        }
  }

  private val nextToastId = AtomicLong(0L)

  private fun TransientSyncUiState.withToast(
      message: String,
      isError: Boolean = false,
      isSyncing: Boolean = this.isSyncing,
      markSynced: Boolean = false,
      recentDriveDocs: List<GoogleDocFileSummary> = this.recentDriveDocs
  ): TransientSyncUiState = copy(
      isSyncing = isSyncing,
      statusBannerMessage = message,
      statusBannerId = nextToastId.incrementAndGet(),
      statusBannerIsError = isError,
      lastSyncSuccessPulseAt = if (markSynced) System.currentTimeMillis() else this.lastSyncSuccessPulseAt,
      recentDriveDocs = recentDriveDocs
  )

  private suspend fun triggerBackgroundPullIfConfigured() {
    val settings = repository.syncSettings.first()
    if (settings.googleDocId.isBlank() && settings.oauthAccessToken.isBlank()) return
    val result = repository.syncNow(manualTrigger = false)
    result.onSuccess { outcome ->
      if (outcome.changedLocally) {
        transientStateFlow.update {
          it.withToast(
              message = "Synced latest updates from \"${outcome.docTitle}\"",
              markSynced = true
          )
        }
      }
    }
  }

  private fun ensureOnlineForEdit(): Boolean {
    if (!networkMonitor.isCurrentlyOnline()) {
      transientStateFlow.update {
        it.withToast(
            message = "Offline Mode: Connect to the internet to add, edit, or delete products.",
            isError = true
        )
      }
      return false
    }
    return true
  }

  fun showOfflineEditBlockedMessage() {
    transientStateFlow.update {
      it.withToast(
          message = "Offline Mode: Editing is disabled while offline.",
          isError = true
      )
    }
  }

  fun selectTab(tab: CatalogTab) {
    filterParamsFlow.update { it.copy(tab = tab, selectedGroup = null) }
  }

  fun openGroup(groupName: String?) {
    filterParamsFlow.update { it.copy(selectedGroup = groupName, query = "") }
  }

  fun updateSearchQuery(query: String) {
    filterParamsFlow.update { it.copy(query = query) }
  }

  fun updateSortOption(option: SortOption) {
    filterParamsFlow.update { it.copy(sortOverride = option) }
  }

  fun saveProduct(product: ProductEntity, onNeedsAuth: () -> Unit = {}) {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      transientStateFlow.update { it.copy(isSyncing = true) }
      val res = repository.saveProduct(product)
      val sym = uiState.value.syncSettings.currencySymbol
      res.fold(
          onSuccess = { syncedToCloud ->
            val suffix = if (syncedToCloud) " & saved to Google Docs" else ""
            transientStateFlow.update {
              it.withToast(
                  message = "Saved ${product.groupName} ${product.title} ($sym${product.sellingPrice})$suffix",
                  isSyncing = false,
                  markSynced = syncedToCloud
              )
            }
          },
          onFailure = { err ->
            transientStateFlow.update {
              it.withToast(
                  message = err.localizedMessage
                      ?: "Saved locally, but Google Docs sync failed",
                  isError = true,
                  isSyncing = false
              )
            }
            if (uiState.value.syncSettings.oauthAccessToken.isBlank()) {
              onNeedsAuth()
            }
          }
      )
    }
  }

  fun deleteProduct(id: String, onNeedsAuth: () -> Unit = {}) {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      transientStateFlow.update { it.copy(isSyncing = true) }
      val res = repository.deleteProduct(id)
      res.fold(
          onSuccess = { synced ->
            transientStateFlow.update {
              it.withToast(
                  message = if (synced) "Product deleted & synced to Google Docs" else "Product deleted",
                  isSyncing = false,
                  markSynced = synced
              )
            }
          },
          onFailure = { err ->
            transientStateFlow.update {
              it.withToast(
                  message = err.localizedMessage ?: "Deleted locally, but Google Docs sync failed",
                  isError = true,
                  isSyncing = false
              )
            }
            if (uiState.value.syncSettings.oauthAccessToken.isBlank()) {
              onNeedsAuth()
            }
          }
      )
    }
  }

  /**
   * Triggered by the Sync button next to the app name in the top bar.
   */
  fun syncNow(onNeedsSetup: () -> Unit = {}) {
    if (!networkMonitor.isCurrentlyOnline()) {
      transientStateFlow.update {
        it.withToast(
            message = "Offline: Connect to the internet to sync with Google Docs.",
            isError = true
        )
      }
      return
    }
    val settings = uiState.value.syncSettings
    if (settings.googleDocId.isBlank() && settings.oauthAccessToken.isBlank()) {
      onNeedsSetup()
      return
    }
    viewModelScope.launch {
      transientStateFlow.update {
        it.copy(isSyncing = true, statusBannerMessage = null, statusBannerIsError = false)
      }
      val result = repository.syncNow(manualTrigger = true)
      transientStateFlow.update { state ->
        result.fold(
            onSuccess = { outcome ->
              state.withToast(
                  message = outcome.message,
                  isSyncing = false,
                  markSynced = true
              )
            },
            onFailure = { err ->
              state.withToast(
                  message = err.localizedMessage ?: "Sync failed",
                  isError = true,
                  isSyncing = false
              )
            }
        )
      }
    }
  }

  // Settings Customization Actions
  fun updateShopTitle(title: String) {
    viewModelScope.launch { syncPreferences.updateShopTitle(title) }
  }

  fun updateThemeStyle(style: AppThemeStyle) {
    viewModelScope.launch { syncPreferences.updateThemeStyle(style) }
  }

  fun updateDesignStyle(style: UiDesignStyle) {
    viewModelScope.launch { syncPreferences.updateDesignStyle(style) }
  }

  fun updateAccentPreset(preset: AccentPreset) {
    viewModelScope.launch { syncPreferences.updateAccentPreset(preset) }
  }

  fun updateShowColorBlobs(enabled: Boolean) {
    viewModelScope.launch { syncPreferences.updateShowColorBlobs(enabled) }
  }

  fun updateProfitRules(phoneMargin: Int, accessoryMargin: Int, roundingRule: RoundingRule) {
    viewModelScope.launch {
      syncPreferences.updateProfitRules(phoneMargin, accessoryMargin, roundingRule)
    }
  }

  fun recalculateAllPrices(phoneMargin: Int, accessoryMargin: Int, roundingRule: RoundingRule) {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      transientStateFlow.update { it.copy(isSyncing = true) }
      syncPreferences.updateProfitRules(phoneMargin, accessoryMargin, roundingRule)
      val count = repository.recalculateAllPricesWithRules(phoneMargin, accessoryMargin, roundingRule)
      transientStateFlow.update {
        it.withToast(
            message = "Updated $count products with +$phoneMargin% / +$accessoryMargin% (${roundingRule.label})",
            isSyncing = false
        )
      }
    }
  }

  fun updateLayoutPreferences(brandCols: Int, productCols: Int, cornerRadiusDp: Int) {
    viewModelScope.launch {
      syncPreferences.updateLayoutPreferences(brandCols, productCols, cornerRadiusDp)
    }
  }

  fun updateHideBuyingInDetails(hide: Boolean) {
    viewModelScope.launch {
      syncPreferences.setHideBuyingCostInDetails(hide)
    }
  }

  fun setCurrencySymbol(symbol: String) {
    viewModelScope.launch { syncPreferences.setCurrencySymbol(symbol) }
  }

  fun setDefaultSortOption(option: SortOption) {
    viewModelScope.launch {
      syncPreferences.setDefaultSortOption(option)
      filterParamsFlow.update { it.copy(sortOverride = null) }
    }
  }

  fun setBrandSortOption(option: GroupSortOption) {
    viewModelScope.launch {
      syncPreferences.setBrandSortOption(option)
    }
  }

  fun setAutoSync(enabled: Boolean) {
    viewModelScope.launch { syncPreferences.setAutoSync(enabled) }
  }

  fun updateDocUrlOrId(rawInput: String) {
    viewModelScope.launch { syncPreferences.updateGoogleDocLink(rawInput) }
  }

  fun onGoogleAccountSignedIn(email: String) {
    viewModelScope.launch {
      syncPreferences.updateSignedInAccount(email)
      syncPreferences.recordSyncStatus("Signed in as $email")
      transientStateFlow.update {
        it.withToast("Signed in with Google ($email)")
      }
    }
  }

  fun onOAuthAccessTokenReceived(accessToken: String) {
    viewModelScope.launch {
      syncPreferences.updateAccessToken(accessToken)
      syncPreferences.recordSyncStatus("Google Docs & Drive authorized")
      transientStateFlow.update {
        it.withToast(
            message = "Google Docs connected! Syncing catalog…",
            isSyncing = true
        )
      }
      val docsResult = repository.listRecentGoogleDocs()
      docsResult.onSuccess { docs ->
        transientStateFlow.update { it.copy(recentDriveDocs = docs) }
      }
      val syncRes = repository.syncNow(manualTrigger = true)
      transientStateFlow.update { state ->
        syncRes.fold(
            onSuccess = { outcome ->
              state.withToast(
                  message = outcome.message,
                  isSyncing = false,
                  markSynced = true
              )
            },
            onFailure = { err ->
              state.withToast(
                  message = err.localizedMessage ?: "Connected, but sync failed",
                  isError = true,
                  isSyncing = false
              )
            }
        )
      }
    }
  }

  fun onOAuthError(message: String) {
    transientStateFlow.update { it.withToast(message, isError = true) }
  }

  fun listRecentDriveDocs() {
    viewModelScope.launch {
      transientStateFlow.update { it.copy(isSyncing = true) }
      val result = repository.listRecentGoogleDocs()
      transientStateFlow.update { state ->
        result.fold(
            onSuccess = { docs ->
              state.withToast(
                  message = "Found ${docs.size} Google Docs in your Drive",
                  isSyncing = false,
                  recentDriveDocs = docs
              )
            },
            onFailure = { err ->
              state.withToast(
                  message = err.localizedMessage ?: "Failed to list Google Docs",
                  isError = true,
                  isSyncing = false
              )
            }
        )
      }
    }
  }

  fun pullFromGoogleDoc(rawDocIdOrUrl: String) {
    if (!networkMonitor.isCurrentlyOnline()) {
      transientStateFlow.update {
        it.withToast(
            message = "Offline: Connect to the internet to pull from Google Docs.",
            isError = true
        )
      }
      return
    }
    viewModelScope.launch {
      transientStateFlow.update {
        it.copy(isSyncing = true, statusBannerMessage = null, statusBannerIsError = false)
      }
      val result = repository.pullFromGoogleDoc(rawDocIdOrUrl)
      transientStateFlow.update { state ->
        result.fold(
            onSuccess = { count ->
              state.withToast(
                  message = "Synced $count products from Google Doc!",
                  isSyncing = false,
                  markSynced = true
              )
            },
            onFailure = { err ->
              state.withToast(
                  message = err.localizedMessage ?: "Could not pull from Google Doc",
                  isError = true,
                  isSyncing = false
              )
            }
        )
      }
    }
  }

  fun pushToGoogleDoc(rawDocIdOrUrl: String) {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      transientStateFlow.update {
        it.copy(isSyncing = true, statusBannerMessage = null, statusBannerIsError = false)
      }
      val result = repository.pushToGoogleDoc(rawDocIdOrUrl)
      transientStateFlow.update { state ->
        result.fold(
            onSuccess = { count ->
              state.withToast(
                  message = "Pushed $count products to Google Doc!",
                  isSyncing = false,
                  markSynced = true
              )
            },
            onFailure = { err ->
              state.withToast(
                  message = err.localizedMessage ?: "Could not push to Google Doc",
                  isError = true,
                  isSyncing = false
              )
            }
        )
      }
    }
  }

  fun createNewGoogleDoc(title: String) {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      transientStateFlow.update {
        it.copy(isSyncing = true, statusBannerMessage = null, statusBannerIsError = false)
      }
      val result = repository.createNewGoogleDocAndPush(title)
      transientStateFlow.update { state ->
        result.fold(
            onSuccess = { doc ->
              state.withToast(
                  message = "Created Google Doc \"${doc.name}\" & synced catalog!",
                  isSyncing = false,
                  markSynced = true
              )
            },
            onFailure = { err ->
              state.withToast(
                  message = err.localizedMessage ?: "Failed to create Google Doc",
                  isError = true,
                  isSyncing = false
              )
            }
        )
      }
    }
  }

  fun importCustomJson(rawJson: String) {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      val result = repository.importFromCustomJson(rawJson)
      transientStateFlow.update { state ->
        result.fold(
            onSuccess = { count ->
              state.withToast("Imported $count products & synced!")
            },
            onFailure = { err ->
              state.withToast(err.localizedMessage ?: "Invalid JSON format", isError = true)
            }
        )
      }
    }
  }

  fun exportCatalogJson(onReady: (String) -> Unit) {
    viewModelScope.launch {
      val json = repository.exportCurrentCatalogJson()
      onReady(json)
    }
  }

  fun clearAllProducts() {
    if (!ensureOnlineForEdit()) return
    viewModelScope.launch {
      repository.clearAllLocalProducts()
      transientStateFlow.update {
        it.withToast("Cleared all local database items")
      }
    }
  }

  fun dismissStatusBanner() {
    transientStateFlow.update {
      it.copy(statusBannerMessage = null, statusBannerIsError = false)
    }
  }
}
