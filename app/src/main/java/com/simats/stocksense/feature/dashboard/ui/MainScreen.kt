package com.simats.stocksense.feature.dashboard.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simats.stocksense.core.components.StockSenseBottomNavigation
import com.simats.stocksense.core.theme.CreamBackground
import com.simats.stocksense.core.theme.StockSenseTheme
import com.simats.stocksense.feature.ai.ui.DukaanMitraFloatingButton
import com.simats.stocksense.feature.dashboard.viewmodel.DashboardViewModel
import com.simats.stocksense.feature.dashboard.viewmodel.MainViewModel
import com.simats.stocksense.feature.inventory.ui.InventoryScreen
import com.simats.stocksense.feature.inventory.viewmodel.InventoryViewModel
import com.simats.stocksense.feature.reorder.viewmodel.InsightsViewModel

@Composable
fun MainScreen(
    onBackClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProductDetailClick: (com.simats.stocksense.data.model.InventoryProduct) -> Unit = {},
    onLowStockClick: (sku: String?, id: Int?) -> Unit = { _, _ -> },
    onSalesAnalyticsClick: () -> Unit = {},
    onTodaySalesClick: () -> Unit = onSalesAnalyticsClick,
    onReorderRecommendationClick: (productId: Int?, sku: String?) -> Unit = { _, _ -> },
    onReorderPriorityClick: (productId: Int?, sku: String?) -> Unit = { _, _ -> },
    onRecommendationPairsClick: () -> Unit = {},
    onSlowMovingRecommendationClick: () -> Unit = {},
    onClearancePriorityClick: (productId: Int?, sku: String?) -> Unit = { _, _ -> },
    onInventoryImportedClick: () -> Unit = {},
    onAddProductClick: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    onStaffClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onResetPassword: (String, String, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(true, null) },
    onSignOutClick: () -> Unit = {},
    onDeleteAccountClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onOffersClick: () -> Unit = {},
    onExpiryPlanClick: (productId: Int?) -> Unit = {},
    insightsViewModel: InsightsViewModel = viewModel(),
    dashboardViewModel: DashboardViewModel = viewModel(),
    inventoryViewModel: InventoryViewModel = viewModel(),
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val saveableStateHolder = rememberSaveableStateHolder()

    // System back button on a non-Home tab returns to Home with slide animation to the left
    BackHandler(enabled = uiState.selectedTab != 0) {
        viewModel.selectTab(0)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CreamBackground
    ) {
        Scaffold(
            bottomBar = {
                StockSenseBottomNavigation(
                    selectedTab = uiState.selectedTab,
                    onTabSelected = { viewModel.selectTab(it) }
                )
            },
            containerColor = CreamBackground
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            val direction = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> direction * fullWidth }
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            )).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth -> -direction * fullWidth }
                                ) + fadeOut(
                                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                                )
                            )
                        },
                        label = "MainTabTransition",
                        modifier = Modifier.fillMaxSize()
                    ) { tabIndex ->
                        saveableStateHolder.SaveableStateProvider(key = tabIndex) {
                            when (tabIndex) {
                                0 -> DashboardHomeScreen(
                                    viewModel = dashboardViewModel,
                                    avatarCode = uiState.storeProfile.avatar,
                                    ownerName = uiState.storeProfile.ownerName,
                                    onAvatarClick = onAvatarClick,
                                    onNotificationsClick = onNotificationsClick,
                                    onLowStockClick = onLowStockClick,
                                    onSlowMovingClick = onSlowMovingRecommendationClick,
                                    onAnalyticsClick = onSalesAnalyticsClick,
                                    onTodaySalesClick = onTodaySalesClick,
                                    onInsightsClick = { viewModel.selectTab(2) },
                                    onReorderPriorityClick = onReorderPriorityClick,
                                    onFreeUpStockClick = onClearancePriorityClick,
                                    onImportClick = onInventoryImportedClick,
                                    onExpiringClick = { onExpiryPlanClick(null) }
                                )
                                1 -> InventoryScreen(
                                    viewModel = inventoryViewModel,
                                    onImportDataClick = onInventoryImportedClick,
                                    onAddProductClick = onAddProductClick,
                                    onProductClick = onProductDetailClick,
                                    onExpiryBadgeClick = { prod -> onExpiryPlanClick(prod.id.toIntOrNull()) }
                                )
                                2 -> InsightsContent(
                                    storeName = uiState.storeProfile.name.takeIf { it.isNotBlank() },
                                    onReorderClick = onReorderRecommendationClick,
                                    onMoveBiscuitsClick = onSlowMovingRecommendationClick,
                                    onTeaPairClick = onRecommendationPairsClick,
                                    onOffersClick = onOffersClick,
                                    viewModel = insightsViewModel
                                )
                                3 -> ProfileContent(
                                    storeProfile = uiState.storeProfile,
                                    isProfileLoading = uiState.isProfileLoading,
                                    profileErrorMessage = uiState.profileErrorMessage,
                                    onRetryClick = { viewModel.refreshProfile() },
                                    onUpdateShop = { name, loc, type, gstin, cb ->
                                        viewModel.updateShop(name, loc, type, gstin, cb)
                                    },
                                    onShopNameChange = { viewModel.updateShopName(it) },
                                    onUserNameChange = { viewModel.updateUserName(it) },
                                    onEmailChange = { viewModel.updateEmail(it) },
                                    onUpdateProfile = { name, email, cb ->
                                        viewModel.updateUserProfile(name, email, cb)
                                    },
                                    onResetPassword = onResetPassword,
                                    onAvatarClick = onAvatarClick,
                                    onStaffClick = onStaffClick,
                                    onSettingsClick = onSettingsClick,
                                    onSignOutClick = onSignOutClick,
                                    onDeleteAccountClick = onDeleteAccountClick
                                )
                            }
                        }
                    }

                    // Dukaan Mitra Floating Action Button (Home, Inventory, Insights only)
                    if (uiState.selectedTab in 0..2) {
                        val fabBottomPadding = if (uiState.selectedTab == 1) 88.dp else 16.dp
                        DukaanMitraFloatingButton(
                            onClick = onAiChatClick,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = fabBottomPadding)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    StockSenseTheme {
        MainScreen()
    }
}
