package com.rzlabs.pricehub

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.rzlabs.pricehub.data.AppDatabase
import com.rzlabs.pricehub.data.CatalogRepository
import com.rzlabs.pricehub.data.SyncPreferences
import com.rzlabs.pricehub.data.TokenCipher
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.ProductType
import com.rzlabs.pricehub.network.DocsSyncClient
import com.rzlabs.pricehub.network.GoogleDocFileSummary
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogRepositoryTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var syncPreferences: SyncPreferences
  private lateinit var fakeDocsClient: FakeDocsSyncClient
  private lateinit var repository: CatalogRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    syncPreferences = SyncPreferences(context)
    fakeDocsClient = FakeDocsSyncClient()
    repository = CatalogRepository(
        context = context,
        productDao = database.productDao(),
        syncPreferences = syncPreferences,
        docsSyncService = fakeDocsClient
    )
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun saveAndDelete_respectAutoSyncOnEditFalse() = runTest {
    syncPreferences.updateGoogleDocLink("doc_123", "Shop Catalog")
    syncPreferences.updateAccessToken("ya29.test_token")
    syncPreferences.setAutoSync(false)
    syncPreferences.setHasPendingLocalChanges(false)

    val item = ProductEntity(
        id = "phone_nokia_105",
        type = ProductType.PHONE.key,
        groupName = "Nokia",
        title = "105",
        buyingPrice = 1000,
        sellingPrice = 1100
    )

    val saveResult = repository.saveProduct(item)
    assertTrue(saveResult.isSuccess)
    assertEquals(false, saveResult.getOrNull())
    assertEquals(0, fakeDocsClient.pushCalls)
    assertEquals(0, fakeDocsClient.pullCalls)
    assertTrue(syncPreferences.settingsFlow.first().hasPendingLocalChanges)

    val deleteResult = repository.deleteProduct(item.id)
    assertTrue(deleteResult.isSuccess)
    assertEquals(0, fakeDocsClient.pushCalls)
    assertTrue(database.productDao().getAllProductsSnapshot().isEmpty())
  }

  @Test
  fun deletingLastProduct_pushesEmptyCatalogInsteadOfResurrectingRemote() = runTest {
    val item = ProductEntity(
        id = "phone_itel_a60",
        type = ProductType.PHONE.key,
        groupName = "Itel",
        title = "A60",
        buyingPrice = 5000,
        sellingPrice = 5500
    )
    database.productDao().upsertProduct(item)
    syncPreferences.updateGoogleDocLink("doc_123", "Shop Catalog")
    syncPreferences.updateAccessToken("ya29.test_token")
    syncPreferences.setAutoSync(false)
    syncPreferences.setHasPendingLocalChanges(false)

    fakeDocsClient.pullResult = Result.success("Shop Catalog" to listOf(item))

    repository.deleteProduct(item.id)
    assertTrue(database.productDao().getAllProductsSnapshot().isEmpty())
    assertTrue(syncPreferences.settingsFlow.first().hasPendingLocalChanges)

    val syncOutcome = repository.syncNow(manualTrigger = true)
    assertTrue(syncOutcome.isSuccess)
    assertEquals(1, fakeDocsClient.pushCalls)
    assertEquals(0, fakeDocsClient.pullCalls)
    assertTrue(database.productDao().getAllProductsSnapshot().isEmpty())
    assertFalse(syncPreferences.settingsFlow.first().hasPendingLocalChanges)
  }

  @Test
  fun manualSyncNow_doesNotOverwriteGoogleDocWhenPullFails() = runTest {
    val localItem = ProductEntity(
        id = "phone_gdl_p1",
        type = ProductType.PHONE.key,
        groupName = "GDL",
        title = "P1",
        buyingPrice = 800,
        sellingPrice = 880
    )
    database.productDao().upsertProduct(localItem)
    syncPreferences.updateGoogleDocLink("doc_123", "Shop Catalog")
    syncPreferences.updateAccessToken("ya29.test_token")
    syncPreferences.setHasPendingLocalChanges(false)

    fakeDocsClient.pullResult = Result.failure(IOException("Malformed JSON in doc"))

    val result = repository.syncNow(manualTrigger = true)
    assertTrue(result.isFailure)
    assertEquals(1, fakeDocsClient.pullCalls)
    assertEquals(0, fakeDocsClient.pushCalls)
  }

  @Test
  fun clearAllLocalProducts_isNotRevertedByBackgroundSync() = runTest {
    val remoteItem = ProductEntity(
        id = "acc_cables_c1",
        type = ProductType.ACCESSORY.key,
        groupName = "Cables",
        title = "USB-C",
        buyingPrice = 100,
        sellingPrice = 120
    )
    database.productDao().upsertProduct(remoteItem)
    syncPreferences.updateGoogleDocLink("doc_123", "Shop Catalog")
    syncPreferences.updateAccessToken("ya29.test_token")
    syncPreferences.setHasPendingLocalChanges(false)
    fakeDocsClient.pullResult = Result.success("Shop Catalog" to listOf(remoteItem))

    repository.clearAllLocalProducts()
    assertTrue(database.productDao().getAllProductsSnapshot().isEmpty())

    val bgSync = repository.syncNow(manualTrigger = false)
    assertTrue(bgSync.isSuccess)
    assertEquals(0, fakeDocsClient.pullCalls)
    assertTrue(database.productDao().getAllProductsSnapshot().isEmpty())
  }

  @Test
  fun syncNow_whenNoDocFoundAndLocalEmpty_doesNotCreateEmptyDoc() = runTest {
    syncPreferences.updateGoogleDocLink("", "Price Hub - Catalog")
    syncPreferences.updateAccessToken("ya29.test_token")
    syncPreferences.setHasPendingLocalChanges(false)
    fakeDocsClient.discoveredDoc = null

    val result = repository.syncNow(manualTrigger = true)
    assertTrue(result.isFailure)
    assertEquals(0, fakeDocsClient.createDocCalls)
    assertEquals("", syncPreferences.settingsFlow.first().googleDocId)
  }

  @Test
  fun syncNow_whenSharedCatalogDocDiscovered_linksAndPullsWithoutCreatingNewDoc() = runTest {
    val sharedItem = ProductEntity(
        id = "phone_samsung_a55",
        type = ProductType.PHONE.key,
        groupName = "Samsung",
        title = "A55",
        buyingPrice = 40000,
        sellingPrice = 44000
    )
    syncPreferences.updateGoogleDocLink("", "Price Hub - Catalog")
    syncPreferences.updateAccessToken("ya29.test_token")
    syncPreferences.setHasPendingLocalChanges(false)
    fakeDocsClient.discoveredDoc = GoogleDocFileSummary(
        id = "shared_doc_1",
        name = "Price Hub - Catalog",
        isShared = true
    )
    fakeDocsClient.pullResult = Result.success("Price Hub - Catalog" to listOf(sharedItem))

    val result = repository.syncNow(manualTrigger = true)
    assertTrue(result.isSuccess)
    assertEquals(0, fakeDocsClient.createDocCalls)
    assertEquals(1, fakeDocsClient.pullCalls)
    assertEquals("shared_doc_1", syncPreferences.settingsFlow.first().googleDocId)
    assertEquals(listOf(sharedItem), database.productDao().getAllProductsSnapshot())
  }

  @Test
  fun tokenCipher_handlesBlankAndLegacyPlaintext() {
    assertEquals("", TokenCipher.encrypt(""))
    assertEquals("", TokenCipher.decrypt(""))
    assertEquals("ya29.legacy_plain", TokenCipher.decrypt("ya29.legacy_plain"))
    val encrypted = TokenCipher.encrypt("ya29.secret_token")
    assertEquals("ya29.secret_token", TokenCipher.decrypt(encrypted))
  }

  private class FakeDocsSyncClient : DocsSyncClient {
    var pullCalls = 0
    var pushCalls = 0
    var createDocCalls = 0
    var lastPushedJson: String? = null
    var discoveredDoc: GoogleDocFileSummary? = null
    var pullResult: Result<Pair<String, List<ProductEntity>>> =
        Result.success("Shop Catalog" to emptyList())
    var pushResult: Result<String> = Result.success("Shop Catalog")

    override suspend fun getValidAccessToken(
        storedToken: String,
        signedInEmail: String,
        forceRefresh: Boolean
    ): String = storedToken

    override suspend fun listUserGoogleDocs(
        accessToken: String,
        signedInEmail: String,
        onTokenRefreshed: (suspend (String) -> Unit)?
    ): Result<List<GoogleDocFileSummary>> = Result.success(emptyList())

    override suspend fun findExistingCatalogDoc(
        accessToken: String,
        signedInEmail: String,
        onTokenRefreshed: (suspend (String) -> Unit)?
    ): GoogleDocFileSummary? = discoveredDoc

    override suspend fun createNewGoogleDocWithCatalog(
        accessToken: String,
        title: String,
        catalogJson: String,
        signedInEmail: String,
        onTokenRefreshed: (suspend (String) -> Unit)?
    ): Result<GoogleDocFileSummary> {
      createDocCalls++
      return Result.success(GoogleDocFileSummary("created_id", title))
    }

    override suspend fun pullCatalogFromGoogleDoc(
        rawDocIdOrUrl: String,
        accessToken: String,
        signedInEmail: String,
        onTokenRefreshed: (suspend (String) -> Unit)?
    ): Result<Pair<String, List<ProductEntity>>> {
      pullCalls++
      return pullResult
    }

    override suspend fun pushJsonToGoogleDoc(
        accessToken: String,
        rawDocIdOrUrl: String,
        catalogJson: String,
        signedInEmail: String,
        onTokenRefreshed: (suspend (String) -> Unit)?
    ): Result<String> {
      pushCalls++
      lastPushedJson = catalogJson
      return pushResult
    }
  }
}
