package com.bnbcemilan.app.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingTextTest {
    @Test fun hanyaSatuSampaiLimaBintangYangSah() {
        assertFalse(RatingText.validRating(0))
        assertFalse(RatingText.validRating(6))
        assertFalse(RatingText.validRating(-1))
        for (i in 1..5) assertTrue(RatingText.validRating(i))
    }

    @Test fun teksPerTahap() {
        assertEquals(RatingText.ASK, RatingText.hint(RatingUi()))
        assertEquals(RatingText.SENDING, RatingText.hint(RatingUi(4, null, RatingStage.SENDING)))
    }

    @Test fun terkirimTanpaKomentarMenawarkanKomentar() {
        val t = RatingText.hint(RatingUi(5, null, RatingStage.SENT))
        assertTrue(t.contains("5 bintang"))
        assertTrue(t.contains("tambah komentar"))
    }

    @Test fun terkirimDenganKomentar() {
        val t = RatingText.hint(RatingUi(3, "enak", RatingStage.SENT))
        assertTrue(t.contains("3 bintang"))
        assertTrue(t.contains("Komentar ikut terkirim"))
    }

    @Test fun galatMemakaiPesanBilaAda() {
        assertEquals("Koneksi lambat.", RatingText.hint(RatingUi(2, null, RatingStage.ERROR, "Koneksi lambat.")))
        assertEquals(RatingText.ERROR_DEFAULT, RatingText.hint(RatingUi(2, null, RatingStage.ERROR, " ")))
        assertEquals(RatingText.ERROR_DEFAULT, RatingText.hint(RatingUi(2, null, RatingStage.ERROR)))
    }
}
