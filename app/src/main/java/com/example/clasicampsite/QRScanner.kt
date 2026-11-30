/**
 * Purpose: Opens Google's QR code scanner from inside the app so an entrant can scan a campsite's
 * promotional QR code and go straight to its details (US 01.12.01).
 * Outstanding issues: Needs Google Play services. The first scan can fail while the phone
 * downloads the scanner screen; trying again a moment later works.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Add an in-app QR scanner and a lottery start date, and write
 *   tests for reviews, messaging and logs" (AI_Usage.md Claude #25)
 */
package com.example.clasicampsite

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/** Scans campsite QR codes with the phone's camera. */
object QRScanner {

    /**
     * Opens the camera scanner. When a campsite QR code is scanned, [onCampsite] gets its ID.
     * Closing the scanner without scanning does nothing.
     *
     * @param context the screen's context, used to open the scanner
     * @param onCampsite called with the campsite ID that was scanned
     * @param onError called with a message if the code isn't a campsite or scanning fails
     */
    fun scan(context: Context, onCampsite: (String) -> Unit, onError: (String) -> Unit) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        GmsBarcodeScanning.getClient(context, options)
            .startScan()
            .addOnSuccessListener { barcode ->
                val campsiteId = QRCode.campsiteIdFrom(barcode.rawValue ?: "")
                if (campsiteId != null) {
                    onCampsite(campsiteId)
                } else {
                    onError("That QR code isn't a ClasiCampsite campsite.")
                }
            }
            .addOnFailureListener { e ->
                onError("Couldn't open the scanner: ${e.localizedMessage}")
            }
    }
}
