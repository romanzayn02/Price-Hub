package com.rzlabs.pricehub

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rzlabs.pricehub.model.AppThemeStyle
import com.rzlabs.pricehub.model.GroupSortOption
import com.rzlabs.pricehub.model.ProductEntity
import com.rzlabs.pricehub.model.SortOption
import com.rzlabs.pricehub.model.UiDesignStyle
import com.rzlabs.pricehub.ui.CatalogTab
import com.rzlabs.pricehub.ui.CatalogUiState
import com.rzlabs.pricehub.ui.CatalogViewModel
import com.rzlabs.pricehub.ui.components.AnimatedPrismBackground
import com.rzlabs.pricehub.ui.components.BrandOrCategoryGlassCard
import com.rzlabs.pricehub.ui.components.CleanProductPriceCard
import com.rzlabs.pricehub.ui.components.FrostedGlassCard
import com.rzlabs.pricehub.ui.components.ProductDetailsSheet
import com.rzlabs.pricehub.ui.components.ProductEditorSheet
import com.rzlabs.pricehub.ui.components.SettingsScreen
import com.rzlabs.pricehub.ui.theme.AmberGold
import com.rzlabs.pricehub.ui.theme.EmeraldGreen
import com.rzlabs.pricehub.ui.theme.LocalExpressiveTokens
import com.rzlabs.pricehub.ui.theme.LocalUiDesignStyle
import com.rzlabs.pricehub.ui.theme.PrismPriceHubTheme
import com.rzlabs.pricehub.ui.theme.SpaceGroteskFamily
import com.rzlabs.pricehub.ui.theme.SunsetCoral
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: CatalogViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val isDarkTheme = uiState.syncSettings.themeStyle == AppThemeStyle.DARK_FROST

      LaunchedEffect(isDarkTheme) {
        val barStyle = if (isDarkTheme) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT
          )
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      PrismPriceHubTheme(
          themeStyle = uiState.syncSettings.themeStyle,
          accentPreset = uiState.syncSettings.accentPreset,
          designStyle = uiState.syncSettings.designStyle
      ) {
        PrismPriceHubApp(
            uiState = uiState,
            viewModel = viewModel
        )
      }
    }
  }
}

@Composable
fun PrismPriceHubApp(
    uiState: CatalogUiState,
    viewModel: CatalogViewModel
) {
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val lifecycleOwner = LocalLifecycleOwner.current

  var showSettingsScreen by remember { mutableStateOf(false) }
  var selectedProductForDetails by remember { mutableStateOf<ProductEntity?>(null) }
  var showEditorSheet by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var showSortMenu by remember { mutableStateOf(false) }

  val isDark = uiState.syncSettings.themeStyle == AppThemeStyle.DARK_FROST
  val cornerRadius = uiState.syncSettings.cardCornerRadiusDp.dp
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS

  // Automatically sync with Google Docs whenever the app resumes in foreground on any device
  // and pause background polling when the app moves to background.
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
        Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      viewModel.onAppPaused()
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // Silent auto-sign-in check on startup using GetGoogleIdOption (single option per request)
  LaunchedEffect(Unit) {
    val existingUser = Firebase.auth.currentUser
    if (existingUser?.email != null && uiState.syncSettings.signedInEmail.isBlank()) {
      viewModel.onGoogleAccountSignedIn(existingUser.email!!)
      return@LaunchedEffect
    }
    if (existingUser == null) {
      val clientId = try {
        context.getString(R.string.default_web_client_id)
      } catch (_: Exception) {
        null
      }
      if (!clientId.isNullOrBlank()) {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        try {
          val result = credentialManager.getCredential(context, request)
          val cred = result.credential
          if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCred = GoogleIdTokenCredential.createFrom(cred.data)
            val authCred = GoogleAuthProvider.getCredential(googleIdTokenCred.idToken, null)
            Firebase.auth.signInWithCredential(authCred).await()
            val email = Firebase.auth.currentUser?.email ?: googleIdTokenCred.id
            if (email.isNotBlank()) {
              viewModel.onGoogleAccountSignedIn(email)
            }
          }
        } catch (_: Exception) {
          // Silent check only; user can sign in interactively
        }
      }
    }
  }

  // BackHandler for Settings screen, active search, or active Brand/Category view
  BackHandler(
      enabled = showSettingsScreen || uiState.searchQuery.isNotEmpty() || uiState.selectedGroup != null
  ) {
    when {
      showSettingsScreen -> showSettingsScreen = false
      uiState.searchQuery.isNotEmpty() -> viewModel.updateSearchQuery("")
      uiState.selectedGroup != null -> viewModel.openGroup(null)
    }
  }

  // Google Identity Services AuthorizationClient launcher for Google Docs & Drive scopes
  val authIntentSenderLauncher = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult()
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK && result.data != null) {
      try {
        val authResult = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(result.data!!)
        val token = authResult.accessToken
        if (!token.isNullOrBlank()) {
          viewModel.onOAuthAccessTokenReceived(token)
        } else {
          viewModel.onOAuthError("Signed in with Google. To push to private Docs, paste an OAuth token or use a shared Google Doc link.")
        }
      } catch (e: Exception) {
        Log.w("Auth", "OAuth resolution result error: ${e.message}", e)
        viewModel.onOAuthError("Google Docs scope error: ${e.localizedMessage ?: "Failed"}")
      }
    } else {
      Log.w("Auth", "Google Docs scope resolution returned resultCode=${result.resultCode}")
      if (uiState.syncSettings.signedInEmail.isNotBlank()) {
        viewModel.onOAuthError(
            "Signed in as ${uiState.syncSettings.signedInEmail}. You can pull any shared Google Doc link immediately."
        )
      } else {
        viewModel.onOAuthError(
            "Google authorization was cancelled. Try again or paste a shared Doc link in Settings."
        )
      }
    }
  }

  val requestDocsScopeAuthorization: (String?) -> Unit = { accountEmail ->
    try {
      val scopes = listOf(
          Scope("https://www.googleapis.com/auth/documents"),
          Scope("https://www.googleapis.com/auth/drive.metadata.readonly"),
          Scope("https://www.googleapis.com/auth/drive.file")
      )
      val builder = AuthorizationRequest.builder().setRequestedScopes(scopes)
      if (!accountEmail.isNullOrBlank() && accountEmail.contains("@")) {
        builder.setAccount(Account(accountEmail, "com.google"))
      }

      Identity.getAuthorizationClient(context)
          .authorize(builder.build())
          .addOnSuccessListener { authorizationResult ->
            if (authorizationResult.hasResolution()) {
              val pendingIntent = authorizationResult.pendingIntent
              if (pendingIntent != null) {
                authIntentSenderLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent).build()
                )
              }
            } else {
              val token = authorizationResult.accessToken
              if (!token.isNullOrBlank()) {
                viewModel.onOAuthAccessTokenReceived(token)
              }
            }
          }
          .addOnFailureListener { e ->
            Log.w("Auth", "AuthorizationClient scope request failed: ${e.message}", e)
            val statusCode = (e as? ApiException)?.statusCode
            val isConfigError = statusCode in listOf(10, 16, 28444, 12500)
            when {
              isConfigError -> {
                viewModel.onOAuthError(
                    "Google OAuth not registered for ${context.packageName} (SHA-1 mismatch). Add this app's package & SHA-1 in Google Cloud Console, or open Settings to paste a shared Doc link."
                )
              }
              !accountEmail.isNullOrBlank() -> {
                viewModel.onOAuthError(
                    "Signed in as $accountEmail. Ready to pull from shared Google Doc links."
                )
              }
              else -> {
                viewModel.onOAuthError(
                    "Could not sign in with Google (${statusCode ?: "error"}): ${e.localizedMessage ?: "Check Google Cloud OAuth setup"}"
                )
              }
            }
          }
    } catch (e: Exception) {
      Log.e("Auth", "AuthorizationClient exception", e)
      viewModel.onOAuthError("Google Sign-In unavailable: ${e.localizedMessage ?: "Error"}")
    }
  }

  // Interactive Google Sign-In via CredentialManager (GetSignInWithGoogleOption) + Docs Scope Request
  val requestGoogleDocsOAuth: () -> Unit = {
    val clientId = try {
      context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      ""
    }

    if (clientId.isBlank()) {
      requestDocsScopeAuthorization(uiState.syncSettings.signedInEmail.takeIf { it.isNotBlank() })
    } else {
      val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
      val request = GetCredentialRequest.Builder()
          .addCredentialOption(signInOption)
          .build()

      coroutineScope.launch {
        try {
          val result = credentialManager.getCredential(context.findActivity() ?: context, request)
          val credential = result.credential
          if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleIdTokenCred = GoogleIdTokenCredential.createFrom(credential.data)
            val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCred.idToken, null)
            Firebase.auth.signInWithCredential(authCredential).await()
            val email = Firebase.auth.currentUser?.email ?: googleIdTokenCred.id
            viewModel.onGoogleAccountSignedIn(email)
            requestDocsScopeAuthorization(email)
          } else {
            viewModel.onOAuthError("Unexpected credential type received.")
          }
        } catch (e: GetCredentialCancellationException) {
          Log.w("Auth", "CredentialManager cancelled/dismissed (${e.message}); trying AuthorizationClient fallback", e)
          requestDocsScopeAuthorization(uiState.syncSettings.signedInEmail.takeIf { it.isNotBlank() })
        } catch (e: NoCredentialException) {
          Log.w("Auth", "CredentialManager no credential (${e.message}); trying AuthorizationClient fallback", e)
          requestDocsScopeAuthorization(uiState.syncSettings.signedInEmail.takeIf { it.isNotBlank() })
        } catch (e: Exception) {
          Log.e("Auth", "CredentialManager Google Sign-In failed: ${e.message}", e)
          requestDocsScopeAuthorization(uiState.syncSettings.signedInEmail.takeIf { it.isNotBlank() })
        }
      }
    }
  }

  val handleSyncAction: () -> Unit = {
    viewModel.syncNow(
        onNeedsSetup = {
          requestGoogleDocsOAuth()
        }
    )
  }

  LaunchedEffect(uiState.statusBannerId, uiState.statusBannerMessage) {
    if (!uiState.statusBannerMessage.isNullOrBlank()) {
      delay(if (uiState.statusBannerIsError) 5_500L else 2_800L)
      viewModel.dismissStatusBanner()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // 1. Clean Light Frosted Glass Background
    AnimatedPrismBackground(
        themeStyle = uiState.syncSettings.themeStyle,
        showColorBlobs = uiState.syncSettings.showColorBlobs,
        primaryAccent = MaterialTheme.colorScheme.primary
    )

    // 2. Switch between Main Catalog and Full Settings Screen
    if (showSettingsScreen) {
      SettingsScreen(
          syncSettings = uiState.syncSettings,
          isOnline = uiState.isOnline,
          isSyncing = uiState.isSyncing,
          recentDriveDocs = uiState.recentDriveDocs,
          statusBannerMessage = uiState.statusBannerMessage,
          onBack = { showSettingsScreen = false },
          onDismissStatusBanner = viewModel::dismissStatusBanner,
          onUpdateShopTitle = viewModel::updateShopTitle,
          onUpdateThemeStyle = viewModel::updateThemeStyle,
          onUpdateDesignStyle = viewModel::updateDesignStyle,
          onUpdateAccentPreset = viewModel::updateAccentPreset,
          onUpdateShowColorBlobs = viewModel::updateShowColorBlobs,
          onUpdateProfitRules = viewModel::updateProfitRules,
          onRecalculateAllPrices = viewModel::recalculateAllPrices,
          onUpdateLayoutPreferences = viewModel::updateLayoutPreferences,
          onUpdateHideBuyingInDetails = viewModel::updateHideBuyingInDetails,
          onUpdateCurrencySymbol = viewModel::setCurrencySymbol,
          onUpdateDefaultSort = viewModel::setDefaultSortOption,
          onUpdateBrandSort = viewModel::setBrandSortOption,
          onRequestGoogleOAuth = requestGoogleDocsOAuth,
          onUpdateManualToken = viewModel::onOAuthAccessTokenReceived,
          onUpdateDocUrlOrId = viewModel::updateDocUrlOrId,
          onPullFromGoogleDoc = viewModel::pullFromGoogleDoc,
          onPushToGoogleDoc = viewModel::pushToGoogleDoc,
          onCreateNewGoogleDoc = viewModel::createNewGoogleDoc,
          onListRecentDriveDocs = viewModel::listRecentDriveDocs,
          onToggleAutoSync = viewModel::setAutoSync,
          onImportCustomJson = viewModel::importCustomJson,
          onExportCatalogJson = viewModel::exportCatalogJson,
          onClearAllProducts = viewModel::clearAllProducts
      )
    } else {
      Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
          floatingActionButton = {
            val fabOnClick: () -> Unit = {
              if (!uiState.isOnline) {
                viewModel.showOfflineEditBlockedMessage()
              } else {
                editingProduct = null
                showEditorSheet = true
              }
            }
            val fabLabel = when {
              !uiState.isOnline -> "Offline (Read-Only)"
              uiState.selectedTab == CatalogTab.PHONES -> "Add Phone"
              else -> "Add Accessory"
            }

            if (isLiquidGlass) {
              val primary = MaterialTheme.colorScheme.primary
              val onPrimary = MaterialTheme.colorScheme.onPrimary
              val glassFill = if (uiState.isOnline) {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(primary, Color.White, 0.24f).copy(alpha = 0.88f),
                        primary.copy(alpha = 0.94f)
                    )
                )
              } else {
                Brush.linearGradient(
                    colors = listOf(tokens.glassFillTop, tokens.glassFillBottom)
                )
              }
              val glassBorder = Brush.linearGradient(
                  colors = listOf(
                      Color.White.copy(alpha = 0.78f),
                      if (uiState.isOnline) primary.copy(alpha = 0.45f) else tokens.glassBorderBottom
                  )
              )
              Surface(
                  onClick = fabOnClick,
                  shape = RoundedCornerShape(28.dp),
                  color = Color.Transparent,
                  shadowElevation = 6.dp,
                  modifier = Modifier.testTag("add_product_fab")
              ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(glassFill)
                        .border(1.25.dp, glassBorder, RoundedCornerShape(28.dp))
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                      imageVector = if (uiState.isOnline) Icons.Default.Add else Icons.Default.CloudOff,
                      contentDescription = if (uiState.isOnline) "Add product" else "Offline — Editing disabled",
                      tint = if (uiState.isOnline) onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                      text = fabLabel,
                      style = MaterialTheme.typography.titleMedium.copy(
                          fontWeight = FontWeight.Bold,
                          color = if (uiState.isOnline) onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                  )
                }
              }
            } else {
              ExtendedFloatingActionButton(
                  onClick = fabOnClick,
                  containerColor = if (uiState.isOnline) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  },
                  contentColor = if (uiState.isOnline) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  shape = RoundedCornerShape(28.dp),
                  modifier = Modifier.testTag("add_product_fab")
              ) {
                Icon(
                    imageVector = if (uiState.isOnline) Icons.Default.Add else Icons.Default.CloudOff,
                    contentDescription = if (uiState.isOnline) "Add product" else "Offline — Editing disabled"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = fabLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
              }
            }
          }
      ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
          Column(
              modifier = Modifier
                  .fillMaxSize()
                  .widthIn(max = 760.dp)
          ) {
            // Clean Adaptive Header with Sync Button right beside App Name
            CleanTopBar(
                shopTitle = uiState.syncSettings.shopTitle,
                selectedGroup = uiState.selectedGroup,
                isSyncing = uiState.isSyncing,
                isOnline = uiState.isOnline,
                isDark = isDark,
                hasLinkedDoc = uiState.syncSettings.googleDocId.isNotBlank() ||
                    uiState.syncSettings.oauthAccessToken.isNotBlank(),
                hasPendingChanges = uiState.syncSettings.hasPendingLocalChanges,
                lastSyncSuccessPulseAt = uiState.lastSyncSuccessPulseAt,
                onBackFromGroup = { viewModel.openGroup(null) },
                onSyncClick = handleSyncAction,
                onOpenSettings = { showSettingsScreen = true }
            )

            // Adaptive Search Dock + Sort Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val searchContainerFocused = if (isLiquidGlass) {
                tokens.glassFillTop
              } else {
                tokens.surfaceContainerLowest
              }
              val searchContainerUnfocused = if (isLiquidGlass) {
                tokens.glassFillBottom.copy(alpha = if (isDark) 0.14f else 0.72f)
              } else {
                tokens.surfaceContainerLowest
              }
              OutlinedTextField(
                  value = uiState.searchQuery,
                  onValueChange = viewModel::updateSearchQuery,
                  placeholder = {
                    Text(
                        text = if (uiState.selectedGroup != null) {
                          "Search in ${uiState.selectedGroup}…"
                        } else {
                          "Search model, brand, accessory, or price…"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                  },
                  leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                  },
                  trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                      IconButton(
                          onClick = { viewModel.updateSearchQuery("") },
                          modifier = Modifier.testTag("clear_search_button")
                      ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }
                  },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                  keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                  shape = RoundedCornerShape(28.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = searchContainerFocused,
                      unfocusedContainerColor = searchContainerUnfocused,
                      focusedBorderColor = MaterialTheme.colorScheme.primary,
                      unfocusedBorderColor = if (isLiquidGlass) {
                        tokens.glassBorderTop
                      } else {
                        Color.Transparent
                      }
                  ),
                  modifier = Modifier
                      .weight(1f)
                      .testTag("search_input")
              )

              val isSortingProducts = uiState.selectedGroup != null || uiState.searchQuery.isNotEmpty()
              Box {
                val sortShape = CircleShape
                Surface(
                    onClick = { showSortMenu = true },
                    shape = sortShape,
                    color = if (isLiquidGlass) {
                      tokens.glassFillTop.copy(alpha = if (isDark) 0.18f else 0.72f)
                    } else {
                      tokens.surfaceContainerLowest
                    },
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    border = if (isLiquidGlass) {
                      BorderStroke(
                          1.1.dp,
                          Brush.linearGradient(listOf(tokens.glassBorderTop, tokens.glassBorderBottom))
                      )
                    } else {
                      null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(52.dp)
                        .testTag("sort_button")
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = if (isSortingProducts) "Sort products" else "Sort brands",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                  }
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                ) {
                  if (isSortingProducts) {
                    SortOption.entries.forEach { option ->
                      val isCurrent = uiState.effectiveSortOption == option
                      DropdownMenuItem(
                          text = {
                            Text(
                                text = option.label,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) {
                                  MaterialTheme.colorScheme.primary
                                } else {
                                  MaterialTheme.colorScheme.onSurface
                                }
                            )
                          },
                          onClick = {
                            viewModel.updateSortOption(option)
                            showSortMenu = false
                          }
                      )
                    }
                  } else {
                    GroupSortOption.entries.forEach { option ->
                      val isCurrent = uiState.syncSettings.brandSortOption == option
                      DropdownMenuItem(
                          text = {
                            Text(
                                text = option.label,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) {
                                  MaterialTheme.colorScheme.primary
                                } else {
                                  MaterialTheme.colorScheme.onSurface
                                }
                            )
                          },
                          onClick = {
                            viewModel.setBrandSortOption(option)
                            showSortMenu = false
                          }
                      )
                    }
                  }
                }
              }
            }

            if (uiState.selectedGroup == null && uiState.searchQuery.isEmpty()) {
              CleanSegmentedTabs(
                  selectedTab = uiState.selectedTab,
                  phonesCount = uiState.existingPhoneBrands.size,
                  accessoriesCount = uiState.existingAccessoryCategories.size,
                  onSelectTab = viewModel::selectTab
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val isShowingProducts = uiState.selectedGroup != null || uiState.searchQuery.isNotEmpty()

            AnimatedContent(
                targetState = isShowingProducts to uiState.selectedGroup,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "catalog_navigation_transition",
                modifier = Modifier.fillMaxSize()
            ) { (showingProducts, activeGroup) ->
              if (!showingProducts) {
                if (uiState.groupsWithCounts.isEmpty()) {
                  EmptyStateBox(
                      title = "No ${uiState.selectedTab.title} Yet",
                      subtitle = "Sync with Google Docs to pull your catalog, or tap + Add below to add items.",
                      icon = if (uiState.selectedTab == CatalogTab.PHONES) {
                        Icons.Default.Smartphone
                      } else {
                        Icons.Default.Headphones
                      },
                      onSyncClick = handleSyncAction,
                      onOpenSettings = { showSettingsScreen = true },
                      isDark = isDark
                  )
                } else {
                  LazyVerticalGrid(
                      columns = GridCells.Fixed(uiState.syncSettings.brandGridColumns),
                      contentPadding = PaddingValues(
                          start = 16.dp,
                          end = 16.dp,
                          top = 6.dp,
                          bottom = 96.dp
                      ),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      verticalArrangement = Arrangement.spacedBy(12.dp),
                      modifier = Modifier
                          .fillMaxSize()
                          .testTag("groups_grid")
                  ) {
                    items(
                        items = uiState.groupsWithCounts,
                        key = { it.first }
                    ) { (groupName, count) ->
                      BrandOrCategoryGlassCard(
                          groupName = groupName,
                          itemCount = count,
                          productType = uiState.selectedTab.productType,
                          cornerRadius = cornerRadius,
                          isDark = isDark,
                          onClick = { viewModel.openGroup(groupName) }
                      )
                    }
                  }
                }
              } else {
                if (uiState.displayedProducts.isEmpty()) {
                  EmptyStateBox(
                      title = "No Matching Products",
                      subtitle = "Try another search term or add a new item.",
                      icon = Icons.Default.Search,
                      onSyncClick = null,
                      onOpenSettings = { showSettingsScreen = true },
                      isDark = isDark
                  )
                } else {
                  LazyVerticalGrid(
                      columns = GridCells.Fixed(uiState.syncSettings.productGridColumns),
                      contentPadding = PaddingValues(
                          start = 16.dp,
                          end = 16.dp,
                          top = 6.dp,
                          bottom = 96.dp
                      ),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier
                          .fillMaxSize()
                          .testTag("products_grid")
                  ) {
                    items(
                        items = uiState.displayedProducts,
                        key = { it.id }
                    ) { product ->
                      CleanProductPriceCard(
                          product = product,
                          currencySymbol = uiState.syncSettings.currencySymbol,
                          showGroupSubtitle = activeGroup == null,
                          cornerRadius = cornerRadius,
                          isDark = isDark,
                          onClick = { selectedProductForDetails = product }
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Floating Auto-Dismiss Toast Overlay (zero layout shift across Catalog & Settings)
    AnimatedVisibility(
        visible = !uiState.statusBannerMessage.isNullOrBlank(),
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(animationSpec = tween(180)),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = tween(180)
        ) + fadeOut(animationSpec = tween(160)),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(
                horizontal = 16.dp,
                vertical = if (showSettingsScreen) 18.dp else 88.dp
            )
    ) {
      FloatingStatusToast(
          message = uiState.statusBannerMessage.orEmpty(),
          isError = uiState.statusBannerIsError,
          isDark = isDark,
          onDismiss = { viewModel.dismissStatusBanner() }
      )
    }

    selectedProductForDetails?.let { detailProduct ->
      val latestProduct = uiState.allProducts.find { it.id == detailProduct.id } ?: detailProduct
      ProductDetailsSheet(
          product = latestProduct,
          currencySymbol = uiState.syncSettings.currencySymbol,
          hideBuyingCostByDefault = uiState.syncSettings.hideBuyingCostInDetails,
          isOnline = uiState.isOnline,
          onDismiss = { selectedProductForDetails = null },
          onEditClick = {
            if (!uiState.isOnline) {
              viewModel.showOfflineEditBlockedMessage()
            } else {
              editingProduct = latestProduct
              selectedProductForDetails = null
              showEditorSheet = true
            }
          },
          onDeleteClick = {
            if (!uiState.isOnline) {
              viewModel.showOfflineEditBlockedMessage()
            } else {
              viewModel.deleteProduct(
                  id = latestProduct.id,
                  onNeedsAuth = requestGoogleDocsOAuth
              )
              selectedProductForDetails = null
            }
          }
      )
    }

    if (showEditorSheet) {
      ProductEditorSheet(
          initialProduct = editingProduct,
          defaultProductType = uiState.selectedTab.productType,
          prefilledGroupName = uiState.selectedGroup,
          existingPhoneBrands = uiState.existingPhoneBrands,
          existingAccessoryCategories = uiState.existingAccessoryCategories,
          phoneMarginPercent = uiState.syncSettings.phoneMarginPercent,
          accessoryMarginPercent = uiState.syncSettings.accessoryMarginPercent,
          roundingRule = uiState.syncSettings.roundingRule,
          currencySymbol = uiState.syncSettings.currencySymbol,
          isOnline = uiState.isOnline,
          onDismiss = {
            showEditorSheet = false
            editingProduct = null
          },
          onSave = { updatedProduct ->
            viewModel.saveProduct(
                product = updatedProduct,
                onNeedsAuth = requestGoogleDocsOAuth
            )
          }
      )
    }
  }
}

private enum class SyncPillVisualState {
  OFFLINE,
  SYNCING,
  JUST_SYNCED,
  PENDING_PUSH,
  IDLE
}

@Composable
private fun FloatingStatusToast(
    message: String,
    isError: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS
  val lower = message.lowercase()
  val isSuccess = !isError && (
      lower.contains("synced") ||
          lower.contains("saved") ||
          lower.contains("pushed") ||
          lower.contains("created") ||
          lower.contains("imported") ||
          lower.contains("connected") ||
          lower.contains("signed in") ||
          lower.contains("updated") ||
          lower.contains("cleared")
      )
  val accentColor = when {
    isError -> SunsetCoral
    isSuccess -> EmeraldGreen
    else -> MaterialTheme.colorScheme.primary
  }
  val baseSurface = if (isLiquidGlass) {
    tokens.glassFillTop.copy(alpha = if (isDark) 0.90f else 0.94f)
  } else {
    tokens.surfaceContainerLowest
  }
  val containerColor = lerp(
      baseSurface,
      accentColor,
      if (isDark) 0.16f else 0.08f
  )

  Surface(
      shape = RoundedCornerShape(if (isLiquidGlass) 24.dp else 20.dp),
      color = containerColor,
      shadowElevation = if (isDark) 10.dp else 8.dp,
      border = BorderStroke(
          width = if (isLiquidGlass) 1.dp else 0.9.dp,
          color = accentColor.copy(alpha = if (isDark) 0.45f else 0.32f)
      ),
      modifier = Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .clickable(onClick = onDismiss)
          .testTag("floating_status_toast")
  ) {
    Row(
        modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
          modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
      ) {
        Icon(
            imageVector = when {
              isError -> Icons.Default.ErrorOutline
              isSuccess -> Icons.Default.CloudDone
              else -> Icons.Default.Info
            },
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
      }
      Text(
          text = message,
          style = MaterialTheme.typography.labelLarge.copy(
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Medium
          ),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
      )
      IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(28.dp)
      ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun CleanTopBar(
    shopTitle: String,
    selectedGroup: String?,
    isSyncing: Boolean,
    isOnline: Boolean,
    isDark: Boolean,
    hasLinkedDoc: Boolean,
    hasPendingChanges: Boolean,
    lastSyncSuccessPulseAt: Long,
    onBackFromGroup: () -> Unit,
    onSyncClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS

  var showRecentSyncedPulse by remember { mutableStateOf(false) }
  LaunchedEffect(lastSyncSuccessPulseAt) {
    if (lastSyncSuccessPulseAt > 0L) {
      showRecentSyncedPulse = true
      delay(2_500L)
      showRecentSyncedPulse = false
    }
  }

  val syncVisualState = when {
    !isOnline -> SyncPillVisualState.OFFLINE
    isSyncing -> SyncPillVisualState.SYNCING
    showRecentSyncedPulse -> SyncPillVisualState.JUST_SYNCED
    hasPendingChanges && hasLinkedDoc -> SyncPillVisualState.PENDING_PUSH
    else -> SyncPillVisualState.IDLE
  }

  val spinAngle = if (isSyncing) {
    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
    infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_rotation"
    ).value
  } else {
    0f
  }

  Row(
      modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
    ) {
      if (selectedGroup != null) {
        Surface(
            onClick = onBackFromGroup,
            shape = CircleShape,
            color = if (isLiquidGlass) {
              tokens.glassFillTop.copy(alpha = if (isDark) 0.20f else 0.78f)
            } else {
              tokens.surfaceContainerLowest
            },
            shadowElevation = if (isDark || isLiquidGlass) 0.dp else 1.5.dp,
            border = if (isLiquidGlass) {
              BorderStroke(1.dp, tokens.glassBorderTop)
            } else {
              null
            },
            modifier = Modifier
                .size(40.dp)
                .testTag("back_to_groups_button")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f, fill = false)) {
        Text(
            text = selectedGroup ?: shopTitle,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isLiquidGlass) 26.sp else 28.sp,
                color = MaterialTheme.colorScheme.onBackground
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selectedGroup != null) {
          Text(
              text = "Tap any item for full details",
              style = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Live Animated Sync Pill (Offline -> Syncing -> Synced ✓ -> Push -> Sync)
      val targetChipColor = when {
        isLiquidGlass -> when (syncVisualState) {
          SyncPillVisualState.OFFLINE -> SunsetCoral.copy(alpha = if (isDark) 0.22f else 0.14f)
          SyncPillVisualState.SYNCING -> MaterialTheme.colorScheme.primaryContainer.copy(
              alpha = if (isDark) 0.55f else 0.78f
          )
          SyncPillVisualState.JUST_SYNCED -> EmeraldGreen.copy(alpha = if (isDark) 0.24f else 0.16f)
          SyncPillVisualState.PENDING_PUSH -> AmberGold.copy(alpha = if (isDark) 0.22f else 0.15f)
          SyncPillVisualState.IDLE -> tokens.glassFillTop.copy(alpha = if (isDark) 0.20f else 0.74f)
        }
        else -> when (syncVisualState) {
          SyncPillVisualState.OFFLINE -> SunsetCoral.copy(alpha = 0.14f)
          SyncPillVisualState.SYNCING -> MaterialTheme.colorScheme.primaryContainer
          SyncPillVisualState.JUST_SYNCED -> EmeraldGreen.copy(alpha = 0.16f)
          SyncPillVisualState.PENDING_PUSH -> AmberGold.copy(alpha = 0.16f)
          SyncPillVisualState.IDLE -> if (hasLinkedDoc) {
            EmeraldGreen.copy(alpha = 0.12f)
          } else {
            tokens.surfaceContainerLowest
          }
        }
      }
      val syncChipColor by animateColorAsState(
          targetValue = targetChipColor,
          animationSpec = tween(220),
          label = "sync_chip_bg"
      )
      val targetBorderColor = when (syncVisualState) {
        SyncPillVisualState.OFFLINE -> SunsetCoral.copy(alpha = if (isLiquidGlass) 0.55f else 0.35f)
        SyncPillVisualState.SYNCING -> MaterialTheme.colorScheme.primary.copy(
            alpha = if (isLiquidGlass) 0.85f else 0.50f
        )
        SyncPillVisualState.JUST_SYNCED -> EmeraldGreen.copy(
            alpha = if (isLiquidGlass) 0.65f else 0.45f
        )
        SyncPillVisualState.PENDING_PUSH -> AmberGold.copy(
            alpha = if (isLiquidGlass) 0.65f else 0.45f
        )
        SyncPillVisualState.IDLE -> if (isLiquidGlass) {
          tokens.glassBorderTop
        } else if (hasLinkedDoc) {
          EmeraldGreen.copy(alpha = 0.30f)
        } else {
          Color.Transparent
        }
      }
      val syncBorderColor by animateColorAsState(
          targetValue = targetBorderColor,
          animationSpec = tween(220),
          label = "sync_chip_border"
      )

      Surface(
          onClick = onSyncClick,
          shape = RoundedCornerShape(50),
          color = syncChipColor,
          shadowElevation = if (isDark || isLiquidGlass) 0.dp else 1.5.dp,
          border = if (syncBorderColor != Color.Transparent) {
            BorderStroke(if (isLiquidGlass) 1.1.dp else 1.dp, syncBorderColor)
          } else {
            null
          },
          modifier = Modifier
              .minimumInteractiveComponentSize()
              .height(40.dp)
              .animateContentSize()
              .testTag("top_sync_button")
      ) {
        AnimatedContent(
            targetState = syncVisualState,
            transitionSpec = {
              fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "sync_pill_content"
        ) { state ->
          val iconTint = when (state) {
            SyncPillVisualState.OFFLINE -> SunsetCoral
            SyncPillVisualState.SYNCING -> MaterialTheme.colorScheme.primary
            SyncPillVisualState.JUST_SYNCED -> EmeraldGreen
            SyncPillVisualState.PENDING_PUSH -> AmberGold
            SyncPillVisualState.IDLE -> if (hasLinkedDoc) EmeraldGreen else MaterialTheme.colorScheme.primary
          }
          val labelText = when (state) {
            SyncPillVisualState.OFFLINE -> "Offline"
            SyncPillVisualState.SYNCING -> "Syncing…"
            SyncPillVisualState.JUST_SYNCED -> "Synced"
            SyncPillVisualState.PENDING_PUSH -> "Push"
            SyncPillVisualState.IDLE -> "Sync"
          }
          val labelColor = when (state) {
            SyncPillVisualState.OFFLINE -> SunsetCoral
            SyncPillVisualState.SYNCING -> MaterialTheme.colorScheme.primary
            SyncPillVisualState.JUST_SYNCED -> EmeraldGreen
            SyncPillVisualState.PENDING_PUSH -> AmberGold
            SyncPillVisualState.IDLE -> MaterialTheme.colorScheme.onSurface
          }
          Row(
              modifier = Modifier.padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
                imageVector = when (state) {
                  SyncPillVisualState.OFFLINE -> Icons.Default.CloudOff
                  SyncPillVisualState.JUST_SYNCED -> Icons.Default.Check
                  else -> Icons.Default.Sync
                },
                contentDescription = "Sync with Google Docs",
                tint = iconTint,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(if (state == SyncPillVisualState.SYNCING) spinAngle else 0f)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = labelColor
                ),
                maxLines = 1,
                softWrap = false
            )
          }
        }
      }

      Surface(
          onClick = onOpenSettings,
          shape = CircleShape,
          color = if (isLiquidGlass) {
            tokens.glassFillTop.copy(alpha = if (isDark) 0.20f else 0.74f)
          } else {
            tokens.surfaceContainerLowest
          },
          shadowElevation = if (isDark || isLiquidGlass) 0.dp else 1.5.dp,
          border = if (isLiquidGlass) {
            BorderStroke(1.1.dp, tokens.glassBorderTop)
          } else {
            null
          },
          modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(42.dp)
              .testTag("open_settings_button")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = "Settings",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun CleanSegmentedTabs(
    selectedTab: CatalogTab,
    phonesCount: Int,
    accessoriesCount: Int,
    onSelectTab: (CatalogTab) -> Unit
) {
  val designStyle = LocalUiDesignStyle.current
  val tokens = LocalExpressiveTokens.current
  val isLiquidGlass = designStyle == UiDesignStyle.LIQUID_GLASS

  val tabs = listOf(
      Triple(CatalogTab.PHONES, "Phone Brands ($phonesCount)", Icons.Default.Smartphone),
      Triple(CatalogTab.ACCESSORIES, "Accessories ($accessoriesCount)", Icons.Default.Headphones)
  )

  if (isLiquidGlass) {
    val trackShape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(trackShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.glassFillBottom, tokens.glassFillTop)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(tokens.glassBorderTop, tokens.glassBorderBottom)),
                shape = trackShape
            )
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      tabs.forEach { (tab, label, icon) ->
        val isSelected = selectedTab == tab
        val bgColor by animateColorAsState(
            targetValue = if (isSelected) tokens.glassFillTop else Color.Transparent,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "glass_tab_bg"
        )
        Surface(
            onClick = { onSelectTab(tab) },
            shape = RoundedCornerShape(24.dp),
            color = bgColor,
            border = if (isSelected) {
              BorderStroke(
                  1.dp,
                  Brush.linearGradient(
                      listOf(tokens.glassBorderTop, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                  )
              )
            } else {
              null
            },
            shadowElevation = if (isSelected) 3.dp else 0.dp,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("tab_${tab.name.lowercase()}")
        ) {
          Row(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
          ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  } else {
    // Material 3 Expressive Connected Button Group with bold primary active pill
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      tabs.forEach { (tab, label, icon) ->
        val isSelected = selectedTab == tab
        val bgColor by animateColorAsState(
            targetValue = if (isSelected) {
              MaterialTheme.colorScheme.primary
            } else {
              tokens.surfaceContainerHigh
            },
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "m3e_tab_bg"
        )
        val cornerDp by animateDpAsState(
            targetValue = if (isSelected) 24.dp else 14.dp,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
            label = "m3e_tab_corner"
        )
        Surface(
            onClick = { onSelectTab(tab) },
            shape = RoundedCornerShape(cornerDp),
            color = bgColor,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("tab_${tab.name.lowercase()}")
        ) {
          Row(
              modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
          ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.onPrimary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyStateBox(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onSyncClick: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    isDark: Boolean
) {
  Box(
      modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 24.dp, vertical = 16.dp),
      contentAlignment = Alignment.Center
  ) {
    FrostedGlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        cornerRadius = 26.dp,
        isDark = isDark,
        modifier = Modifier.fillMaxWidth()
    ) {
      Column(
          modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
          Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(28.dp)
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (onSyncClick != null) {
            Button(
                onClick = onSyncClick,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
              Icon(
                  imageVector = Icons.Default.Sync,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                  text = "Sync Google Docs",
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false
              )
            }
          }
          OutlinedButton(
              onClick = onOpenSettings,
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
          ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Open Settings",
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
          }
        }
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
