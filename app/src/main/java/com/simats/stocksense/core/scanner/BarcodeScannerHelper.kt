package com.simats.stocksense.core.scanner

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Helper wrapping Google Code Scanner (GmsBarcodeScanning) for retail product barcodes.
 * Supports EAN-13, EAN-8, UPC-A, UPC-E, and Code 128 without requiring CAMERA permission.
 * Never stores or uploads any camera image.
 */
object BarcodeScannerHelper {

    private const val UNAVAILABLE_MESSAGE =
        "Barcode scanner is not available on this device. You can type the barcode or use a USB scanner."

    fun scanProductBarcode(
        context: Context,
        onScanned: (String) -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val playAvailability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        if (playAvailability != ConnectionResult.SUCCESS) {
            onUnavailable(UNAVAILABLE_MESSAGE)
            return
        }

        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128
                )
                .enableAutoZoom()
                .build()

            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val code = (barcode.rawValue ?: barcode.displayValue)?.trim().orEmpty()
                    if (code.isNotEmpty()) {
                        onScanned(code)
                    }
                }
                .addOnCanceledListener {
                    // User dismissed scanner; keep current state untouched
                }
                .addOnFailureListener {
                    onUnavailable(UNAVAILABLE_MESSAGE)
                }
        } catch (_: Throwable) {
            onUnavailable(UNAVAILABLE_MESSAGE)
        }
    }
}
