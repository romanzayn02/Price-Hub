package com.rzlabs.pricehub.data

import android.content.Context
import com.rzlabs.pricehub.model.CatalogJsonSerializer
import com.rzlabs.pricehub.model.PricingCalculator
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.ProductType
import com.rzlabs.pricehub.model.RoundingRule
import com.rzlabs.pricehub.network.DocsSyncClient
import com.rzlabs.pricehub.network.GoogleDocFileSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SyncOutcome(
    val itemCount: Int,
    val docTitle: String,
    val changedLocally: Boolean,
    val message: String
)

class CatalogRepository(
    private val context: Context,
    private val productDao: ProductDao,
    val syncPreferences: SyncPreferences,
    private val docsSyncService: DocsSyncClient
) {
  private val syncMutex = Mutex()
  private var skipAutoPullUntilManualSync: Boolean = false

  val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()
  val syncSettings: Flow<SyncSettings> = syncPreferences.settingsFlow

  private val tokenRefreshedHandler: suspend (String) -> Unit = { newToken ->
    syncPreferences.updateAccessToken(newToken)
  }

  suspend fun importFromCustomJson(rawJson: String, mergeWithExisting: Boolean = false): Result<Int> =
      withContext(Dispatchers.IO) {
        syncMutex.withLock {
          try {
            val parsed = CatalogJsonSerializer.parseCatalogJson(rawJson)
            if (parsed.isEmpty()) {
              return@withLock Result.failure(
                  IllegalArgumentException("No valid phones or accessories found in the provided JSON.")
              )
            }
            skipAutoPullUntilManualSync = false
            if (mergeWithExisting) {
              productDao.upsertAll(parsed)
            } else {
              productDao.replaceAllProducts(parsed)
            }
            syncPreferences.setHasPendingLocalChanges(true)
            syncPreferences.recordSyncStatus("Imported ${parsed.size} items from JSON")
            pushLocalSnapshotToDocLocked(forcePush = false)
            Result.success(parsed.size)
          } catch (e: Exception) {
            Result.failure(e)
          }
        }
      }

  suspend fun recalculateAllPricesWithRules(
      phoneMargin: Int,
      accessoryMargin: Int,
      roundingRule: RoundingRule
  ): Int = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      val settings = syncPreferences.settingsFlow.first()
      if (!settings.hasPendingLocalChanges && !skipAutoPullUntilManualSync && settings.autoSyncOnEdit) {
        pullRemoteCatalogSnapshotLocked()?.let { (_, remoteProducts) ->
          if (remoteProducts.isNotEmpty()) {
            productDao.replaceAllProducts(remoteProducts)
          }
        }
      }
      val current = productDao.getAllProductsSnapshot()
      val now = System.currentTimeMillis()
      val updated = current.map { item ->
        val pType = item.productType
        val margin = if (pType == ProductType.PHONE) phoneMargin else accessoryMargin
        val newSelling = PricingCalculator.calculateSellingPrice(
            buyingPrice = item.buyingPrice,
            type = pType,
            customMarginPercent = margin,
            roundingRule = roundingRule
        )
        item.copy(sellingPrice = newSelling, updatedAt = now)
      }
      productDao.replaceAllProducts(updated)
      syncPreferences.setHasPendingLocalChanges(true)
      pushLocalSnapshotToDocLocked(forcePush = false)
      updated.size
    }
  }

  suspend fun exportCurrentCatalogJson(): String = withContext(Dispatchers.IO) {
    val snapshot = productDao.getAllProductsSnapshot()
    CatalogJsonSerializer.serializeCatalogToJson(snapshot)
  }

  /**
   * Saves a product locally immediately and pushes the updated catalog to Google Docs when autoSyncOnEdit is enabled.
   * Also merges with any concurrent remote changes if no previous local changes were pending.
   */
  suspend fun saveProduct(product: ProductEntity): Result<Boolean> = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      try {
        skipAutoPullUntilManualSync = false
        val settingsBefore = syncPreferences.settingsFlow.first()
        val oldLocalSnapshot = productDao.getAllProductsSnapshot()
        val previousItem = oldLocalSnapshot.firstOrNull { it.id == product.id }

        // 1. Apply change locally right away so the UI reflects the new price immediately
        val duplicateByNaturalKey = oldLocalSnapshot.firstOrNull {
          it.id != product.id && matchesNaturalKey(it, product)
        }
        if (duplicateByNaturalKey != null) {
          productDao.deleteProductById(duplicateByNaturalKey.id)
        }
        productDao.upsertProduct(product)
        syncPreferences.setHasPendingLocalChanges(true)

        // 2. If there were no unpushed local edits before this one and auto-sync is enabled, pull remote first and merge our edit on top
        if (!settingsBefore.hasPendingLocalChanges && settingsBefore.autoSyncOnEdit) {
          val remotePair = pullRemoteCatalogSnapshotLocked()
          if (remotePair != null && remotePair.second.isNotEmpty()) {
            val remoteList = remotePair.second
            val filteredRemote = remoteList.filterNot { remoteItem ->
              remoteItem.id == product.id ||
                  matchesNaturalKey(remoteItem, product) ||
                  (previousItem != null && matchesNaturalKey(remoteItem, previousItem))
            }
            val merged = filteredRemote + product
            productDao.replaceAllProducts(merged)
          }
        }

        // 3. Push the updated catalog to Google Docs if autoSyncOnEdit is enabled
        val pushRes = pushLocalSnapshotToDocLocked(forcePush = false)
        pushRes.fold(
            onSuccess = { pushed -> Result.success(pushed) },
            onFailure = { err -> Result.failure(err) }
        )
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
  }

  suspend fun deleteProduct(id: String): Result<Boolean> = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      try {
        skipAutoPullUntilManualSync = false
        val settingsBefore = syncPreferences.settingsFlow.first()
        val oldLocalSnapshot = productDao.getAllProductsSnapshot()
        val target = oldLocalSnapshot.firstOrNull { it.id == id }

        productDao.deleteProductById(id)
        if (target != null) {
          oldLocalSnapshot.filter { matchesNaturalKey(it, target) }.forEach {
            productDao.deleteProductById(it.id)
          }
        }
        syncPreferences.setHasPendingLocalChanges(true)

        if (!settingsBefore.hasPendingLocalChanges && settingsBefore.autoSyncOnEdit) {
          val remotePair = pullRemoteCatalogSnapshotLocked()
          if (remotePair != null && remotePair.second.isNotEmpty()) {
            val filteredRemote = remotePair.second.filterNot { remoteItem ->
              remoteItem.id == id || (target != null && matchesNaturalKey(remoteItem, target))
            }
            productDao.replaceAllProducts(filteredRemote)
          }
        }

        val pushRes = pushLocalSnapshotToDocLocked(forcePush = false)
        pushRes.fold(
            onSuccess = { pushed -> Result.success(pushed) },
            onFailure = { err -> Result.failure(err) }
        )
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
  }

  suspend fun clearAllLocalProducts() = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      productDao.deleteAllProducts()
      skipAutoPullUntilManualSync = true
      syncPreferences.setHasPendingLocalChanges(false)
      syncPreferences.recordSyncStatus("Cleared local database (0 items)")
    }
  }

  /**
   * Smart two-way sync invoked by the top-bar Sync button, app resume, and periodic foreground sync.
   * - Respects clearAllLocalProducts() on background sync until user explicitly triggers sync/pull/edit.
   * - If hasPendingLocalChanges is true, pushes local edits (even if empty) instead of overwriting them,
   *   or defers push during background sync when autoSyncOnEdit is false.
   * - Never overwrites a linked Google Doc on pull failure.
   */
  suspend fun syncNow(manualTrigger: Boolean): Result<SyncOutcome> = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      var settings = refreshAndGetSettingsLocked()

      if (manualTrigger) {
        skipAutoPullUntilManualSync = false
      } else if (skipAutoPullUntilManualSync) {
        return@withLock Result.success(
            SyncOutcome(
                itemCount = 0,
                docTitle = settings.googleDocTitle,
                changedLocally = false,
                message = "Local data cleared"
            )
        )
      }

      var targetDocId = settings.googleDocId.trim()

      // Step 1: If no Doc ID is linked yet, try auto-discovering a matching catalog doc in Drive
      if (targetDocId.isBlank() && settings.oauthAccessToken.isNotBlank()) {
        val discovered = docsSyncService.findExistingCatalogDoc(
            accessToken = settings.oauthAccessToken,
            signedInEmail = settings.signedInEmail,
            onTokenRefreshed = tokenRefreshedHandler
        )
        if (discovered != null) {
          targetDocId = discovered.id
          syncPreferences.updateGoogleDocLink(discovered.id, discovered.name)
          settings = syncPreferences.settingsFlow.first()
        } else if (manualTrigger) {
          val snapshot = productDao.getAllProductsSnapshot()
          if (snapshot.isEmpty()) {
            return@withLock Result.failure(
                IllegalStateException(
                    "No existing Price Hub / Catalog Google Doc found in your Drive or Shared with me. Open Settings to pick your shared Doc, paste its link, or create a new Doc."
                )
            )
          }
          val json = CatalogJsonSerializer.serializeCatalogToJson(snapshot)
          val createdRes = docsSyncService.createNewGoogleDocWithCatalog(
              accessToken = settings.oauthAccessToken,
              title = "${settings.shopTitle} - Catalog",
              catalogJson = json,
              signedInEmail = settings.signedInEmail,
              onTokenRefreshed = tokenRefreshedHandler
          )
          return@withLock createdRes.map { created ->
            syncPreferences.updateGoogleDocLink(created.id, created.name)
            syncPreferences.setHasPendingLocalChanges(false)
            val msg = "Created & synced Google Doc \"${created.name}\" (${snapshot.size} items)"
            syncPreferences.recordSyncStatus(msg)
            SyncOutcome(
                itemCount = snapshot.size,
                docTitle = created.name,
                changedLocally = true,
                message = msg
            )
          }
        }
      }

      if (targetDocId.isBlank()) {
        return@withLock Result.failure(
            IllegalStateException("Connect Google Docs or paste a Google Doc link in Settings to sync.")
        )
      }

      // Step 2: If there are unpushed local edits, push them (never fall through to pull and overwrite!)
      if (settings.hasPendingLocalChanges) {
        val localSnapshot = productDao.getAllProductsSnapshot()
        if (!manualTrigger && !settings.autoSyncOnEdit) {
          return@withLock Result.success(
              SyncOutcome(
                  itemCount = localSnapshot.size,
                  docTitle = settings.googleDocTitle,
                  changedLocally = false,
                  message = "Local changes pending manual sync"
              )
          )
        }
        if (settings.oauthAccessToken.isNotBlank()) {
          val json = CatalogJsonSerializer.serializeCatalogToJson(localSnapshot)
          val pushRes = docsSyncService.pushJsonToGoogleDoc(
              accessToken = settings.oauthAccessToken,
              rawDocIdOrUrl = targetDocId,
              catalogJson = json,
              signedInEmail = settings.signedInEmail,
              onTokenRefreshed = tokenRefreshedHandler
          )
          if (pushRes.isSuccess) {
            val docTitle = pushRes.getOrDefault(settings.googleDocTitle)
            syncPreferences.setHasPendingLocalChanges(false)
            syncPreferences.updateGoogleDocLink(targetDocId, docTitle)
            val msg = "Saved & synced ${localSnapshot.size} items to \"$docTitle\""
            syncPreferences.recordSyncStatus(msg)
            return@withLock Result.success(
                SyncOutcome(
                    itemCount = localSnapshot.size,
                    docTitle = docTitle,
                    changedLocally = false,
                    message = msg
                )
            )
          } else {
            val err = pushRes.exceptionOrNull() ?: IllegalStateException("Pending local changes waiting for push")
            return@withLock Result.failure(err)
          }
        } else {
          return@withLock if (manualTrigger) {
            Result.failure(
                IllegalStateException("Authorize Google Docs write access to save your price edits to Google Docs.")
            )
          } else {
            Result.failure(
                IllegalStateException("Waiting for Google Docs authorization to push local edits.")
            )
          }
        }
      }

      // Step 3: Pull latest content from the linked Google Doc
      val pullRes = docsSyncService.pullCatalogFromGoogleDoc(
          rawDocIdOrUrl = targetDocId,
          accessToken = settings.oauthAccessToken,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )

      pullRes.fold(
          onSuccess = { (docTitle, remoteProducts) ->
            val localSnapshot = productDao.getAllProductsSnapshot()
            val localFingerprint = CatalogJsonSerializer.computeCatalogFingerprint(localSnapshot)
            val remoteFingerprint = CatalogJsonSerializer.computeCatalogFingerprint(remoteProducts)
            val hasDiff = localFingerprint != remoteFingerprint

            if (hasDiff) {
              productDao.replaceAllProducts(remoteProducts)
            }
            syncPreferences.updateGoogleDocLink(targetDocId, docTitle)
            val msg = if (hasDiff) {
              "Updated ${remoteProducts.size} items from \"$docTitle\""
            } else {
              "In sync with \"$docTitle\" (${remoteProducts.size} items)"
            }
            syncPreferences.recordSyncStatus(msg)
            Result.success(
                SyncOutcome(
                    itemCount = remoteProducts.size,
                    docTitle = docTitle,
                    changedLocally = hasDiff,
                    message = msg
                )
            )
          },
          onFailure = { err ->
            if (manualTrigger) {
              syncPreferences.recordSyncStatus(
                  "Sync error: ${err.localizedMessage ?: "Failed"}",
                  timestamp = 0L
              )
            }
            Result.failure(err)
          }
      )
    }
  }

  suspend fun pullFromGoogleDoc(rawDocIdOrUrl: String): Result<Int> = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      val settings = refreshAndGetSettingsLocked()
      val targetDoc = rawDocIdOrUrl.ifBlank { settings.googleDocId }
      val result = docsSyncService.pullCatalogFromGoogleDoc(
          rawDocIdOrUrl = targetDoc,
          accessToken = settings.oauthAccessToken,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )
      result.fold(
          onSuccess = { (docTitle, products) ->
            skipAutoPullUntilManualSync = false
            productDao.replaceAllProducts(products)
            syncPreferences.setHasPendingLocalChanges(false)
            syncPreferences.updateGoogleDocLink(targetDoc, docTitle)
            syncPreferences.recordSyncStatus("Pulled ${products.size} products from \"$docTitle\"")
            Result.success(products.size)
          },
          onFailure = { error ->
            syncPreferences.recordSyncStatus(
                "Pull failed: ${error.localizedMessage ?: "Error"}",
                timestamp = 0L
            )
            Result.failure(error)
          }
      )
    }
  }

  suspend fun pushToGoogleDoc(rawDocIdOrUrl: String = ""): Result<Int> = withContext(Dispatchers.IO) {
    syncMutex.withLock {
      val settings = refreshAndGetSettingsLocked()
      val targetDoc = rawDocIdOrUrl.ifBlank { settings.googleDocId }
      val snapshot = productDao.getAllProductsSnapshot()
      val json = CatalogJsonSerializer.serializeCatalogToJson(snapshot)

      val result = docsSyncService.pushJsonToGoogleDoc(
          accessToken = settings.oauthAccessToken,
          rawDocIdOrUrl = targetDoc,
          catalogJson = json,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )
      result.fold(
          onSuccess = { docTitle ->
            skipAutoPullUntilManualSync = false
            syncPreferences.setHasPendingLocalChanges(false)
            syncPreferences.updateGoogleDocLink(targetDoc, docTitle)
            syncPreferences.recordSyncStatus("Pushed ${snapshot.size} products to \"$docTitle\"")
            Result.success(snapshot.size)
          },
          onFailure = { error ->
            syncPreferences.recordSyncStatus(
                "Push failed: ${error.localizedMessage ?: "Error"}",
                timestamp = 0L
            )
            Result.failure(error)
          }
      )
    }
  }

  suspend fun createNewGoogleDocAndPush(title: String): Result<GoogleDocFileSummary> =
      withContext(Dispatchers.IO) {
        syncMutex.withLock {
          val settings = refreshAndGetSettingsLocked()
          val snapshot = productDao.getAllProductsSnapshot()
          val json = CatalogJsonSerializer.serializeCatalogToJson(snapshot)

          val result = docsSyncService.createNewGoogleDocWithCatalog(
              accessToken = settings.oauthAccessToken,
              title = title,
              catalogJson = json,
              signedInEmail = settings.signedInEmail,
              onTokenRefreshed = tokenRefreshedHandler
          )
          result.onSuccess { summary ->
            skipAutoPullUntilManualSync = false
            syncPreferences.setHasPendingLocalChanges(false)
            syncPreferences.updateGoogleDocLink(summary.id, summary.name)
            syncPreferences.recordSyncStatus("Created & synced \"${summary.name}\" (${snapshot.size} items)")
          }.onFailure { error ->
            syncPreferences.recordSyncStatus(
                "Create Doc failed: ${error.localizedMessage ?: "Error"}",
                timestamp = 0L
            )
          }
        }
      }

  suspend fun listRecentGoogleDocs(): Result<List<GoogleDocFileSummary>> =
      withContext(Dispatchers.IO) {
        val settings = refreshAndGetSettingsLocked()
        docsSyncService.listUserGoogleDocs(
            accessToken = settings.oauthAccessToken,
            signedInEmail = settings.signedInEmail,
            onTokenRefreshed = tokenRefreshedHandler
        )
      }

  private fun matchesNaturalKey(a: ProductEntity, b: ProductEntity): Boolean {
    return a.type.equals(b.type, ignoreCase = true) &&
        a.groupName.trim().equals(b.groupName.trim(), ignoreCase = true) &&
        a.title.trim().equals(b.title.trim(), ignoreCase = true)
  }

  private suspend fun refreshAndGetSettingsLocked(): SyncSettings {
    val current = syncPreferences.settingsFlow.first()
    val validToken = docsSyncService.getValidAccessToken(
        storedToken = current.oauthAccessToken,
        signedInEmail = current.signedInEmail
    )
    if (validToken.isNotBlank() && validToken != current.oauthAccessToken) {
      syncPreferences.updateAccessToken(validToken)
      return syncPreferences.settingsFlow.first()
    }
    return current
  }

  private suspend fun pullRemoteCatalogSnapshotLocked(): Pair<String, List<ProductEntity>>? {
    var settings = refreshAndGetSettingsLocked()
    if (settings.googleDocId.isBlank() && settings.oauthAccessToken.isNotBlank()) {
      val discovered = docsSyncService.findExistingCatalogDoc(
          accessToken = settings.oauthAccessToken,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )
      if (discovered != null) {
        syncPreferences.updateGoogleDocLink(discovered.id, discovered.name)
        settings = syncPreferences.settingsFlow.first()
      }
    }
    if (settings.googleDocId.isNotBlank()) {
      val pullRes = docsSyncService.pullCatalogFromGoogleDoc(
          rawDocIdOrUrl = settings.googleDocId,
          accessToken = settings.oauthAccessToken,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )
      pullRes.onSuccess { (docTitle, remoteProducts) ->
        syncPreferences.updateGoogleDocLink(settings.googleDocId, docTitle)
        return docTitle to remoteProducts
      }
    }
    return null
  }

  private suspend fun pushLocalSnapshotToDocLocked(forcePush: Boolean = false): Result<Boolean> {
    val settings = refreshAndGetSettingsLocked()
    if (!forcePush && !settings.autoSyncOnEdit) {
      return Result.success(false)
    }

    val snapshot = productDao.getAllProductsSnapshot()
    val json = CatalogJsonSerializer.serializeCatalogToJson(snapshot)

    if (settings.googleDocId.isNotBlank()) {
      if (settings.oauthAccessToken.isBlank()) {
        val msg = "Saved locally • Authorize Google Docs in Settings (or tap Sync) to write to Google Docs"
        syncPreferences.recordSyncStatus(msg, timestamp = 0L)
        return Result.failure(IllegalStateException(msg))
      }
      val pushRes = docsSyncService.pushJsonToGoogleDoc(
          accessToken = settings.oauthAccessToken,
          rawDocIdOrUrl = settings.googleDocId,
          catalogJson = json,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )
      return pushRes.fold(
          onSuccess = { docTitle ->
            syncPreferences.setHasPendingLocalChanges(false)
            syncPreferences.updateGoogleDocLink(settings.googleDocId, docTitle)
            syncPreferences.recordSyncStatus("Synced ${snapshot.size} items with \"$docTitle\"")
            Result.success(true)
          },
          onFailure = { err ->
            val msg = "Saved locally • Google Doc push failed: ${err.localizedMessage ?: "Check permissions"}"
            syncPreferences.recordSyncStatus(msg, timestamp = 0L)
            Result.failure(IllegalStateException(msg, err))
          }
      )
    } else if (settings.oauthAccessToken.isNotBlank()) {
      val created = docsSyncService.createNewGoogleDocWithCatalog(
          accessToken = settings.oauthAccessToken,
          title = "${settings.shopTitle} - Catalog",
          catalogJson = json,
          signedInEmail = settings.signedInEmail,
          onTokenRefreshed = tokenRefreshedHandler
      )
      return created.fold(
          onSuccess = { summary ->
            syncPreferences.setHasPendingLocalChanges(false)
            syncPreferences.updateGoogleDocLink(summary.id, summary.name)
            syncPreferences.recordSyncStatus("Created & synced \"${summary.name}\" (${snapshot.size} items)")
            Result.success(true)
          },
          onFailure = { err ->
            Result.failure(err)
          }
      )
    }
    return Result.success(false)
  }
}
