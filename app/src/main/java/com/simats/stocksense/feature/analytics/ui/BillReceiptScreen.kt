package com.simats.stocksense.feature.analytics.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simats.stocksense.core.components.*
import com.simats.stocksense.core.theme.*
import com.simats.stocksense.core.util.ResponsiveContainer
import com.simats.stocksense.core.util.rememberWindowSizeInfo
import com.simats.stocksense.feature.analytics.model.BillReceiptData
import com.simats.stocksense.feature.analytics.model.PhoneNumberValidationResult
import com.simats.stocksense.feature.analytics.util.ReceiptFormatter
import com.simats.stocksense.feature.analytics.util.ReceiptPdfGenerator

private val PaperWhite = Color(0xFFFFFFFF)
private val PaperInk = Color(0xFF0B1230)
private val PaperMuted = Color(0xFF4A5275)

private val ZigzagReceiptShape = GenericShape { size, _ ->
    val toothW = 18f
    val toothH = 10f
    val teeth = (size.width / toothW).toInt().coerceAtLeast(10)
    val step = size.width / teeth

    moveTo(0f, toothH)
    for (i in 0 until teeth) {
        val midX = i * step + step / 2f
        val endX = (i + 1) * step
        lineTo(midX, 0f)
        lineTo(endX, toothH)
    }
    lineTo(size.width, size.height - toothH)
    for (i in teeth downTo 1) {
        val midX = (i - 1) * step + step / 2f
        val endX = (i - 1) * step
        lineTo(midX, size.height)
        lineTo(endX, size.height - toothH)
    }
    close()
}

@Composable
private fun ReceiptBarcodeStrip(billNo: String, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth(0.72f)
            .height(26.dp)
    ) {
        val clean = billNo.ifBlank { "INV" }
        val pattern = mutableListOf(2, 1, 2)
        clean.forEach { ch ->
            val code = ch.code
            for (bit in 0 until 6) {
                pattern.add(if (((code shr bit) and 1) == 1) 2 else 1)
            }
        }
        pattern.addAll(listOf(2, 1, 2))
        val totalUnits = pattern.sum().toFloat().coerceAtLeast(1f)
        val unitW = size.width / totalUnits
        var x = 0f
        pattern.forEachIndexed { idx, w ->
            val bw = w * unitW
            if (idx % 2 == 0) {
                drawRect(
                    color = PaperInk,
                    topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                    size = androidx.compose.ui.geometry.Size(bw, size.height)
                )
            }
            x += bw
        }
    }
}

@Composable
fun DottedDivider(
    modifier: Modifier = Modifier,
    color: Color = PaperInk.copy(alpha = 0.35f),
    dotWidth: Dp = 4.dp,
    dotSpacing: Dp = 3.dp,
    strokeWidth: Dp = 1.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(strokeWidth)
    ) {
        val pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(dotWidth.toPx(), dotSpacing.toPx()),
            0f
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
            strokeWidth = strokeWidth.toPx(),
            pathEffect = pathEffect
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillReceiptScreen(
    bill: BillReceiptData,
    onRecordAnotherSaleClick: () -> Unit = {},
    onDoneClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val windowInfo = rememberWindowSizeInfo()
    var showShareSheet by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CreamBackground
    ) {
        ResponsiveContainer(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            maxWidth = 560.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = windowInfo.horizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                BoldTopBar(
                    title = "Bill receipt",
                    subtitle = bill.shopName.ifBlank { "StockSense" },
                    onBackClick = onDoneClick
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val subtotal = if (bill.bundleDiscount > 0.0) bill.totalAmount + bill.bundleDiscount else bill.totalAmount
                    val billedBy = bill.billedBy?.takeIf { it.isNotBlank() } ?: "Owner"

                    // Paper Till Receipt Strip (always light, narrow ~80mm look, zigzag top/bottom)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 330.dp)
                            .shadow(elevation = 6.dp, shape = ZigzagReceiptShape, clip = false)
                            .background(color = PaperWhite, shape = ZigzagReceiptShape)
                            .padding(horizontal = 18.dp, vertical = 22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. Centered Header: Shop Name, optional location, optional GSTIN
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = bill.shopName.ifBlank { "StockSense Store" }.uppercase(),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperInk,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                if (!bill.location.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = bill.location.trim(),
                                        fontFamily = FontFamily.Monospace,
                                        color = PaperMuted,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (!bill.gstin.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "GSTIN: ${bill.gstin.trim()}",
                                        fontFamily = FontFamily.Monospace,
                                        color = PaperMuted,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            DottedDivider()

                            // 2. Meta lines: Bill No, Date and time, Billed by
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Bill No", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = PaperMuted)
                                    Text(
                                        text = bill.billNo,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PaperInk
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Date", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = PaperMuted)
                                    Text(
                                        text = bill.dateFormatted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = PaperInk
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Cashier", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = PaperMuted)
                                    Text(
                                        text = billedBy,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = PaperInk
                                    )
                                }
                            }

                            DottedDivider()

                            // 3. Table Header: ITEM | AMOUNT
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ITEM",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperInk
                                )
                                Text(
                                    text = "AMOUNT",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperInk
                                )
                            }

                            DottedDivider()

                            // 4. Two-Line Items List
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (bill.items.isEmpty()) {
                                    Text(
                                        text = "No items in this bill",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = PaperMuted,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                } else {
                                    bill.items.forEach { item ->
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = item.name,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = PaperInk
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                val offerSuffix = if (item.offerDiscountPct != null && item.originalPrice != null) {
                                                    " (was ₹${Math.round(item.originalPrice)}, ${item.offerDiscountPct.toInt()}% off)"
                                                } else ""
                                                Text(
                                                    text = "${item.quantity} x ${ReceiptFormatter.formatPlainAmount(item.unitPrice)}$offerSuffix",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    color = PaperMuted,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Text(
                                                    text = ReceiptFormatter.formatPlainAmount(item.lineTotal),
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PaperInk
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            DottedDivider()

                            // 5. Items & Qty, Sub total, Bundle discount, TOTAL, You saved
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Items: ${bill.items.distinctBy { it.productId ?: it.name }.size}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = PaperMuted
                                )
                                Text(
                                    text = "Qty: ${bill.items.sumOf { it.quantity }}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = PaperMuted
                                )
                            }

                            val offerSavings = bill.items.sumOf { item ->
                                val orig = item.originalPrice
                                if (orig != null && orig > item.unitPrice && item.offerDiscountPct != null && item.offerDiscountPct > 0.0) {
                                    (orig - item.unitPrice) * item.quantity
                                } else 0.0
                            }
                            if (offerSavings > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Offer savings",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PaperInk
                                    )
                                    Text(
                                        text = "-${ReceiptFormatter.formatPlainAmount(offerSavings)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PaperInk
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Sub total", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = PaperMuted)
                                Text(
                                    text = ReceiptFormatter.formatPlainAmount(subtotal),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = PaperInk
                                )
                            }

                            if (bill.bundleDiscount > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Bundle discount",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PaperInk
                                    )
                                    Text(
                                        text = "-${ReceiptFormatter.formatPlainAmount(bill.bundleDiscount)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PaperInk
                                    )
                                }
                            }

                            DottedDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TOTAL",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperInk
                                )
                                Text(
                                    text = ReceiptFormatter.formatAmount(bill.totalAmount),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperInk
                                )
                            }

                            if (bill.bundleDiscount > 0.0) {
                                Text(
                                    text = "YOU SAVED ${ReceiptFormatter.formatAmount(bill.bundleDiscount)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaperInk,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            DottedDivider()

                            // 6. Footer & small bill barcode
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Thank you for shopping!",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = PaperMuted,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Visit again",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = PaperMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ReceiptBarcodeStrip(billNo = bill.billNo)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 7. Bottom Action Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoldButton(
                        text = "Share receipt",
                        onClick = { showShareSheet = true },
                        isPrimary = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BoldButton(
                                text = "Record another",
                                onClick = onRecordAnotherSaleClick,
                                isPrimary = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BoldButton(
                                text = "Done",
                                onClick = onDoneClick,
                                isPrimary = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    // Share / Send to Customer Bottom Sheet
    if (showShareSheet) {
        SendToCustomerBottomSheet(
            bill = bill,
            onDismiss = { showShareSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendToCustomerBottomSheet(
    bill: BillReceiptData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var phoneInput by remember { mutableStateOf("") }
    var phoneError by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            phoneInput = ""
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = CardWhite,
        dragHandle = { BottomSheetDefaults.DragHandle(color = InkDark.copy(alpha = 0.4f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Send receipt to customer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = "Enter customer's mobile number for direct WhatsApp sharing, or leave empty to open the standard share menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
            }

            // Customer Phone Number field (Optional, ephemeral, never stored)
            BoldTextField(
                value = phoneInput,
                onValueChange = {
                    phoneInput = it
                    phoneError = null
                },
                label = "Customer phone number (Optional)",
                placeholderText = "e.g. 98765 43210",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = phoneError != null,
                errorMessage = phoneError,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = MutedInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            // Primary: Share PDF Button
            BoldButton(
                text = "Share receipt (PDF)",
                isPrimary = true,
                onClick = {
                    val validationResult = ReceiptFormatter.cleanPhoneNumber(phoneInput)
                    when (validationResult) {
                        is PhoneNumberValidationResult.Invalid -> {
                            phoneError = validationResult.errorMessage
                        }
                        is PhoneNumberValidationResult.Valid -> {
                            sharePdfViaWhatsApp(
                                context = context,
                                bill = bill,
                                cleanNumber = validationResult.formattedNumber
                            )
                            phoneInput = "" // drop immediately
                            onDismiss()
                        }
                        is PhoneNumberValidationResult.Empty -> {
                            sharePdfNormal(context = context, bill = bill)
                            phoneInput = "" // drop immediately
                            onDismiss()
                        }
                    }
                }
            )

            // Fallback: Text-only wa.me link
            TextButton(
                onClick = {
                    val validationResult = ReceiptFormatter.cleanPhoneNumber(phoneInput)
                    val targetNumber = when (validationResult) {
                        is PhoneNumberValidationResult.Valid -> validationResult.formattedNumber
                        is PhoneNumberValidationResult.Empty -> null
                        is PhoneNumberValidationResult.Invalid -> {
                            phoneError = validationResult.errorMessage
                            return@TextButton
                        }
                    }

                    shareTextViaWaMe(context = context, bill = bill, phoneNumber = targetNumber)
                    phoneInput = "" // drop immediately
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Share as text link (wa.me)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MainBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun sharePdfViaWhatsApp(context: Context, bill: BillReceiptData, cleanNumber: String) {
    try {
        val (_, uri) = ReceiptPdfGenerator.generateReceiptPdf(context, bill)

        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            setPackage("com.whatsapp")
            putExtra("jid", "$cleanNumber@s.whatsapp.net")
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Here is your bill from ${bill.shopName}: ${bill.billNo}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(whatsappIntent)
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "Could not open WhatsApp directly. Opening share options...",
            Toast.LENGTH_LONG
        ).show()
        sharePdfNormal(context, bill)
    }
}

private fun sharePdfNormal(context: Context, bill: BillReceiptData) {
    try {
        val (_, uri) = ReceiptPdfGenerator.generateReceiptPdf(context, bill)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Bill Receipt - ${bill.billNo}")
            putExtra(Intent.EXTRA_TEXT, "Bill Receipt from ${bill.shopName} - ${bill.billNo}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Share Bill Receipt")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to share receipt: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareTextViaWaMe(context: Context, bill: BillReceiptData, phoneNumber: String?) {
    try {
        val waMeUrl = ReceiptFormatter.buildWaMeUrl(phoneNumber, bill)
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waMeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open WhatsApp link: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

