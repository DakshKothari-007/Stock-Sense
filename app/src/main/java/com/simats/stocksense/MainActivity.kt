package com.simats.stocksense

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.simats.stocksense.core.fcm.NotificationIntentValidator
import com.simats.stocksense.core.fcm.StockSenseMessagingService
import com.simats.stocksense.core.network.NetworkClient
import com.simats.stocksense.core.network.SessionManager
import com.simats.stocksense.core.network.TokenStore
import com.simats.stocksense.core.theme.StockSenseTheme
import com.simats.stocksense.feature.ai.AiChatStore
import com.simats.stocksense.feature.ai.ui.AiChatScreen
import com.simats.stocksense.feature.avatar.ui.AvatarCustomizerScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.simats.stocksense.feature.analytics.ui.AddProductToBillScreen
import com.simats.stocksense.feature.analytics.ui.RecordSaleScreen
import com.simats.stocksense.feature.analytics.ui.SalesAnalyticsScreen
import com.simats.stocksense.feature.analytics.viewmodel.RecordSaleViewModel
import com.simats.stocksense.feature.auth.ui.DeleteAccountScreen
import com.simats.stocksense.feature.auth.ui.ForgotPasswordScreen
import com.simats.stocksense.feature.auth.ui.GoogleSignInScreen
import com.simats.stocksense.feature.auth.ui.LoginScreen
import com.simats.stocksense.feature.auth.ui.OnboardingScreen1
import com.simats.stocksense.feature.auth.ui.OnboardingScreen2
import com.simats.stocksense.feature.auth.ui.OnboardingScreen3
import com.simats.stocksense.feature.auth.ui.SignUpScreen
import com.simats.stocksense.feature.auth.ui.SignOutScreen
import com.simats.stocksense.feature.auth.ui.SplashScreen
import com.simats.stocksense.feature.auth.viewmodel.AuthViewModel
import com.simats.stocksense.feature.dashboard.ui.MainScreen
import com.simats.stocksense.feature.dashboard.ui.NotificationsScreen
import com.simats.stocksense.feature.dashboard.ui.HelpSupportScreen
import com.simats.stocksense.feature.dashboard.ui.SettingsScreen
import com.simats.stocksense.feature.dashboard.ui.StaffScreen
import com.simats.stocksense.feature.dashboard.viewmodel.MainViewModel
import com.simats.stocksense.feature.inventory.ui.AddProductScreen
import com.simats.stocksense.feature.inventory.ui.EditProductScreen
import com.simats.stocksense.feature.inventory.ui.ImportInventoryPreviewScreen
import com.simats.stocksense.feature.inventory.ui.ImportInventoryReadyScreen
import com.simats.stocksense.feature.inventory.ui.ImportInventoryUploadScreen
import com.simats.stocksense.feature.inventory.ui.ImportInventoryValidationScreen
import com.simats.stocksense.feature.inventory.ui.InventoryImportedScreen
import com.simats.stocksense.feature.inventory.viewmodel.ImportViewModel
import com.simats.stocksense.feature.inventory.viewmodel.InventoryViewModel
import com.simats.stocksense.feature.inventory.viewmodel.ProductFormViewModel
import com.simats.stocksense.feature.inventory.ui.ProductDetailScreen
import com.simats.stocksense.feature.inventory.viewmodel.ProductDetailViewModel
import com.simats.stocksense.feature.reorder.ui.AcceptedOverlayScreen
import com.simats.stocksense.feature.reorder.ui.DismissedOverlayScreen
import com.simats.stocksense.feature.reorder.ui.OrderDetailScreen
import com.simats.stocksense.feature.reorder.ui.PurchaseOrdersScreen
import com.simats.stocksense.feature.reorder.ui.RecommendationPairsScreen
import com.simats.stocksense.feature.reorder.ui.ReorderPlacedScreen
import com.simats.stocksense.feature.reorder.ui.ReorderRecommendationScreen
import com.simats.stocksense.feature.reorder.ui.SlowMovingRecommendationScreen
import com.simats.stocksense.feature.reorder.viewmodel.InsightsViewModel
import com.simats.stocksense.feature.reorder.viewmodel.PurchaseOrdersViewModel
import com.simats.stocksense.feature.reorder.viewmodel.ReorderViewModel

data class PushNotificationPayload(
    val type: String,
    val productId: Int?
)

class MainActivity : ComponentActivity() {

    private val _pendingPushPayload = MutableStateFlow<PushNotificationPayload?>(null)
    val pendingPushPayload: StateFlow<PushNotificationPayload?> = _pendingPushPayload

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NetworkClient.initialize(applicationContext)
        com.simats.stocksense.core.theme.ThemeState.initialize(applicationContext)
        handlePushIntent(intent)
        enableEdgeToEdge()
        setContent {
            StockSenseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    StockSenseAppNavigation(
                        pendingPushPayloadFlow = _pendingPushPayload,
                        onClearPendingPush = { _pendingPushPayload.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePushIntent(intent)
    }

    private fun handlePushIntent(intent: Intent?) {
        if (intent == null) return

        val payload = NotificationIntentValidator.fromIntent(intent)
        _pendingPushPayload.value = payload

        // Clear the extras from the launch intent so invalid extras are ignored and
        // rotation or activity resume does not repeat navigation
        intent.removeExtra(StockSenseMessagingService.EXTRA_PUSH_TYPE)
        intent.removeExtra("type")
        intent.removeExtra(StockSenseMessagingService.EXTRA_PRODUCT_ID)
        intent.removeExtra("product_id")
    }
}

@Composable
fun StockSenseAppNavigation(
    pendingPushPayloadFlow: StateFlow<PushNotificationPayload?> = remember { MutableStateFlow(null) },
    onClearPendingPush: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }
    val authViewModel: AuthViewModel = viewModel()
    val importViewModel: ImportViewModel = viewModel()
    val reorderViewModel: ReorderViewModel = viewModel()
    val productDetailViewModel: ProductDetailViewModel = viewModel()
    val insightsViewModel: InsightsViewModel = viewModel()
    val recordSaleViewModel: RecordSaleViewModel = viewModel()
    val purchaseOrdersViewModel: PurchaseOrdersViewModel = viewModel()
    val inventoryViewModel: InventoryViewModel = viewModel()
    val productFormViewModel: ProductFormViewModel = viewModel()
    val mainViewModel: MainViewModel = viewModel()

    val pendingPayload by pendingPushPayloadFlow.collectAsState()

    // Handle deep-linking navigation from FCM Push Notification taps
    LaunchedEffect(pendingPayload) {
        val payload = pendingPayload ?: return@LaunchedEffect
        val pushType = payload.type
        val productId = payload.productId

        // Consume immediately to avoid re-triggering across config changes
        onClearPendingPush()

        if (!sessionManager.isLoggedIn()) {
            // User logged out: open Login. After login, user lands on Home.
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
            return@LaunchedEffect
        }

        when (pushType) {
            "low_stock" -> {
                if (productId != null && productId > 0) {
                    productDetailViewModel.loadProduct(productId = productId)
                    navController.popBackStack("main", inclusive = false)
                    navController.navigate("product_detail") {
                        launchSingleTop = true
                    }
                } else {
                    // If data.product_id is missing or invalid, open Home
                    navController.popBackStack("main", inclusive = false)
                }
            }
            "reorder_suggestion" -> {
                if (productId != null && productId > 0) {
                    reorderViewModel.selectReorderProduct(productId = productId, sku = null)
                } else {
                    reorderViewModel.clearSelection()
                }
                navController.popBackStack("main", inclusive = false)
                navController.navigate("reorder_recommendation") {
                    launchSingleTop = true
                }
            }
            "ai_recommendation" -> {
                navController.popBackStack("main", inclusive = false)
                navController.navigate("slow_moving_recommendation") {
                    launchSingleTop = true
                }
            }
            "daily_summary" -> {
                navController.popBackStack("main", inclusive = false)
                navController.navigate("sales_analytics") {
                    launchSingleTop = true
                }
            }
            "expiry", "offer" -> {
                navController.popBackStack("main", inclusive = false)
                navController.navigate("expiry_plan") {
                    launchSingleTop = true
                }
            }
            else -> {
                // Unknown type: Home
                navController.popBackStack("main", inclusive = false)
            }
        }
    }

    DisposableEffect(Unit) {
        NetworkClient.initialize(context) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(context, "Session expired. Please log in again.", android.widget.Toast.LENGTH_LONG).show()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        onDispose { }
    }

    val startDestination = remember {
        if (sessionManager.isLoggedIn()) "main" else "splash"
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable("splash") {
            if (sessionManager.isLoggedIn()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                SplashScreen(
                    onGetStartedClick = {
                        navController.navigate("onboarding1")
                    }
                )
            }
        }
        composable("onboarding1") {
            if (sessionManager.isLoggedIn()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                OnboardingScreen1(
                    onNextClick = {
                        navController.navigate("onboarding2")
                    },
                    onSkipClick = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
        composable("onboarding2") {
            if (sessionManager.isLoggedIn()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                OnboardingScreen2(
                    onNextClick = {
                        navController.navigate("onboarding3")
                    },
                    onSkipClick = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
        composable("onboarding3") {
            if (sessionManager.isLoggedIn()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                OnboardingScreen3(
                    onGetStartedClick = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onSkipClick = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
        composable("login") {
            if (sessionManager.isLoggedIn()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                LoginScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onLoginClick = {
                        navController.navigate("main") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onForgotPasswordClick = {
                        navController.navigate("forgot_password")
                    },
                    onGoogleSignInClick = {
                        navController.navigate("google_signin")
                    },
                    onSignUpClick = {
                        navController.navigate("signup")
                    },
                    viewModel = authViewModel
                )
            }
        }
        composable("signup") {
            if (sessionManager.isLoggedIn()) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                SignUpScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onCreateAccountClick = {
                        navController.navigate("main") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onGoogleSignInClick = {
                        navController.navigate("google_signin")
                    },
                    onLoginClick = {
                        navController.navigate("login") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
        }
        composable("forgot_password") {
            ForgotPasswordScreen(
                onBackToLoginClick = {
                    navController.popBackStack()
                }
            )
        }
        composable("google_signin") {
            GoogleSignInScreen(
                onAccountSelected = { _ ->
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onCancelClick = {
                    navController.popBackStack()
                }
            )
        }
        composable("main") {
            MainScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onNotificationsClick = {
                    navController.navigate("notifications") {
                        launchSingleTop = true
                    }
                },
                onProductDetailClick = { prod ->
                    productDetailViewModel.loadProduct(
                        productId = prod.id.toIntOrNull(),
                        sku = prod.sku.takeIf { it.isNotBlank() && it != "—" }
                    )
                    navController.navigate("product_detail") {
                        launchSingleTop = true
                    }
                },
                onLowStockClick = { sku, id ->
                    val validId = id?.takeIf { it > 0 }
                    val validSku = sku?.trim()?.takeIf { it.isNotBlank() }
                    if (validId != null || validSku != null) {
                        productDetailViewModel.loadProduct(productId = validId, sku = validSku)
                        navController.navigate("product_detail") {
                            launchSingleTop = true
                        }
                    } else {
                        reorderViewModel.clearSelection()
                        navController.navigate("reorder_recommendation") {
                            launchSingleTop = true
                        }
                    }
                },
                onSalesAnalyticsClick = {
                    navController.navigate("sales_analytics?range=7_days") {
                        launchSingleTop = true
                    }
                },
                onTodaySalesClick = {
                    navController.navigate("sales_analytics?range=today") {
                        launchSingleTop = true
                    }
                },
                onReorderRecommendationClick = { productId, sku ->
                    reorderViewModel.selectReorderProduct(productId = productId, sku = sku)
                    navController.navigate("reorder_recommendation") {
                        launchSingleTop = true
                    }
                },
                onReorderPriorityClick = { productId, sku ->
                    val validId = productId?.takeIf { it > 0 }
                    val validSku = sku?.trim()?.takeIf { it.isNotBlank() }
                    if (validId != null || validSku != null) {
                        productDetailViewModel.loadProduct(productId = validId, sku = validSku)
                        navController.navigate("product_detail") {
                            launchSingleTop = true
                        }
                    } else {
                        reorderViewModel.clearSelection()
                        navController.navigate("reorder_recommendation") {
                            launchSingleTop = true
                        }
                    }
                },
                onRecommendationPairsClick = {
                    navController.navigate("recommendation_pairs") {
                        launchSingleTop = true
                    }
                },
                onSlowMovingRecommendationClick = {
                    navController.navigate("slow_moving_recommendation") {
                        launchSingleTop = true
                    }
                },
                onClearancePriorityClick = { productId, sku ->
                    insightsViewModel.selectSlowMovingProduct(productId = productId, sku = sku)
                    navController.navigate("slow_moving_recommendation") {
                        launchSingleTop = true
                    }
                },
                onInventoryImportedClick = {
                    navController.navigate("inventory_imported") {
                        launchSingleTop = true
                    }
                },
                onAddProductClick = {
                    productFormViewModel.initNewProduct()
                    navController.navigate("add_product") {
                        launchSingleTop = true
                    }
                },
                onAvatarClick = {
                    navController.navigate("avatar_customizer") {
                        launchSingleTop = true
                    }
                },
                onStaffClick = {
                    navController.navigate("staff") {
                        launchSingleTop = true
                    }
                },
                onSettingsClick = {
                    navController.navigate("settings") {
                        launchSingleTop = true
                    }
                },
                onResetPassword = { email, newPass, confirmPass, cb ->
                    authViewModel.resetPassword(
                        email = email,
                        newPassword = newPass,
                        confirmPassword = confirmPass,
                        expectedAccountEmail = mainViewModel.uiState.value.storeProfile.email,
                        onError = { err -> cb(false, err) },
                        onSuccess = {
                            cb(true, null)
                            android.widget.Toast.makeText(
                                context,
                                "Password updated",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                            authViewModel.logout {
                                navController.navigate("login") {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                                mainViewModel.clearUserData()
                                mainViewModel.selectTab(0)
                            }
                        }
                    )
                },
                onSignOutClick = {
                    authViewModel.logout {
                        navController.navigate("signout") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                        mainViewModel.clearUserData()
                        mainViewModel.selectTab(0)
                    }
                },
                onDeleteAccountClick = {
                    navController.navigate("delete_account") {
                        launchSingleTop = true
                    }
                },
                onAiChatClick = {
                    navController.navigate("ai_chat") {
                        launchSingleTop = true
                    }
                },
                onOffersClick = {
                    navController.navigate("offers") {
                        launchSingleTop = true
                    }
                },
                onExpiryPlanClick = { pid ->
                    val route = if (pid != null && pid > 0) "expiry_plan?productId=$pid" else "expiry_plan"
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                },
                insightsViewModel = insightsViewModel,
                inventoryViewModel = inventoryViewModel,
                viewModel = mainViewModel
            )
        }
        composable("delete_account") {
            val shopName = sessionManager.getShopName()?.ifBlank { null }
                ?: sessionManager.getStoreProfile().name.ifBlank { "Store" }
            DeleteAccountScreen(
                shopName = shopName,
                onBackClick = {
                    navController.popBackStack()
                },
                onAccountDeleted = {
                    Toast.makeText(context, "Your account has been deleted.", Toast.LENGTH_LONG).show()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                    AiChatStore.clear()
                    mainViewModel.clearUserData()
                    mainViewModel.selectTab(0)
                },
                onSessionExpired = {
                    Toast.makeText(context, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                viewModel = authViewModel
            )
        }
        composable("staff") {
            StaffScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        composable("settings") {
            SettingsScreen(
                onAvatarClick = {
                    navController.navigate("avatar_customizer") {
                        launchSingleTop = true
                    }
                },
                onHelpSupportClick = {
                    navController.navigate("help_support") {
                        launchSingleTop = true
                    }
                },
                onBackClick = {
                    navController.popBackStack()
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("help_support") {
            HelpSupportScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onAskDukaanMitraClick = {
                    navController.navigate("ai_chat") {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("avatar_customizer") {
            AvatarCustomizerScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onDone = {
                    navController.popBackStack()
                }
            )
        }
        composable("signout") {
            SignOutScreen(
                onBackToLoginClick = {
                    authViewModel.logout {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                        mainViewModel.clearUserData()
                        mainViewModel.selectTab(0)
                    }
                }
            )
        }
        composable("notifications") {
            NotificationsScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onReorderClick = { prodId ->
                    if (prodId != null && prodId > 0) {
                        productDetailViewModel.loadProduct(productId = prodId)
                        navController.navigate("product_detail") {
                            launchSingleTop = true
                        }
                    } else {
                        reorderViewModel.clearSelection()
                        navController.navigate("reorder_recommendation") {
                            launchSingleTop = true
                        }
                    }
                },
                onInsightsClick = {
                    navController.navigate("slow_moving_recommendation") {
                        launchSingleTop = true
                    }
                },
                onInventoryClick = {
                    navController.popBackStack("main", inclusive = false)
                },
                onExpiryPlanClick = {
                    navController.navigate("expiry_plan") {
                        launchSingleTop = true
                    }
                },
                onSalesAnalyticsClick = {
                    navController.navigate("sales_analytics") {
                        launchSingleTop = true
                    }
                },
                onAmulMilkClick = {
                    reorderViewModel.clearSelection()
                    navController.navigate("reorder_recommendation") {
                        launchSingleTop = true
                    }
                },
                onMarieBiscuitsClick = {
                    navController.navigate("slow_moving_recommendation") {
                        launchSingleTop = true
                    }
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("product_detail") {
            ProductDetailScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onEditClick = {
                    val prod = productDetailViewModel.uiState.value.product
                    val id = prod.id.toIntOrNull()
                    val sku = prod.sku.takeIf { it.isNotBlank() && it != "—" }
                    productFormViewModel.initEditProduct(productId = id, sku = sku)
                    navController.navigate("edit_product") {
                        launchSingleTop = true
                    }
                },
                onReorderClick = {
                    productDetailViewModel.uiState.value.lastPlacedOrder?.let {
                        reorderViewModel.setLastPlacedOrder(it)
                    }
                    navController.navigate("reorder_placed") {
                        launchSingleTop = true
                    }
                },
                onSalesAnalyticsClick = {
                    navController.navigate("sales_analytics") {
                        launchSingleTop = true
                    }
                },
                viewModel = productDetailViewModel
            )
        }

        composable("slow_moving_recommendation") {
            SlowMovingRecommendationScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onAcceptWithSuggestion = { productId, suggestedPrice ->
                    val priceArg = suggestedPrice?.takeIf { it > 0.0 }?.toString().orEmpty()
                    navController.navigate("accepted_overlay?productId=$productId&suggestedPrice=$priceArg")
                },
                onDismissClick = {
                    navController.navigate("dismissed_overlay")
                },
                viewModel = insightsViewModel
            )
        }
        composable("reorder_recommendation") {
            ReorderRecommendationScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onAcceptClick = {
                    navController.navigate("reorder_placed")
                },
                onDismissClick = {
                    navController.navigate("dismissed_overlay")
                },
                onViewOrdersClick = {
                    navController.navigate("purchase_orders") {
                        launchSingleTop = true
                    }
                },
                viewModel = reorderViewModel
            )
        }
        composable("recommendation_pairs") {
            RecommendationPairsScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onAcceptClick = {
                    navController.navigate("accepted_overlay?isBundle=true")
                },
                onDismissClick = {
                    navController.navigate("dismissed_overlay")
                },
                viewModel = insightsViewModel
            )
        }
        composable(
            route = "accepted_overlay?productId={productId}&suggestedPrice={suggestedPrice}&isBundle={isBundle}",
            arguments = listOf(
                androidx.navigation.navArgument("productId") {
                    type = androidx.navigation.NavType.IntType
                    defaultValue = -1
                },
                androidx.navigation.navArgument("suggestedPrice") {
                    type = androidx.navigation.NavType.StringType
                    defaultValue = ""
                },
                androidx.navigation.navArgument("isBundle") {
                    type = androidx.navigation.NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val pid = backStackEntry.arguments?.getInt("productId")?.takeIf { it > 0 }
            val suggestedPrice = backStackEntry.arguments?.getString("suggestedPrice")?.toDoubleOrNull()?.takeIf { it > 0.0 }
            val isBundleOffer = backStackEntry.arguments?.getBoolean("isBundle") == true
            AcceptedOverlayScreen(
                suggestedPrice = suggestedPrice,
                onApplySuggestedPriceClick = if (pid != null && suggestedPrice != null) {
                    {
                        productFormViewModel.initEditProduct(
                            productId = pid,
                            sku = null,
                            suggestedPrice = suggestedPrice
                        )
                        navController.navigate("edit_product?suggestedPrice=$suggestedPrice") {
                            launchSingleTop = true
                        }
                    }
                } else null,
                isBundleOffer = isBundleOffer,
                onViewOffersClick = if (isBundleOffer) {
                    {
                        navController.navigate("offers") {
                            launchSingleTop = true
                        }
                    }
                } else null,
                onDoneClick = {
                    inventoryViewModel.refresh(force = true)
                    navController.popBackStack("main", inclusive = false)
                }
            )
        }
        composable("offers") {
            com.simats.stocksense.feature.offers.ui.OffersScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        composable("dismissed_overlay") {
            DismissedOverlayScreen(
                onDoneClick = {
                    inventoryViewModel.refresh(force = true)
                    navController.popBackStack("main", inclusive = false)
                }
            )
        }
        composable("reorder_placed") {
            ReorderPlacedScreen(
                onDoneClick = {
                    inventoryViewModel.refresh(force = true)
                    navController.popBackStack("main", inclusive = false)
                },
                onViewOrdersClick = {
                    val placed = reorderViewModel.uiState.value.lastPlacedOrder
                    if (placed != null) {
                        purchaseOrdersViewModel.selectOrder(placed)
                        navController.navigate("order_detail") {
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate("purchase_orders") {
                            launchSingleTop = true
                        }
                    }
                },
                viewModel = reorderViewModel
            )
        }
        composable("purchase_orders") {
            PurchaseOrdersScreen(
                viewModel = purchaseOrdersViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onOrderClick = { order ->
                    purchaseOrdersViewModel.selectOrder(order)
                    navController.navigate("order_detail") {
                        launchSingleTop = true
                    }
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("order_detail") {
            OrderDetailScreen(
                viewModel = purchaseOrdersViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onViewInventoryClick = {
                    inventoryViewModel.refresh(force = true)
                    mainViewModel.selectTab(1)
                    if (!navController.popBackStack("main", inclusive = false)) {
                        navController.navigate("main") {
                            launchSingleTop = true
                        }
                    }
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = "sales_analytics?range={range}",
            arguments = listOf(
                navArgument("range") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            SalesAnalyticsScreen(
                initialRange = backStackEntry.arguments?.getString("range"),
                onBackClick = {
                    navController.popBackStack()
                },
                onRecordSaleClick = {
                    navController.navigate("record_sale") {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("record_sale") {
            RecordSaleScreen(
                viewModel = recordSaleViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onAddProductClick = {
                    navController.navigate("add_product_to_bill") {
                        launchSingleTop = true
                    }
                },
                onScanAddNewProductClick = { scannedSku ->
                    productFormViewModel.initNewProduct(prefilledSku = scannedSku)
                    navController.navigate("add_product") {
                        launchSingleTop = true
                    }
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("add_product_to_bill") {
            AddProductToBillScreen(
                viewModel = recordSaleViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onDoneClick = {
                    navController.popBackStack()
                },
                onScanAddNewProductClick = { scannedSku ->
                    productFormViewModel.initNewProduct(prefilledSku = scannedSku)
                    navController.navigate("add_product") {
                        launchSingleTop = true
                    }
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("inventory_imported") {
            ImportInventoryUploadScreen(
                viewModel = importViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onPreviewImportClick = {
                    navController.navigate("inventory_preview")
                }
            )
        }
        composable("inventory_preview") {
            ImportInventoryPreviewScreen(
                viewModel = importViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onContinueToValidationClick = {
                    importViewModel.validateImport(
                        onSuccess = { ready ->
                            if (ready) {
                                navController.navigate("inventory_ready")
                            } else {
                                navController.navigate("inventory_validation")
                            }
                        },
                        onError = { }
                    )
                }
            )
        }
        composable("inventory_validation") {
            ImportInventoryValidationScreen(
                viewModel = importViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onValidationPassed = {
                    navController.navigate("inventory_ready")
                },
                onImportCompleted = {
                    navController.navigate("inventory_success")
                }
            )
        }
        composable("inventory_ready") {
            ImportInventoryReadyScreen(
                viewModel = importViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onImportProductsClick = {
                    navController.navigate("inventory_success")
                }
            )
        }
        composable("inventory_success") {
            InventoryImportedScreen(
                viewModel = importViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onDoneClick = {
                    inventoryViewModel.refresh(force = true)
                    navController.popBackStack("main", inclusive = false)
                }
            )
        }
        composable("add_product") {
            AddProductScreen(
                viewModel = productFormViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onDuplicateProductFound = { existingId ->
                    productDetailViewModel.loadProduct(productId = existingId)
                    navController.navigate("product_detail") {
                        launchSingleTop = true
                    }
                },
                onSuccess = { returnedSku ->
                    inventoryViewModel.refresh(force = true)
                    if (returnedSku.isNotBlank()) {
                        productDetailViewModel.loadProduct(sku = returnedSku)
                    }
                    navController.popBackStack()
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = "edit_product?suggestedPrice={suggestedPrice}",
            arguments = listOf(
                androidx.navigation.navArgument("suggestedPrice") {
                    type = androidx.navigation.NavType.StringType
                    defaultValue = ""
                }
            )
        ) {
            EditProductScreen(
                viewModel = productFormViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onDuplicateProductFound = { existingId ->
                    productDetailViewModel.loadProduct(productId = existingId)
                    navController.navigate("product_detail") {
                        launchSingleTop = true
                    }
                },
                onSuccess = { returnedSku ->
                    inventoryViewModel.refresh(force = true)
                    if (returnedSku.isNotBlank()) {
                        productDetailViewModel.loadProduct(sku = returnedSku)
                    }
                    navController.popBackStack()
                },
                onDeleted = {
                    inventoryViewModel.refresh(force = true)
                    navController.popBackStack("product_detail", inclusive = true)
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable("ai_chat") {
            AiChatScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onNavigate = { target, productId ->
                    when (target.lowercase()) {
                        "reorder" -> {
                            if (productId != null && productId > 0) {
                                reorderViewModel.selectReorderProduct(productId = productId, sku = null)
                            } else {
                                reorderViewModel.clearSelection()
                            }
                            navController.navigate("reorder_recommendation") { launchSingleTop = true }
                        }
                        "insights", "slow_moving" -> navController.navigate("slow_moving_recommendation") { launchSingleTop = true }
                        "expiry_plan", "plan" -> {
                            val route = if (productId != null && productId > 0) "expiry_plan?productId=$productId" else "expiry_plan"
                            navController.navigate(route) { launchSingleTop = true }
                        }
                        "inventory" -> navController.popBackStack("main", inclusive = false)
                        "sales", "sales_analytics" -> navController.navigate("sales_analytics") { launchSingleTop = true }
                        "purchase_orders" -> navController.navigate("purchase_orders") { launchSingleTop = true }
                        "product_detail" -> {
                            if (productId != null && productId > 0) {
                                productDetailViewModel.loadProduct(productId = productId)
                                navController.navigate("product_detail") { launchSingleTop = true }
                            } else {
                                navController.popBackStack("main", inclusive = false)
                            }
                        }
                        else -> { /* Unknown target ignored */ }
                    }
                },
                onSessionExpired = {
                    sessionManager.clearSession()
                    Toast.makeText(context, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = "expiry_plan?productId={productId}",
            arguments = listOf(
                androidx.navigation.navArgument("productId") {
                    type = androidx.navigation.NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val pid = backStackEntry.arguments?.getInt("productId") ?: -1
            com.simats.stocksense.feature.inventory.ui.ExpiryPlanScreen(
                initialProductId = pid.takeIf { it > 0 },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
