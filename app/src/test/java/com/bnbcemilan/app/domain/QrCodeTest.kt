package com.bnbcemilan.app.domain

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

class QrCodeTest {
    // QRIS Rp15.000 buatan api/qris.js; hash = matriks dari js/qr.js (web).
    private val qris = "00020101021226570011ID.DANA.WWW011893600915302678401502090267840150303UMI51440014ID.CO.QRIS.WWW0215ID10265267275770303UMI5204581353033605405150005802ID5911B&B CemiLan6015Kota Jakarta Ba6105117306304FDFA"

    @Test
    fun samaDenganQrWeb() {
        val rows = QrCode.make(qris).joinToString("\n") { row -> row.joinToString("") { if (it) "1" else "0" } }
        val hash = MessageDigest.getInstance("SHA-256").digest(rows.toByteArray()).joinToString("") { "%02x".format(it) }
        assertEquals("75cc6ebeb6376f7dbd041ef9e35446fb728493444a54a0a08d68b27a46092206", hash)
    }

    @Test(expected = IllegalArgumentException::class)
    fun terlaluPanjangDitolak() {
        QrCode.make("x".repeat(214))
    }
}
