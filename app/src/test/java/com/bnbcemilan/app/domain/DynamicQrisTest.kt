package com.bnbcemilan.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DynamicQrisTest {
    @Test
    fun totalCocokSiapDigambar() {
        assertEquals(DynamicQris.Outcome.Ready("0002"), DynamicQris.fromResponse(15000, 15000, "0002"))
    }

    @Test
    fun totalBedaDitahan() {
        assertEquals(DynamicQris.Outcome.Blocked(DynamicQris.MSG_PRICE_CHANGED), DynamicQris.fromResponse(15000, 16000, "0002"))
    }

    @Test
    fun tanpaIsiQrisPakaiStatis() {
        assertEquals(DynamicQris.Outcome.Failed, DynamicQris.fromResponse(15000, 15000, ""))
    }

    @Test
    fun menuBerubahDitahanSelainItuStatis() {
        assertEquals(DynamicQris.Outcome.Blocked("habis"), DynamicQris.fromError(409, "habis"))
        assertEquals(DynamicQris.Outcome.Failed, DynamicQris.fromError(500, "x"))
        assertEquals(DynamicQris.Outcome.Failed, DynamicQris.fromError(0, "x"))
    }
}
