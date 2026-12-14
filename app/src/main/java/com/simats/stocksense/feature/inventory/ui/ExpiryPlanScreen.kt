package com.simats.stocksense.feature.inventory.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simats.stocksense.core.components.BoldButton
import com.simats.stocksense.core.components.BoldCard
import com.simats.stocksense.core.theme.*
import com.simats.stocksense.data.model.ExpiryExpiredItemDto
import com.simats.stocksense.data.model.ExpiryPlanItemDto
import com.simats.stocksense.feature.inventory.viewmodel.ExpiryPlanViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun wholeRs(v: Double?): String = "₹${(v ?: 0.0).roundToInt()}"

private data class StartOfferTarget(
    val item: ExpiryPlanItemDto,
    val planType: String,
    val fromPrice: Double,
    val toPrice: Double,
    val effectivePct: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryPlanScreen(
    initialProductId: Int? = null,
    onBack: () -> Unit,
    viewModel: ExpiryPlanViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var expandedProductId by remember(initialProductId) { mutableStateOf(initialProductId) }
    val selectedTabByProduct = remember { mutableStateMapOf<Int, String>() }
    var onTrackExpanded by remember { mutableStateOf(false) }
    var writeOffTarget by remember { mutableStateOf<ExpiryExpiredItemDto?>(null) }
    var startOfferTarget by remember { mutableStateOf<StartOfferTarget?>(null) }
    var stopOfferTarget by remember { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(initialProductId, state.items) {
        val targetId = initialProductId ?: return@LaunchedEffect
        val idx = state.items.indexOfFirst { it.productId == targetId }
        if (idx >= 0) {
            expandedProductId = targetId
            // Offset by header items (summary + optional expired section)
            val headerCount = 1 + if (state.expiredItems.isNotEmpty()) 1 else 0
            listState.animateScrollToItem(headerCount + idx)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Expiry Offer Plans",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadPlans() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            state.isLoading && state.items.isEmpty() && state.expiredItems.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MainBlue)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Generating AI expiry offer plans…",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "This can take a few seconds.",
                        fontSize = 12.sp,
                        color = MutedInk
                    )
                }
            }

            state.errorMessage != null && state.items.isEmpty() && state.expiredItems.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BoldCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Could not load expiry plans",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE5484D)
                            )
                            Text(
                                text = state.errorMessage.orEmpty(),
                                fontSize = 13.sp,
                                color = MutedInk
                            )
                            BoldButton(
                                text = "Retry",
                                onClick = { viewModel.loadPlans() }
                            )
                        }
                    }
                }
            }

            else -> {
                val totalValueAtRisk = state.items.sumOf { it.valueAtRisk.roundToInt() }
                val totalExpiredLoss = state.expiredItems.sumOf { it.lossAtCost.roundToInt() }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top summary
                    item(key = "summary") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BoldCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = MainYellow,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "NEEDS OFFER",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0B1230)
                                    )
                                    Text(
                                        text = "${state.items.size}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0B1230)
                                    )
                                    Text(
                                        text = "Value: ₹$totalValueAtRisk",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0B1230)
                                    )
                                }
                            }
                            BoldCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = MaterialTheme.colorScheme.surface,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "EXPIRED / ON TRACK",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MutedInk
                                    )
                                    Text(
                                        text = "${state.expiredItems.size} / ${state.onTrackItems.size}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Expired loss, last 30 days: Rs ${state.expiredLossTotal.roundToInt()}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MutedInk
                                    )
                                }
                            }
                        }
                    }

                    // Red section for expired items (no write-off button as endpoint does not exist)
                    if (state.expiredItems.isNotEmpty()) {
                        item(key = "expired_section") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFE5484D).copy(alpha = 0.12f))
                                    .border(2.dp, Color(0xFFE5484D), RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = Color(0xFFE5484D),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Expired Products — Remove From Shelf",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = Color(0xFFE5484D)
                                        )
                                    }
                                    state.expiredItems.forEach { ex ->
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ex.name,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Remove from shelf, loss Rs ${ex.lossAtCost.roundToInt()}",
                                                        fontSize = 12.sp,
                                                        color = Color(0xFFE5484D),
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    text = "${ex.units} u",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFE5484D)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { writeOffTarget = ex },
                                                shape = RoundedCornerShape(10.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFE5484D)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE5484D)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Text("Remove ${ex.units} expired units", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable offer plan cards
                    itemsIndexed(state.items, key = { _, it -> it.productId }) { _, item ->
                        ExpiryPlanProductCard(
                            item = item,
                            sellingPrice = state.sellingPriceByProductId[item.productId],
                            isExpanded = expandedProductId == item.productId,
                            selectedPlanKey = selectedTabByProduct[item.productId] ?: item.chosenPlan,
                            onToggleExpand = {
                                expandedProductId = if (expandedProductId == item.productId) null else item.productId
                                if (!selectedTabByProduct.containsKey(item.productId)) {
                                    selectedTabByProduct[item.productId] = item.chosenPlan
                                }
                            },
                            onSelectPlanTab = { key -> selectedTabByProduct[item.productId] = key },
                            onRequestStartOffer = { planType, fromPrice, toPrice, effectivePct ->
                                startOfferTarget = StartOfferTarget(item, planType, fromPrice, toPrice, effectivePct)
                            },
                            onRequestStopOffer = {
                                stopOfferTarget = item.productId to item.name
                            }
                        )
                    }

                    // Today's offers list (running offers only)
                    item(key = "todays_offers") {
                        BoldCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Today's Offers",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (state.activeOffers.isEmpty()) {
                                    Text(
                                        text = "No offers running. Start a plan to see today's offers here.",
                                        fontSize = 13.sp,
                                        color = MutedInk
                                    )
                                } else {
                                    state.activeOffers.forEach { ao ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = ao.name ?: "Product #${ao.productId ?: 0}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val offerUnitsSuffix = (ao.appliesToUnits ?: ao.units)?.let { " on $it units" }.orEmpty()
                                            Text(
                                                text = "${wholeRs(ao.offerPrice)} (${ao.pct}% off$offerUnitsSuffix)",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Collapsed on_track_items
                    if (state.onTrackItems.isNotEmpty()) {
                        item(key = "on_track") {
                            BoldCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = MaterialTheme.colorScheme.surface,
                                contentPadding = PaddingValues(14.dp),
                                onClick = { onTrackExpanded = !onTrackExpanded }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "On-track items (${state.onTrackItems.size}) — no plan",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Icon(
                                            if (onTrackExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = null
                                        )
                                    }
                                    if (onTrackExpanded) {
                                        state.onTrackItems.forEach { ot ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(ot.name, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                                Text("${ot.daysLeft}d left · no plan", fontSize = 12.sp, color = MutedInk)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    writeOffTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!state.isWritingOff) writeOffTarget = null },
            title = { Text("Remove expired stock?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove ${target.units} expired units (₹${target.lossAtCost.roundToInt()})? Fresh stock stays.")
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isWritingOff,
                    onClick = {
                        viewModel.writeOffExpired(
                            item = target,
                            onSuccess = { msg ->
                                writeOffTarget = null
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onError = { errMsg ->
                                writeOffTarget = null
                                coroutineScope.launch { snackbarHostState.showSnackbar(errMsg) }
                            }
                        )
                    }
                ) {
                    Text("Remove", color = Color(0xFFE5484D), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isWritingOff,
                    onClick = { writeOffTarget = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    startOfferTarget?.let { target ->
        val targetItem = target.item
        val planType = target.planType
        val days = if (targetItem.daysLeft > 0) targetItem.daysLeft else 1
        AlertDialog(
            onDismissRequest = { if (!state.isOfferActionRunning) startOfferTarget = null },
            title = { Text("Start offer plan?", fontWeight = FontWeight.Bold) },
            text = {
                val batchUnits = targetItem.batchUnits ?: targetItem.units
                val expCal = java.util.Calendar.getInstance()
                expCal.add(java.util.Calendar.DAY_OF_YEAR, targetItem.daysLeft)
                val expLabel = java.text.SimpleDateFormat("d MMM", java.util.Locale.ENGLISH).format(expCal.time)
                Text("This offer applies only to the $batchUnits units expiring $expLabel. Other stock stays at the normal price. Billing applies it automatically.")
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isOfferActionRunning,
                    onClick = {
                        viewModel.startOffer(
                            productId = targetItem.productId,
                            productName = targetItem.name,
                            planType = planType,
                            onSuccess = { msg ->
                                startOfferTarget = null
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onError = { errMsg ->
                                startOfferTarget = null
                                coroutineScope.launch { snackbarHostState.showSnackbar(errMsg) }
                            }
                        )
                    }
                ) {
                    Text("Start plan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isOfferActionRunning,
                    onClick = { startOfferTarget = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    stopOfferTarget?.let { (pid, name) ->
        AlertDialog(
            onDismissRequest = { if (!state.isOfferActionRunning) stopOfferTarget = null },
            title = { Text("Stop active offer?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Stop the running offer for $name? Billing will revert to the regular selling price.")
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isOfferActionRunning,
                    onClick = {
                        viewModel.stopOffer(
                            productId = pid,
                            productName = name,
                            onSuccess = { msg ->
                                stopOfferTarget = null
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onError = { errMsg ->
                                stopOfferTarget = null
                                coroutineScope.launch { snackbarHostState.showSnackbar(errMsg) }
                            }
                        )
                    }
                ) {
                    Text("Stop offer", color = Color(0xFFE5484D), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isOfferActionRunning,
                    onClick = { stopOfferTarget = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ExpiryPlanProductCard(
    item: ExpiryPlanItemDto,
    sellingPrice: Double?,
    isExpanded: Boolean,
    selectedPlanKey: String,
    onToggleExpand: () -> Unit,
    onSelectPlanTab: (String) -> Unit,
    onRequestStartOffer: (planType: String, fromPrice: Double, toPrice: Double, effectivePct: Int) -> Unit,
    onRequestStopOffer: () -> Unit
) {
    val isAi = item.source == "ai"
    val gentlePlan = item.plans?.get("gentle")
    val balancedPlan = item.plans?.get("balanced")
    val aggressivePlan = item.plans?.get("aggressive")
    val allPlansIdentical = gentlePlan != null && balancedPlan != null && aggressivePlan != null &&
        gentlePlan.endPrice == balancedPlan.endPrice &&
        balancedPlan.endPrice == aggressivePlan.endPrice &&
        gentlePlan.effectivePct == balancedPlan.effectivePct &&
        balancedPlan.effectivePct == aggressivePlan.effectivePct
    val effectivePlanKey = if (allPlansIdentical) item.chosenPlan else selectedPlanKey
    val activeRows = item.plans?.get(effectivePlanKey)?.rows ?: item.rows.orEmpty()

    BoldCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = MaterialTheme.colorScheme.surface,
        contentPadding = PaddingValues(14.dp),
        onClick = onToggleExpand
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.name,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (item.expiryStatus == "urgent") Color(0xFFFF9F5A) else MainYellow)
                                .border(1.dp, InkDark, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (item.daysLeft == 0) "Today" else "${item.daysLeft}d left",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0B1230)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isAi) Color(0xFFC9B8FF) else MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, InkDark, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isAi) "AI suggestion" else "Rule-based",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAi) Color(0xFF0B1230) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val batchUnitsVal = item.batchUnits ?: item.units
                    val totalUnitsVal = item.totalUnits ?: item.units
                    val expDateLabel = remember(item.daysLeft) {
                        val cal = java.util.Calendar.getInstance()
                        cal.add(java.util.Calendar.DAY_OF_YEAR, item.daysLeft)
                        java.text.SimpleDateFormat("d MMM", java.util.Locale.ENGLISH).format(cal.time)
                    }
                    Text(
                        text = "$batchUnitsVal units expire $expDateLabel ($totalUnitsVal in stock) · At risk: ${item.atRiskUnits} · Value: ${wholeRs(item.valueAtRisk)}",
                        fontSize = 11.sp,
                        color = MutedInk
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (item.activeOffer != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFA7F3D0))
                                .border(1.dp, InkDark, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            val runUnits = item.activeOffer.appliesToUnits ?: item.batchUnits ?: item.units
                            val expText = item.activeOffer.batchExpiryDate?.let { raw ->
                                try {
                                    val p = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
                                    val f = java.text.SimpleDateFormat("d MMM", java.util.Locale.ENGLISH)
                                    p.parse(raw)?.let { " (exp ${f.format(it)})" }.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }
                            }.orEmpty()
                            Text(
                                text = "Running · ${item.activeOffer.pct}% off today · $runUnits units$expText",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0B1230),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = item.chosenPlan.replaceFirstChar { it.uppercase() },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MainBlue
                        )
                        Text(
                            text = "${item.todayDiscountPct}% off · ${wholeRs(item.todayPrice)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isExpanded) {
                HorizontalDivider()

                if (!item.reason.isNullOrBlank()) {
                    Text(text = item.reason, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                if (!item.tip.isNullOrBlank()) {
                    Text(
                        text = "Tip: ${item.tip}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MutedInk
                    )
                }
                if (!item.pairProductName.isNullOrBlank()) {
                    Text(
                        text = "Bundle partner: ${item.pairProductName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MainBlue
                    )
                }
                if (!item.marginNote.isNullOrBlank()) {
                    Text(
                        text = item.marginNote,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309)
                    )
                }

                // Plan tabs (or single Offer plan when all 3 plans are identical)
                if (allPlansIdentical) {
                    Text(
                        text = "This product has little margin, so all three plans give the same offer.",
                        fontSize = 11.sp,
                        color = MutedInk
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MainYellow)
                                .border(1.5.dp, InkDark, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Offer plan",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0B1230)
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("gentle", "balanced", "aggressive").forEach { planKey ->
                            if (item.plans?.containsKey(planKey) == true) {
                                val selected = effectivePlanKey == planKey
                                val isRecommended = item.chosenPlan == planKey
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) MainYellow else MaterialTheme.colorScheme.surfaceVariant)
                                        .border(1.5.dp, InkDark, RoundedCornerShape(8.dp))
                                        .clickable { onSelectPlanTab(planKey) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = planKey.replaceFirstChar { it.uppercase() } + if (isRecommended) " ★" else "",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color(0xFF0B1230) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (item.activeOffer != null) {
                    BoldButton(
                        text = "Stop offer",
                        onClick = onRequestStopOffer,
                        modifier = Modifier.fillMaxWidth(),
                        isPrimary = false,
                        containerColor = Color(0xFFFFE5E7),
                        contentColor = Color(0xFFE5484D)
                    )
                } else if (item.offerPossible == false) {
                    Text(
                        text = "No margin for an offer on this product",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MutedInk
                    )
                } else {
                    val activeOption = item.plans?.get(effectivePlanKey)
                    val canStart = activeOption?.canStart != false
                    val firstRow = activeRows.firstOrNull()
                    val lastRow = activeRows.lastOrNull()
                    val firstRowPrice = firstRow?.price ?: firstRow?.offerPrice ?: item.todayPrice
                    val firstRowPct = firstRow?.discountPct ?: item.todayDiscountPct
                    val inferredSellingPrice = if (firstRowPct in 1..99) {
                        kotlin.math.round(firstRowPrice / (1.0 - firstRowPct / 100.0))
                    } else firstRowPrice
                    val fromPrice = sellingPrice ?: item.activeOffer?.originalPrice ?: inferredSellingPrice
                    val toPrice = activeOption?.endPrice ?: lastRow?.price ?: lastRow?.offerPrice ?: firstRowPrice
                    val effectivePct = activeOption?.effectivePct
                        ?: if (fromPrice > 0) kotlin.math.round(((fromPrice - toPrice) / fromPrice) * 100.0).toInt() else 0
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BoldButton(
                            text = if (!allPlansIdentical && item.chosenPlan == effectivePlanKey) "Start this plan (AI recommended)" else "Start this plan",
                            onClick = { onRequestStartOffer(effectivePlanKey, fromPrice, toPrice, effectivePct) },
                            enabled = canStart,
                            modifier = Modifier.fillMaxWidth(),
                            isPrimary = true
                        )
                        if (!canStart && !activeOption?.noOfferReason.isNullOrBlank()) {
                            Text(
                                text = activeOption?.noOfferReason.orEmpty(),
                                fontSize = 11.sp,
                                color = MutedInk
                            )
                        }
                    }
                }

                // Day-by-day table
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, InkDark, RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Date", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1.4f))
                        Text("Disc", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.7f))
                        Text("Price", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.8f))
                        Text("Profit", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.8f))
                    }
                    HorizontalDivider()
                    activeRows.forEach { r ->
                        val rowPrice = r.price ?: r.offerPrice ?: 0.0
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (r.isSummary == true && !r.label.isNullOrBlank()) r.label else r.date.orEmpty(),
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1.4f),
                                maxLines = 2
                            )
                            Text("${r.discountPct ?: 0}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                            Text(wholeRs(rowPrice), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.8f))
                            Text(
                                text = r.profitPerUnit?.let { wholeRs(it) } ?: "—",
                                fontSize = 11.sp,
                                color = MutedInk,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}
