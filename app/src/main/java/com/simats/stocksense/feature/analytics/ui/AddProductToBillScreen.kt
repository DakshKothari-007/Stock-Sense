package com.simats.stocksense.feature.analytics.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simats.stocksense.core.components.*
import com.simats.stocksense.core.scanner.BarcodeScannerHelper
import com.simats.stocksense.core.theme.*
import com.simats.stocksense.core.util.NumberFormatUtil
import com.simats.stocksense.core.util.ResponsiveContainer
import com.simats.stocksense.core.util.rememberWindowSizeInfo
import com.simats.stocksense.data.model.NetworkInventoryProduct
import com.simats.stocksense.feature.inventory.icon.ProductAvatar
import com.simats.stocksense.feature.analytics.viewmodel.RecordSaleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductToBillScreen(
    viewModel: RecordSaleViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onDoneClick: () -> Unit = {},
    onScanAddNewProductClick: (String) -> Unit = {},
    onSessionExpired: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val primaryColor = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Reload products from backend on resume so stock is never stale
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.clearSearchState()
            viewModel.clearScanBanner()
        }
    }

    LaunchedEffect(Unit) {
        if (uiState.scanBanner?.isMultipleMatch != true) {
            viewModel.resetProductSearch()
        }
    }

    val handleBack: () -> Unit = {
        viewModel.clearSearchState()
        viewModel.clearScanBanner()
        onBackClick()
    }

    BackHandler(onBack = handleBack)

    LaunchedEffect(uiState.stockNoticeMessage) {
        uiState.stockNoticeMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearStockNoticeMessage()
        }
    }

    LaunchedEffect(uiState.isSessionExpired) {
        if (uiState.isSessionExpired) {
            onSessionExpired()
        }
    }

    val windowInfo = rememberWindowSizeInfo()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CreamBackground
    ) {
        ResponsiveContainer(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            maxWidth = 640.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = windowInfo.horizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                val productsCountSubtitle = remember(uiState.totalShopProductsCount, uiState.isSearching) {
                    if (uiState.totalShopProductsCount > 0) {
                        "${uiState.totalShopProductsCount} products in your shop"
                    } else if (uiState.isSearching) {
                        "Loading products..."
                    } else {
                        "— products in your shop"
                    }
                }

                // 1. Shared BoldTopBar
                BoldTopBar(
                    title = "Add product",
                    subtitle = productsCountSubtitle,
                    onBackClick = handleBack
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Search Field + Scan Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "Search name, SKU or barcode",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedInk,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = InkDark
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = InkDark,
                            unfocusedBorderColor = InkDark,
                            focusedContainerColor = RaisedSurface,
                            unfocusedContainerColor = RaisedSurface,
                            focusedTextColor = InkDark,
                            unfocusedTextColor = InkDark,
                            cursorColor = InkDark
                        ),
                        singleLine = true
                    )

                    Surface(
                        onClick = {
                            BarcodeScannerHelper.scanProductBarcode(
                                context = context,
                                onScanned = { code ->
                                    viewModel.scanBarcodeForBill(rawCode = code)
                                },
                                onUnavailable = { msg ->
                                    viewModel.showScanBanner(msg)
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MainYellow,
                        border = BorderStroke(2.dp, InkDark),
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Scan barcode",
                                tint = Color(0xFF0B1230),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Scan",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0B1230),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                uiState.scanBanner?.let { banner ->
                    Spacer(modifier = Modifier.height(10.dp))
                    BoldCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = CardWhite,
                        borderColor = InkDark,
                        borderWidth = 2.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner.message,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = InkDark,
                                modifier = Modifier.weight(1f)
                            )
                            if (banner.missingSku != null) {
                                TextButton(
                                    onClick = {
                                        val sku = banner.missingSku
                                        viewModel.clearScanBanner()
                                        onScanAddNewProductClick(sku)
                                    }
                                ) {
                                    Text(
                                        text = "Add product",
                                        color = MainBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.clearScanBanner() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = MutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Filter Segmented Chips (All, Fast selling, Low stock)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filterLabels = listOf("ALL", "FAST SELLING", "LOW STOCK")
                    filterLabels.forEachIndexed { index, label ->
                        BoldChip(
                            text = label,
                            selected = uiState.selectedFilterIndex == index,
                            onClick = { viewModel.selectFilter(index) },
                            selectedColor = MainYellow
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Products List Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (uiState.isSearching && uiState.searchResults.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MainBlue, modifier = Modifier.size(36.dp))
                        }
                    } else if (uiState.searchErrorMessage != null && uiState.searchResults.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = uiState.searchErrorMessage ?: "Failed to load products.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedInk
                                )
                                BoldButton(
                                    text = "Retry",
                                    onClick = { viewModel.loadProducts() },
                                    isPrimary = true
                                )
                            }
                        }
                    } else if (uiState.searchResults.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No products found matching your search.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedInk
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(uiState.searchResults, key = { it.id?.toString() ?: it.sku ?: "" }) { product ->
                                AddProductRowCard(
                                    product = product,
                                    quantityInBill = uiState.items.find {
                                        val idInt = when (val id = product.id) {
                                            is Number -> id.toInt()
                                            is String -> id.toDoubleOrNull()?.toInt() ?: -1
                                            else -> -1
                                        }
                                        it.productId == idInt
                                    }?.quantity ?: 0,
                                    onAddClick = { viewModel.requestAddProduct(product) }
                                )
                            }
                        }
                    }
                }

                // 5. Bottom "Done" Action Button
                val buttonText = if (uiState.totalUnitsCount > 0) {
                    "Done · ${uiState.totalUnitsCount} units in bill"
                } else {
                    "Done"
                }
                BoldButton(
                    text = buttonText,
                    onClick = {
                        viewModel.clearSearchState()
                        onDoneClick()
                    },
                    isPrimary = true
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    uiState.expiredConfirmProduct?.let { expiredProd ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissExpiredConfirm() },
            title = { Text("Expired product", fontWeight = FontWeight.Bold) },
            text = {
                Text("${expiredProd.name ?: "This product"} expired on ${expiredProd.expiryDate ?: "an earlier date"}. Sell anyway?")
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmAddExpiredProduct() }) {
                    Text("Sell anyway", color = Color(0xFFE5484D), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissExpiredConfirm() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AddProductRowCard(
    product: NetworkInventoryProduct,
    quantityInBill: Int,
    onAddClick: () -> Unit
) {
    val availableStock = RecordSaleViewModel.extractProductUnits(product)
    val isOutOfStock = availableStock <= 0
    val isLowStock = !isOutOfStock && (
        (product.minStockThreshold != null && availableStock <= product.minStockThreshold) ||
        product.status.equals("low_stock", ignoreCase = true) ||
        product.status?.contains("Low", ignoreCase = true) == true
    )

    val priceDisplay = when (val p = product.price) {
        is Number -> NumberFormatUtil.formatIndianRupees(p.toDouble())
        is String -> {
            val parsed = p.replace("₹", "").trim().toDoubleOrNull()
            if (parsed != null) NumberFormatUtil.formatIndianRupees(parsed) else p
        }
        else -> product.rawPrice?.let { NumberFormatUtil.formatIndianRupees(it) } ?: "—"
    }

    BoldCard(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp),
        backgroundColor = CardWhite,
        borderColor = InkDark,
        borderWidth = 2.dp,
        shadowOffset = 3.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Avatar
            ProductAvatar(
                name = product.name,
                category = product.category,
                size = 40.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Two-line layout Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Line 1: name (weight 1f, maxLines 2, ellipsis) and the Add / Added button on the right (fixed size)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = product.name ?: "—",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )

                    // Action Button: Add, Added · N, or Out of stock (never shrink below content width)
                    if (isOutOfStock) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PaleBlue.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, InkDark.copy(alpha = 0.3f)),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(
                                text = "Out of stock",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = OnPastelMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else if (quantityInBill > 0) {
                        Surface(
                            onClick = {
                                if (quantityInBill < availableStock) {
                                    onAddClick()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = SoftLavender,
                            border = BorderStroke(1.5.dp, InkDark),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(
                                text = "Added · $quantityInBill",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnPastelInk,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Surface(
                            onClick = onAddClick,
                            shape = RoundedCornerShape(10.dp),
                            color = MainYellow,
                            border = BorderStroke(1.5.dp, InkDark),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(
                                text = "Add",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnPastelInk,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Line 2: SKU · price on the left, and the stock info on the right as ONE short chip:
                // "89 in stock", or "Low · 6 left" in orange. Chips are single-line (maxLines 1, softWrap false, no wrap, min width wrapContent).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val skuText = product.sku ?: "—"
                    val activeOffer = product.activeOffer
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activeOffer != null) {
                            Text(
                                text = "$skuText · ${NumberFormatUtil.formatIndianRupees(activeOffer.offerPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = NumberFormatUtil.formatIndianRupees(activeOffer.originalPrice),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                ),
                                color = MutedInk,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFA7F3D0),
                                border = BorderStroke(1.dp, InkDark)
                            ) {
                                Text(
                                    text = if (activeOffer.appliesToUnits != null) {
                                        "${activeOffer.pct}% off on first ${activeOffer.appliesToUnits} units"
                                    } else {
                                        "${activeOffer.pct}% off"
                                    },
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0B1230),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Text(
                                text = "$skuText · $priceDisplay",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedInk,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    ExpiryBadge(
                        expiryStatus = product.expiryStatus,
                        daysToExpiry = product.daysToExpiry,
                        modifier = Modifier.padding(end = 6.dp)
                    )

                    // Stock info on the right as ONE short chip
                    if (isOutOfStock) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RaisedSurface,
                            border = BorderStroke(1.dp, InkDark.copy(alpha = 0.35f)),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(
                                text = "0 in stock",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MutedInk,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else if (isLowStock) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SoftLowStock,
                            border = BorderStroke(1.dp, InkDark),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(
                                text = "Low · $availableStock left",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnPastelInk,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RaisedSurface,
                            border = BorderStroke(1.dp, InkDark.copy(alpha = 0.35f)),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(
                                text = "$availableStock in stock",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkDark,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddProductToBillScreenPreview() {
    StockSenseTheme {
        AddProductToBillScreen()
    }
}

