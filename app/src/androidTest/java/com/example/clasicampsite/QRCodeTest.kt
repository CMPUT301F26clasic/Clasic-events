/**
 * Purpose: Tests that campsite QR codes generate the correct deep link and that
 * different campsite IDs produce unique QR code contents (US 02.02.01), and that a scanned
 * code is read back to the right campsite (US 01.12.01).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help implement campsite QR codes that link to
 *   campsite details, and to integrate the generated QR code into the app (AI_Usage.md ChatGPT #1)
 * - Claude (Anthropic), 2026-11-29: "Add an in-app QR scanner and a lottery start date, and write
 *   tests for reviews, messaging and logs" (AI_Usage.md Claude #25)
 */

package com.example.clasicampsite

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.RGBLuminanceSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Tests the campsite QR code helper on an Android device or emulator. */
@RunWith(AndroidJUnit4::class)
class QRCodeTest {

    /** US 02.02.01: a campsite ID produces a deep link to that campsite's details. */
    @Test
    fun campsiteUriContainsCampsiteId() {
        val uri = QRCode.campsiteUri("camp_123")

        assertEquals("clasicampsite://campsite/camp_123", uri)
    }

    /** US 02.02.01: different campsite IDs produce different QR destinations. */
    @Test
    fun differentCampsitesHaveUniqueQrDestinations() {
        val first = QRCode.campsiteUri("camp_123")
        val second = QRCode.campsiteUri("camp_456")

        assertNotEquals(first, second)
    }

    /** US 02.02.01: the generated QR bitmap can be decoded to its campsite details link. */
    @Test
    fun generatedQrCodeDecodesToCampsiteDetailsLink() {
        val expected = QRCode.campsiteUri("camp_123")
        val bitmap = QRCode.generate(expected, 512)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val decoded = QRCodeReader().decode(binaryBitmap)

        assertEquals(expected, decoded.text)
    }

    /** US 01.12.01: scanning a campsite's QR code gives back that campsite's ID. */
    @Test
    fun scannedCampsiteLinkGivesItsId() {
        val scanned = QRCode.campsiteUri("camp_123")

        assertEquals("camp_123", QRCode.campsiteIdFrom(scanned))
    }

    /** US 01.12.01: an ID with spaces or symbols survives being put in a QR code and scanned. */
    @Test
    fun unusualCampsiteIdSurvivesScanning() {
        val scanned = QRCode.campsiteUri("lake side #2")

        assertEquals("lake side #2", QRCode.campsiteIdFrom(scanned))
    }

    /** US 01.12.01: a QR code that isn't a campsite link is ignored. */
    @Test
    fun otherQrCodesAreIgnored() {
        assertNull(QRCode.campsiteIdFrom("https://www.ualberta.ca"))
        assertNull(QRCode.campsiteIdFrom("clasicampsite://campsite/"))
        assertNull(QRCode.campsiteIdFrom(""))
    }
}
