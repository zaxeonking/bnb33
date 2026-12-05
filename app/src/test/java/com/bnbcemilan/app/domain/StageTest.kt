package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.StoreConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageTest {
    @Test
    fun stageOf_selesai() {
        assertEquals(Stage.COMPLETED, StageRules.stageOf("Selesai"))
        assertEquals(Stage.COMPLETED, StageRules.stageOf("Completed"))
        assertEquals(Stage.COMPLETED, StageRules.stageOf("done"))
        assertEquals(Stage.COMPLETED, StageRules.stageOf("  SELESAI  "))
        assertEquals(Stage.COMPLETED, StageRules.stageOf("Sudah selesai"))
    }

    @Test
    fun stageOf_diprosesDanDisiapkan_bukanReady() {
        assertEquals(Stage.PROCESSING, StageRules.stageOf("Diproses"))
        assertEquals(Stage.PROCESSING, StageRules.stageOf("Processing"))
        assertEquals(Stage.PROCESSING, StageRules.stageOf("Disiapkan"))
        assertEquals(Stage.PROCESSING, StageRules.stageOf("Dimasak"))
    }

    @Test
    fun stageOf_siap() {
        assertEquals(Stage.READY, StageRules.stageOf("Siap"))
        assertEquals(Stage.READY, StageRules.stageOf("Siap Diambil"))
        assertEquals(Stage.READY, StageRules.stageOf("Siap diantar"))
        assertEquals(Stage.READY, StageRules.stageOf("Ready"))
    }

    @Test
    fun stageOf_menunggu() {
        assertEquals(Stage.PENDING, StageRules.stageOf("Baru"))
        assertEquals(Stage.PENDING, StageRules.stageOf("Pending"))
        assertEquals(Stage.PENDING, StageRules.stageOf("Menunggu Verifikasi"))
    }

    @Test
    fun stageOf_takDikenal_null() {
        assertNull(StageRules.stageOf("Status tak dikenal"))
        assertNull(StageRules.stageOf(""))
        assertNull(StageRules.stageOf(null))
    }

    @Test
    fun copyFor_semuaTahap() {
        assertEquals("Menunggu Konfirmasi", StageRules.copyFor(Stage.PENDING, "Ambil sendiri")!!.title)
        assertEquals("Pesanan Diproses", StageRules.copyFor(Stage.PROCESSING, null)!!.title)
        assertEquals("Pesanan Selesai!", StageRules.copyFor(Stage.COMPLETED, null)!!.title)
        assertNull(StageRules.copyFor(null, "Diantar"))
    }

    @Test
    fun copyFor_readyBedaUntukDiantarDanAmbilSendiri() {
        val antar = StageRules.copyFor(Stage.READY, "Diantar")!!
        assertEquals("Pesanan Siap Diantar!", antar.title)
        assertEquals("Pesananmu sudah selesai disiapkan dan siap diantar\nke alamat tujuan.", antar.body)

        val ambil = StageRules.copyFor(Stage.READY, "Ambil sendiri")!!
        assertEquals("Pesanan Siap Diambil!", ambil.title)
        assertEquals("Pesananmu sudah selesai disiapkan.\nSilakan datang untuk mengambil pesananmu.", ambil.body)

        assertNotNull(StageRules.copyFor(Stage.READY, null))
        assertEquals("Pesanan Siap Diambil!", StageRules.copyFor(Stage.READY, null)!!.title)
    }

    @Test
    fun stageLabel() {
        assertEquals("Siap diantar", StageRules.stageLabel(Stage.READY, "Diantar", "Siap"))
        assertEquals("Siap diambil", StageRules.stageLabel(Stage.READY, "Ambil sendiri", "Siap"))
        assertEquals("Menunggu konfirmasi", StageRules.stageLabel(Stage.PENDING, null, "Baru"))
        assertEquals("Disiapkan", StageRules.stageLabel(Stage.PROCESSING, null, "Diproses"))
        assertEquals("Selesai", StageRules.stageLabel(Stage.COMPLETED, null, "Selesai"))
        assertEquals("Dibatalkan", StageRules.stageLabel(null, null, "Dibatalkan"))
        assertEquals("Menunggu status", StageRules.stageLabel(null, null, ""))
        assertEquals("Menunggu status", StageRules.stageLabel(null, null, null))
    }

    @Test
    fun shortId() {
        assertEquals("#3F2A9C", StageRules.shortId("3f2a9c1e-1111-2222-3333-444455556666"))
        assertEquals("#AB", StageRules.shortId("ab"))
    }

    @Test
    fun isActive_umurKurangDariDuaHariDanBelumSelesai() {
        val now = 10L * StoreConfig.ACTIVE_MS
        assertTrue(StageRules.isActive(Stage.PENDING, now - 24L * 3600 * 1000, now))
        assertTrue(StageRules.isActive(null, now - 1_000L, now))
        assertFalse(StageRules.isActive(Stage.PENDING, now - StoreConfig.ACTIVE_MS, now))
        assertFalse(StageRules.isActive(Stage.PENDING, now - StoreConfig.ACTIVE_MS - 1, now))
        assertFalse(StageRules.isActive(Stage.COMPLETED, now - 1_000L, now))
    }
}
