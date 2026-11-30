/**
 * Purpose: Generates a QR code containing a deep link to a campsite's details page,
 * allowing users to scan the code and open the campsite in ClasiCampsite
 * (US 02.02.01), and reads the campsite ID back out of a scanned code (US 01.12.01).
 * Outstanding issues: The app must be installed and able to handle the campsite
 * deep link for the QR code to open the details page directly.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help implement campsite QR codes that link to
 *   campsite details, and to integrate the generated QR code into the app (AI_Usage.md ChatGPT #1)
 * - Claude (Anthropic), 2026-11-29: "Add an in-app QR scanner and a lottery start date, and write
 *   tests for reviews, messaging and logs" (AI_Usage.md Claude #25)
 */
package com.example.clasicampsite

import android.graphics.Bitmap
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/** QR code helpers for campsite detail links. */
object QRCode {
    /**
     * Deep link handled by the app's campsite detail navigation destination.
     *
     * @param campsiteId the campsite to link to
     * @return a link like "clasicampsite://campsite/abc"
     */
    fun campsiteUri(campsiteId: String): String =
        Uri.Builder()
            .scheme("clasicampsite")
            .authority("campsite")
            .appendPath(campsiteId)
            .build()
            .toString()

    /**
     * Reads the campsite ID out of a scanned campsite link, like
     * "clasicampsite://campsite/camp_123" (US 01.12.01).
     *
     * @param scanned the text inside the scanned QR code
     * @return the campsite ID, or null if the code isn't a campsite link
     */
    fun campsiteIdFrom(scanned: String): String? {
        val prefix = "clasicampsite://campsite/"
        val text = scanned.trim()
        if (!text.startsWith(prefix)) return null
        val id = Uri.decode(text.removePrefix(prefix).substringBefore('?').substringBefore('/'))
        return id.ifBlank { null }
    }

    /**
     * Encodes [content] as a black-and-white QR bitmap.
     *
     * @param content the text to put in the QR code
     * @param size width and height in pixels
     * @return the QR code image
     */
    fun generate(content: String, size: Int = 512): Bitmap {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)

        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(
                    x,
                    y,
                    if (matrix.get(x, y)) android.graphics.Color.BLACK
                    else android.graphics.Color.WHITE
                )
            }
        }

        return bitmap
    }
}
