package com.orthodox.charity.payment

import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.Decoder
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class PaymentQrMatrixTest {
    @Test fun redCrossLinksSurviveLogoSizedDamage() {
        for (length in listOf(0, 100, 300, 800)) {
            val link = "https://pay.example.org/payment?id=" + "a".repeat(length)
            val matrix = paymentQrMatrix(link, redCross = true)
            val damaged = withoutQuietZone(matrix)
            // Flip every cell under the logo's square bounds: worse than the circular artwork.
            for (y in 0 until damaged.height) {
                for (x in 0 until damaged.width) {
                    if (abs((x + 4.5f) / matrix.width - 0.5f) < 58f / 532f &&
                        abs((y + 4.5f) / matrix.height - 0.5f) < 58f / 532f) {
                        damaged.flip(x, y)
                    }
                }
            }
            val decoded = Decoder().decode(damaged)
            assertEquals(link, decoded.text)
            assertEquals("H", decoded.getECLevel())
        }
    }

    @Test fun orthodoxLinksKeepTheirExistingCorrectionLevel() {
        val link = "https://pay.example.org/payment?id=123"
        val decoded = Decoder().decode(withoutQuietZone(paymentQrMatrix(link, redCross = false)))
        assertEquals(link, decoded.text)
        assertEquals("M", decoded.getECLevel())
    }

    private fun withoutQuietZone(matrix: BitMatrix): BitMatrix {
        val raw = BitMatrix(matrix.width - 8)
        for (y in 0 until raw.height) {
            for (x in 0 until raw.width) {
                if (matrix[x + 4, y + 4]) raw.set(x, y)
            }
        }
        return raw
    }
}
