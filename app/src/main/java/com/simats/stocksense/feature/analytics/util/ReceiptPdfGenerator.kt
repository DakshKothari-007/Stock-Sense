package com.simats.stocksense.feature.analytics.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.simats.stocksense.feature.analytics.model.BillReceiptData
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ReceiptPdfGenerator {

    // 80mm width in PDF points: (80mm / 25.4mm) * 72 points ≈ 226.77 points
    private const val PAGE_WIDTH_POINTS = 227

    private fun formatPdfAmount(amount: Double, supportsRupee: Boolean): String {
        val formatted = ReceiptFormatter.formatAmount(amount)
        return if (supportsRupee) formatted else formatted.replace("₹", "Rs.")
    }

    /**
     * Splits text into wrapped lines that fit within maxWidth according to paint.
     */
    fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(candidate) <= maxWidth) {
                if (currentLine.isNotEmpty()) currentLine.append(" ")
                currentLine.append(word)
            } else {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine.toString())
                    currentLine = StringBuilder()
                }
                if (paint.measureText(word) > maxWidth) {
                    var remaining = word
                    while (paint.measureText(remaining) > maxWidth) {
                        val count = paint.breakText(remaining, true, maxWidth, null)
                        if (count <= 0) break
                        lines.add(remaining.substring(0, count))
                        remaining = remaining.substring(count)
                    }
                    if (remaining.isNotEmpty()) {
                        currentLine.append(remaining)
                    }
                } else {
                    currentLine.append(word)
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return if (lines.isEmpty()) listOf(text) else lines
    }

    /**
     * Draws a small deterministic barcode strip for the bill number using Canvas rectangles (no library needed).
     */
    private fun drawBillBarcode(canvas: Canvas, billNo: String, left: Float, top: Float, width: Float, height: Float) {
        val barPaint = Paint().apply {
            color = Color.rgb(11, 18, 48)
            style = Paint.Style.FILL
        }
        val clean = billNo.ifBlank { "INV" }
        val pattern = mutableListOf<Int>()
        // Guard bars
        pattern.addAll(listOf(2, 1, 2))
        clean.forEach { ch ->
            val code = ch.code
            for (bit in 0 until 6) {
                pattern.add(if (((code shr bit) and 1) == 1) 2 else 1)
            }
        }
        pattern.addAll(listOf(2, 1, 2))

        val totalUnits = pattern.sum().toFloat()
        val unitWidth = (width * 0.7f) / max(1f, totalUnits)
        var x = left + (width - totalUnits * unitWidth) / 2f
        pattern.forEachIndexed { idx, w ->
            val bw = w * unitWidth
            if (idx % 2 == 0) {
                canvas.drawRect(x, top, x + bw, top + height, barPaint)
            }
            x += bw
        }
    }

    /**
     * Generates an 80mm paper till-receipt PDF using Android's built-in PdfDocument.
     */
    fun generateReceiptPdf(context: Context, bill: BillReceiptData): Pair<File, Uri> {
        val document = PdfDocument()

        val inkColor = Color.rgb(11, 18, 48)
        val mutedColor = Color.rgb(65, 72, 95)

        val titlePaint = Paint().apply {
            color = inkColor
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val subtitlePaint = Paint().apply {
            color = mutedColor
            textSize = 7.2f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val metaPaint = Paint().apply {
            color = mutedColor
            textSize = 7.2f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }

        val metaBoldPaint = Paint().apply {
            color = inkColor
            textSize = 7.2f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = inkColor
            textSize = 6.8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }

        val bodyPaint = Paint().apply {
            color = inkColor
            textSize = 7.0f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }

        val totalLabelPaint = Paint().apply {
            color = inkColor
            textSize = 9.2f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }

        val totalAmountPaint = Paint().apply {
            color = inkColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        val savedPaint = Paint().apply {
            color = inkColor
            textSize = 7.6f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val footerPaint = Paint().apply {
            color = mutedColor
            textSize = 7.2f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val dashPaint = Paint().apply {
            color = Color.rgb(120, 128, 150)
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(3f, 2.5f), 0f)
            isAntiAlias = true
        }

        val zigzagPaint = Paint().apply {
            color = Color.rgb(225, 228, 236)
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        val supportsRupee = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            bodyPaint.hasGlyph("₹") && totalAmountPaint.hasGlyph("₹")
        } else {
            false
        }

        val leftMargin = 11f
        val rightMargin = (PAGE_WIDTH_POINTS - 11).toFloat()
        val contentWidth = rightMargin - leftMargin
        val centerX = PAGE_WIDTH_POINTS / 2f
        val itemLineHeight = 9.8f
        val itemSpacing = 4.5f

        val shopTitle = bill.shopName.ifBlank { "StockSense Store" }.uppercase()
        val shopTitleLines = wrapText(shopTitle, titlePaint, contentWidth)
        val locationLines = if (!bill.location.isNullOrBlank()) wrapText(bill.location.trim(), subtitlePaint, contentWidth) else emptyList()
        val billedBy = bill.billedBy?.takeIf { it.isNotBlank() } ?: "Owner"
        val subtotal = if (bill.bundleDiscount > 0.0) bill.totalAmount + bill.bundleDiscount else bill.totalAmount
        val totalQty = bill.items.sumOf { it.quantity }

        val wrappedItems = bill.items.map { item ->
            Pair(item, wrapText(item.name, bodyPaint, contentWidth))
        }

        var itemsHeight = 0f
        if (wrappedItems.isEmpty()) {
            itemsHeight = 14f
        } else {
            for ((_, lines) in wrappedItems) {
                // Name lines (1+) plus 1 indented qty x rate / amount line
                itemsHeight += ((lines.size + 1) * itemLineHeight) + itemSpacing
            }
        }

        var headerHeight = 18f + (shopTitleLines.size * 13f) + (locationLines.size * 10f)
        if (!bill.gstin.isNullOrBlank()) headerHeight += 10f
        headerHeight += 10f /* dash */ + 11f /* bill no */ + 11f /* date */ + 12f /* cashier */ + 10f /* dash */ + 11f /* table header */ + 10f /* dash */

        var footerHeight = 8f + 10f /* dash */ + 12f /* items & qty */ + 12f /* subtotal */
        if (bill.bundleDiscount > 0.0) footerHeight += 12f /* bundle discount */
        footerHeight += 10f /* dash */ + 15f /* TOTAL */ + 10f /* dash */
        if (bill.bundleDiscount > 0.0) footerHeight += 13f /* You saved */
        footerHeight += 11f /* Thank you */ + 11f /* Visit again */ + 28f /* barcode + bottom zigzag */

        val pageHeight = max(210, (headerHeight + itemsHeight + footerHeight).toInt())
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_POINTS, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // White paper background
        canvas.drawColor(Color.WHITE)

        // Subtle zigzag edges top & bottom
        val toothW = 7.5f
        val toothH = 4f
        val topZig = Path().apply {
            moveTo(0f, toothH)
            var x = 0f
            var up = true
            while (x < PAGE_WIDTH_POINTS) {
                x += toothW
                lineTo(x, if (up) 0f else toothH)
                up = !up
            }
        }
        canvas.drawPath(topZig, zigzagPaint)

        val bottomY = pageHeight.toFloat()
        val botZig = Path().apply {
            moveTo(0f, bottomY - toothH)
            var x = 0f
            var down = true
            while (x < PAGE_WIDTH_POINTS) {
                x += toothW
                lineTo(x, if (down) bottomY else bottomY - toothH)
                down = !down
            }
        }
        canvas.drawPath(botZig, zigzagPaint)

        var currentY = 18f

        // Centered header
        for (line in shopTitleLines) {
            canvas.drawText(line, centerX, currentY, titlePaint)
            currentY += 13f
        }
        for (line in locationLines) {
            canvas.drawText(line, centerX, currentY, subtitlePaint)
            currentY += 10f
        }
        if (!bill.gstin.isNullOrBlank()) {
            canvas.drawText("GSTIN: ${bill.gstin.trim()}", centerX, currentY, subtitlePaint)
            currentY += 10f
        }

        currentY += 2f
        canvas.drawLine(leftMargin, currentY, rightMargin, currentY, dashPaint)
        currentY += 11f

        // Meta lines
        canvas.drawText("Bill No: ${bill.billNo}", leftMargin, currentY, metaBoldPaint)
        currentY += 11f
        canvas.drawText("Date: ${bill.dateFormatted}", leftMargin, currentY, metaPaint)
        currentY += 11f
        canvas.drawText("Cashier: $billedBy", leftMargin, currentY, metaPaint)
        currentY += 10f

        canvas.drawLine(leftMargin, currentY, rightMargin, currentY, dashPaint)
        currentY += 11f

        // Items header: ITEM | AMOUNT
        val colAmountX = rightMargin
        val headerRight = Paint(headerPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("ITEM", leftMargin, currentY, headerPaint)
        canvas.drawText("AMOUNT", colAmountX, currentY, headerRight)
        currentY += 6f

        canvas.drawLine(leftMargin, currentY, rightMargin, currentY, dashPaint)
        currentY += 11f

        val bodyRight = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val bodyBoldRight = Paint(metaBoldPaint).apply { textAlign = Paint.Align.RIGHT }

        if (wrappedItems.isEmpty()) {
            canvas.drawText("No items in this bill", leftMargin, currentY, bodyPaint)
            currentY += 14f
        } else {
            for ((item, lines) in wrappedItems) {
                for (line in lines) {
                    canvas.drawText(line, leftMargin, currentY, bodyPaint)
                    currentY += itemLineHeight
                }
                val qtyRateText = "${item.quantity} x ${ReceiptFormatter.formatPlainAmount(item.unitPrice)}"
                val lineAmtText = ReceiptFormatter.formatPlainAmount(item.lineTotal)
                canvas.drawText(qtyRateText, leftMargin + 8f, currentY, metaPaint)
                canvas.drawText(lineAmtText, colAmountX, currentY, bodyBoldRight)
                currentY += itemLineHeight + itemSpacing
            }
        }

        currentY += 3f
        canvas.drawLine(leftMargin, currentY, rightMargin, currentY, dashPaint)
        currentY += 11f

        // Items & Qty + Sub total & Bundle discount
        val distinctCount = bill.items.distinctBy { it.productId ?: it.name }.size
        canvas.drawText("Items: $distinctCount", leftMargin, currentY, metaPaint)
        canvas.drawText("Qty: $totalQty", colAmountX, currentY, bodyRight)
        currentY += 12f

        canvas.drawText("Sub total", leftMargin, currentY, metaPaint)
        canvas.drawText(ReceiptFormatter.formatPlainAmount(subtotal), colAmountX, currentY, bodyRight)
        currentY += 12f

        if (bill.bundleDiscount > 0.0) {
            canvas.drawText("Bundle discount", leftMargin, currentY, metaBoldPaint)
            canvas.drawText("-${ReceiptFormatter.formatPlainAmount(bill.bundleDiscount)}", colAmountX, currentY, bodyBoldRight)
            currentY += 12f
        }

        canvas.drawLine(leftMargin, currentY, rightMargin, currentY, dashPaint)
        currentY += 13f

        // TOTAL
        canvas.drawText("TOTAL", leftMargin, currentY, totalLabelPaint)
        canvas.drawText(formatPdfAmount(bill.totalAmount, supportsRupee), colAmountX, currentY, totalAmountPaint)
        currentY += 10f

        canvas.drawLine(leftMargin, currentY, rightMargin, currentY, dashPaint)
        currentY += 12f

        if (bill.bundleDiscount > 0.0) {
            canvas.drawText("You saved ${formatPdfAmount(bill.bundleDiscount, supportsRupee)}", centerX, currentY, savedPaint)
            currentY += 12f
        }

        // Footer
        canvas.drawText("Thank you for shopping!", centerX, currentY, footerPaint)
        currentY += 10f
        canvas.drawText("Visit again", centerX, currentY, footerPaint)
        currentY += 6f

        // Small bill barcode
        drawBillBarcode(canvas, bill.billNo, leftMargin, currentY, contentWidth, 14f)

        document.finishPage(page)

        val receiptsDir = File(context.cacheDir, "receipts")
        if (!receiptsDir.exists()) receiptsDir.mkdirs()

        val sanitizedBillNo = bill.billNo.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val pdfFile = File(receiptsDir, "bill_${sanitizedBillNo}.pdf")
        FileOutputStream(pdfFile).use { outputStream ->
            document.writeTo(outputStream)
            outputStream.flush()
        }
        document.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        return Pair(pdfFile, uri)
    }
}
