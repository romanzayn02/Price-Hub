package com.rzlabs.pricehub.network

import android.accounts.Account
import android.content.Context
import com.rzlabs.pricehub.data.SyncPreferences
import com.rzlabs.pricehub.model.CatalogJsonSerializer
import com.rzlabs.pricehub.model.ProductEntity
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class GoogleDocFileSummary(
    val id: String,
    val name: String,
    val modifiedTime: String = "",
    val isShared: Boolean = false
)

interface DocsSyncClient {
  suspend fun getValidAccessToken(
      storedToken: String,
      signedInEmail: String = "",
      forceRefresh: Boolean = false
  ): String

  suspend fun listUserGoogleDocs(
      accessToken: String,
      signedInEmail: String = "",
      onTokenRefreshed: (suspend (String) -> Unit)? = null
  ): Result<List<GoogleDocFileSummary>>

  suspend fun findExistingCatalogDoc(
      accessToken: String,
      signedInEmail: String = "",
      onTokenRefreshed: (suspend (String) -> Unit)? = null
  ): GoogleDocFileSummary?

  suspend fun createNewGoogleDocWithCatalog(
      accessToken: String,
      title: String,
      catalogJson: String,
      signedInEmail: String = "",
      onTokenRefreshed: (suspend (String) -> Unit)? = null
  ): Result<GoogleDocFileSummary>

  suspend fun pullCatalogFromGoogleDoc(
      rawDocIdOrUrl: String,
      accessToken: String,
      signedInEmail: String = "",
      onTokenRefreshed: (suspend (String) -> Unit)? = null
  ): Result<Pair<String, List<ProductEntity>>>

  suspend fun pushJsonToGoogleDoc(
      accessToken: String,
      rawDocIdOrUrl: String,
      catalogJson: String,
      signedInEmail: String = "",
      onTokenRefreshed: (suspend (String) -> Unit)? = null
  ): Result<String>
}

class GoogleDocsSyncService(private val context: Context? = null) : DocsSyncClient {
  private val client = OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  /**
   * Returns a cached OAuth2 token when available without unnecessary Play Services IPC,
   * or acquires/refreshes one via Google Play Services when missing or forced.
   */
  override suspend fun getValidAccessToken(
      storedToken: String,
      signedInEmail: String,
      forceRefresh: Boolean
  ): String = withContext(Dispatchers.IO) {
    if (!forceRefresh && storedToken.isNotBlank()) {
      return@withContext storedToken
    }
    val appCtx = context?.applicationContext ?: return@withContext storedToken
    if (forceRefresh && storedToken.isNotBlank()) {
      try {
        GoogleAuthUtil.clearToken(appCtx, storedToken)
      } catch (_: Exception) {
      }
    }

    // 1. Try silent AuthorizationClient refresh first
    try {
      val scopes = listOf(
          Scope("https://www.googleapis.com/auth/documents"),
          Scope("https://www.googleapis.com/auth/drive.metadata.readonly"),
          Scope("https://www.googleapis.com/auth/drive.file")
      )
      val builder = AuthorizationRequest.builder().setRequestedScopes(scopes)
      if (signedInEmail.isNotBlank() && signedInEmail.contains("@")) {
        builder.setAccount(Account(signedInEmail.trim(), "com.google"))
      }
      val authResult = Identity.getAuthorizationClient(appCtx)
          .authorize(builder.build())
          .await()
      if (!authResult.hasResolution() && !authResult.accessToken.isNullOrBlank()) {
        return@withContext authResult.accessToken!!
      }
    } catch (_: Exception) {
    }

    // 2. Fallback to GoogleAuthUtil.getToken if signedInEmail is known
    if (signedInEmail.isNotBlank() && signedInEmail.contains("@")) {
      try {
        val scopeStr =
            "oauth2:https://www.googleapis.com/auth/documents https://www.googleapis.com/auth/drive.metadata.readonly https://www.googleapis.com/auth/drive.file"
        val token = GoogleAuthUtil.getToken(appCtx, Account(signedInEmail.trim(), "com.google"), scopeStr)
        if (!token.isNullOrBlank()) {
          return@withContext token
        }
      } catch (_: Exception) {
      }
    }

    if (forceRefresh) "" else storedToken
  }

  override suspend fun listUserGoogleDocs(
      accessToken: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): Result<List<GoogleDocFileSummary>> {
    val url = "https://www.googleapis.com/drive/v3/files" +
        "?q=mimeType%3D'application/vnd.google-apps.document'%20and%20trashed%3Dfalse" +
        "&pageSize=50&orderBy=modifiedTime%20desc" +
        "&includeItemsFromAllDrives=true&supportsAllDrives=true" +
        "&fields=files(id,name,modifiedTime,shared)"
    return queryDriveDocs(
        queryUrl = url,
        accessToken = accessToken,
        signedInEmail = signedInEmail,
        onTokenRefreshed = onTokenRefreshed
    )
  }

  private suspend fun queryDriveDocs(
      queryUrl: String,
      accessToken: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): Result<List<GoogleDocFileSummary>> = withContext(Dispatchers.IO) {
    val activeToken = resolveActiveToken(accessToken, signedInEmail, onTokenRefreshed)
    if (activeToken.isBlank()) {
      return@withContext Result.failure(
          IllegalStateException("Google OAuth access token is required to list Drive documents.")
      )
    }
    try {
      val (_, responsePair) = executeWith401Retry(
          initialToken = activeToken,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      ) { token ->
        val request = Request.Builder()
            .url(queryUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Cache-Control", "no-cache, no-store, max-age=0")
            .addHeader("Pragma", "no-cache")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
          response.code to response.body?.string().orEmpty()
        }
      }

      val (code, bodyStr) = responsePair
      if (code !in 200..299) {
        return@withContext Result.failure(
            IOException("Drive API ($code): ${extractApiError(bodyStr)}")
        )
      }
      val json = JSONObject(bodyStr)
      val filesArr = json.optJSONArray("files") ?: JSONArray()
      val list = mutableListOf<GoogleDocFileSummary>()
      for (i in 0 until filesArr.length()) {
        val item = filesArr.optJSONObject(i) ?: continue
        list.add(
            GoogleDocFileSummary(
                id = item.optString("id"),
                name = item.optString("name", "Untitled Doc"),
                modifiedTime = item.optString("modifiedTime", ""),
                isShared = item.optBoolean("shared", false)
            )
        )
      }
      Result.success(list)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  override suspend fun findExistingCatalogDoc(
      accessToken: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): GoogleDocFileSummary? = withContext(Dispatchers.IO) {
    val searchQuery = "mimeType='application/vnd.google-apps.document' and trashed=false and " +
        "(name contains 'Price Hub' or name contains 'Catalog')"
    val encodedQ = URLEncoder.encode(searchQuery, "UTF-8").replace("+", "%20")
    val searchUrl = "https://www.googleapis.com/drive/v3/files" +
        "?q=$encodedQ" +
        "&pageSize=30&orderBy=modifiedTime%20desc" +
        "&includeItemsFromAllDrives=true&supportsAllDrives=true" +
        "&fields=files(id,name,modifiedTime,shared)"

    val searched = queryDriveDocs(
        queryUrl = searchUrl,
        accessToken = accessToken,
        signedInEmail = signedInEmail,
        onTokenRefreshed = onTokenRefreshed
    ).getOrNull().orEmpty()

    val candidates = if (searched.isNotEmpty()) {
      searched
    } else {
      listUserGoogleDocs(accessToken, signedInEmail, onTokenRefreshed)
          .getOrNull()
          .orEmpty()
          .filter {
            it.name.contains("Price Hub", ignoreCase = true) ||
                it.name.contains("Catalog", ignoreCase = true)
          }
    }

    if (candidates.isEmpty()) return@withContext null
    if (candidates.size == 1) return@withContext candidates.first()

    val prioritized = candidates.sortedByDescending { it.isShared }
    for (candidate in prioritized.take(5)) {
      val pulled = pullCatalogFromGoogleDoc(
          rawDocIdOrUrl = candidate.id,
          accessToken = accessToken,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      )
      if (pulled.isSuccess && pulled.getOrNull()?.second?.isNotEmpty() == true) {
        return@withContext candidate
      }
    }
    prioritized.first()
  }

  override suspend fun createNewGoogleDocWithCatalog(
      accessToken: String,
      title: String,
      catalogJson: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): Result<GoogleDocFileSummary> = withContext(Dispatchers.IO) {
    var activeToken = resolveActiveToken(accessToken, signedInEmail, onTokenRefreshed)
    if (activeToken.isBlank()) {
      return@withContext Result.failure(
          IllegalStateException("Authorize with Google first to create a new Google Doc.")
      )
    }
    try {
      val createPayload = JSONObject().put("title", title.ifBlank { "Price Hub - Catalog" })
      val (tokenAfterCreate, createResp) = executeWith401Retry(
          initialToken = activeToken,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      ) { token ->
        val createReq = Request.Builder()
            .url("https://docs.googleapis.com/v1/documents")
            .addHeader("Authorization", "Bearer $token")
            .post(createPayload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(createReq).execute().use { response ->
          response.code to response.body?.string().orEmpty()
        }
      }
      activeToken = tokenAfterCreate

      val (code, bodyStr) = createResp
      if (code !in 200..299) {
        return@withContext Result.failure(
            IOException("Failed to create Google Doc ($code): ${extractApiError(bodyStr)}")
        )
      }
      val json = JSONObject(bodyStr)
      val docId = json.optString("documentId")
      val createdTitle = json.optString("title", title)

      val pushResult = pushJsonToGoogleDoc(
          accessToken = activeToken,
          rawDocIdOrUrl = docId,
          catalogJson = catalogJson,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      )
      if (pushResult.isFailure) {
        return@withContext Result.failure(
            pushResult.exceptionOrNull() ?: IOException("Created doc $docId but failed to write JSON.")
        )
      }

      Result.success(GoogleDocFileSummary(id = docId, name = createdTitle))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  override suspend fun pullCatalogFromGoogleDoc(
      rawDocIdOrUrl: String,
      accessToken: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): Result<Pair<String, List<ProductEntity>>> = withContext(Dispatchers.IO) {
    val docId = SyncPreferences.extractDocumentId(rawDocIdOrUrl)
    if (docId.isBlank()) {
      return@withContext Result.failure(
          IllegalArgumentException("Please enter a valid Google Doc URL or Document ID.")
      )
    }

    var activeToken = resolveActiveToken(accessToken, signedInEmail, onTokenRefreshed)
    try {
      // 1. Try authenticated Google Docs API v1 first
      if (activeToken.isNotBlank()) {
        val (updatedToken, apiResponse) = executeWith401Retry(
            initialToken = activeToken,
            signedInEmail = signedInEmail,
            onTokenRefreshed = onTokenRefreshed
        ) { token ->
          executeDocsGetRequest(docId, token)
        }
        activeToken = updatedToken
        if (apiResponse.first in 200..299) {
          val docJson = JSONObject(apiResponse.second)
          val docTitle = docJson.optString("title", "Google Doc Catalog")
          val extractedText = extractPlainTextFromDocsApiJson(docJson)
          if (extractedText.contains("{") && extractedText.contains("}")) {
            val products = CatalogJsonSerializer.parseCatalogJson(extractedText)
            return@withContext Result.success(docTitle to products)
          }
          return@withContext Result.failure(
              IOException("Connected to \"$docTitle\", but no valid catalog JSON was found inside.")
          )
        }
      }

      // 2. Fallback to shared Google Doc plain-text export endpoint
      val cacheBuster = System.currentTimeMillis()
      val exportUrl = "https://docs.google.com/document/d/$docId/export?format=txt&t=$cacheBuster"
      val exportReqBuilder = Request.Builder()
          .url(exportUrl)
          .cacheControl(CacheControl.FORCE_NETWORK)
          .addHeader("Cache-Control", "no-cache, no-store, max-age=0")
          .addHeader("Pragma", "no-cache")
          .get()
      if (activeToken.isNotBlank()) {
        exportReqBuilder.addHeader("Authorization", "Bearer $activeToken")
      }

      client.newCall(exportReqBuilder.build()).execute().use { response ->
        val textBody = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          return@withContext Result.failure(
              IOException(
                  "Could not read Google Doc (HTTP ${response.code}). Ensure the document is shared or authorize Google Docs."
              )
          )
        }
        val products = CatalogJsonSerializer.parseCatalogJson(textBody)
        if (products.isEmpty() && !textBody.contains("{")) {
          return@withContext Result.failure(
              IOException("Connected to Google Doc, but no valid phones/accessories JSON was found inside.")
          )
        }
        Result.success("Synced Google Doc" to products)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  override suspend fun pushJsonToGoogleDoc(
      accessToken: String,
      rawDocIdOrUrl: String,
      catalogJson: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): Result<String> = withContext(Dispatchers.IO) {
    val docId = SyncPreferences.extractDocumentId(rawDocIdOrUrl)
    if (docId.isBlank()) {
      return@withContext Result.failure(
          IllegalArgumentException("Please enter or create a Google Doc ID first.")
      )
    }
    var activeToken = resolveActiveToken(accessToken, signedInEmail, onTokenRefreshed)
    if (activeToken.isBlank()) {
      return@withContext Result.failure(
          IllegalStateException("Google Docs write authorization is required. Tap 'Sync' or authorize in Settings.")
      )
    }

    try {
      // 1. Fetch current document length via Google Docs API v1
      val (tokenAfterGet, getResponse) = executeWith401Retry(
          initialToken = activeToken,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      ) { token ->
        executeDocsGetRequest(docId, token)
      }
      activeToken = tokenAfterGet

      if (getResponse.first !in 200..299) {
        return@withContext Result.failure(
            IOException("Cannot access Google Doc (${getResponse.first}): ${extractApiError(getResponse.second)}")
        )
      }

      val docJson = JSONObject(getResponse.second)
      val docTitle = docJson.optString("title", "Google Doc Catalog")
      var endIndex = 1
      val contentArr = docJson.optJSONObject("body")?.optJSONArray("content")
      if (contentArr != null && contentArr.length() > 0) {
        val lastElem = contentArr.optJSONObject(contentArr.length() - 1)
        endIndex = lastElem?.optInt("endIndex", 1) ?: 1
      }

      // 2. Build batchUpdate payload: delete existing body text (if any) and insert updated JSON
      val (tokenAfterBatch, batchResult) = executeWith401Retry(
          initialToken = activeToken,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      ) { token ->
        executeBatchReplace(
            docId = docId,
            activeToken = token,
            endIndex = endIndex,
            catalogJson = catalogJson,
            removeBulletsFirst = false
        )
      }
      activeToken = tokenAfterBatch

      if (batchResult.first in 200..299) {
        return@withContext Result.success(docTitle)
      }

      // If document had bulleted/numbered list formatting blocking deleteContentRange, strip bullets and retry
      val (_, retryResult) = executeWith401Retry(
          initialToken = activeToken,
          signedInEmail = signedInEmail,
          onTokenRefreshed = onTokenRefreshed
      ) { token ->
        executeBatchReplace(
            docId = docId,
            activeToken = token,
            endIndex = endIndex,
            catalogJson = catalogJson,
            removeBulletsFirst = true
        )
      }
      if (retryResult.first in 200..299) {
        return@withContext Result.success(docTitle)
      }

      Result.failure(
          IOException("Failed to update Google Doc (${retryResult.first}): ${extractApiError(retryResult.second)}")
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun resolveActiveToken(
      storedToken: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?
  ): String {
    val active = getValidAccessToken(storedToken, signedInEmail, forceRefresh = false)
    if (active.isNotBlank() && active != storedToken) {
      onTokenRefreshed?.invoke(active)
    }
    return active
  }

  private suspend fun executeWith401Retry(
      initialToken: String,
      signedInEmail: String,
      onTokenRefreshed: (suspend (String) -> Unit)?,
      call: (String) -> Pair<Int, String>
  ): Pair<String, Pair<Int, String>> {
    var activeToken = initialToken
    var response = call(activeToken)
    if (response.first == 401) {
      val refreshed = getValidAccessToken(activeToken, signedInEmail, forceRefresh = true)
      if (refreshed.isNotBlank() && refreshed != activeToken) {
        activeToken = refreshed
        onTokenRefreshed?.invoke(refreshed)
        response = call(activeToken)
      }
    }
    return activeToken to response
  }

  private fun executeDocsGetRequest(docId: String, token: String): Pair<Int, String> {
    val req = Request.Builder()
        .url("https://docs.googleapis.com/v1/documents/$docId")
        .cacheControl(CacheControl.FORCE_NETWORK)
        .addHeader("Authorization", "Bearer $token")
        .addHeader("Cache-Control", "no-cache, no-store, max-age=0")
        .addHeader("Pragma", "no-cache")
        .get()
        .build()
    client.newCall(req).execute().use { response ->
      return response.code to response.body?.string().orEmpty()
    }
  }

  private fun executeBatchReplace(
      docId: String,
      activeToken: String,
      endIndex: Int,
      catalogJson: String,
      removeBulletsFirst: Boolean
  ): Pair<Int, String> {
    val requestsArray = JSONArray()
    if (endIndex > 2) {
      val deleteRange = JSONObject()
          .put("startIndex", 1)
          .put("endIndex", endIndex - 1)
      if (removeBulletsFirst) {
        requestsArray.put(
            JSONObject().put(
                "deleteParagraphBullets",
                JSONObject().put("range", deleteRange)
            )
        )
      }
      requestsArray.put(
          JSONObject().put(
              "deleteContentRange",
              JSONObject().put("range", deleteRange)
          )
      )
    }

    val insertTextObj = JSONObject()
        .put("location", JSONObject().put("index", 1))
        .put("text", catalogJson)
    requestsArray.put(JSONObject().put("insertText", insertTextObj))

    val batchPayload = JSONObject().put("requests", requestsArray)
    val batchReq = Request.Builder()
        .url("https://docs.googleapis.com/v1/documents/$docId:batchUpdate")
        .cacheControl(CacheControl.FORCE_NETWORK)
        .addHeader("Authorization", "Bearer $activeToken")
        .post(batchPayload.toString().toRequestBody(jsonMediaType))
        .build()

    client.newCall(batchReq).execute().use { response ->
      return response.code to response.body?.string().orEmpty()
    }
  }

  private fun extractPlainTextFromDocsApiJson(docJson: JSONObject): String {
    val sb = StringBuilder()
    val contentArr = docJson.optJSONObject("body")?.optJSONArray("content")
    appendStructuralElementsText(contentArr, sb)
    return sb.toString()
  }

  private fun appendStructuralElementsText(contentArr: JSONArray?, sb: StringBuilder) {
    if (contentArr == null) return
    for (i in 0 until contentArr.length()) {
      val structuralElement = contentArr.optJSONObject(i) ?: continue
      val paragraph = structuralElement.optJSONObject("paragraph")
      if (paragraph != null) {
        val elements = paragraph.optJSONArray("elements")
        if (elements != null) {
          for (j in 0 until elements.length()) {
            val elem = elements.optJSONObject(j) ?: continue
            val textRun = elem.optJSONObject("textRun") ?: continue
            sb.append(textRun.optString("content", ""))
          }
        }
      }
      val table = structuralElement.optJSONObject("table")
      if (table != null) {
        val rows = table.optJSONArray("tableRows")
        if (rows != null) {
          for (r in 0 until rows.length()) {
            val row = rows.optJSONObject(r) ?: continue
            val cells = row.optJSONArray("tableCells") ?: continue
            for (c in 0 until cells.length()) {
              val cell = cells.optJSONObject(c) ?: continue
              appendStructuralElementsText(cell.optJSONArray("content"), sb)
            }
          }
        }
      }
    }
  }

  private fun extractApiError(bodyStr: String): String {
    return try {
      val errObj = JSONObject(bodyStr).optJSONObject("error")
      errObj?.optString("message") ?: bodyStr.take(160)
    } catch (_: Exception) {
      bodyStr.take(160)
    }
  }
}
