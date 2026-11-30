package com.bnbcemilan.app.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabDragTest {
    private val w = 80f      // lebar satu tab
    private val screen = 360f

    @Test fun indikatorDitahanDiDalamBar() {
        assertEquals(0f, TabDrag.clampBlob(0f, -50f, w, 4), 0.001f)
        assertEquals(240f, TabDrag.clampBlob(160f, 500f, w, 4), 0.001f)
        assertEquals(100f, TabDrag.clampBlob(80f, 20f, w, 4), 0.001f)
    }

    @Test fun tabDiBawahIndikator() {
        assertEquals(0, TabDrag.tabAt(39f, w, 4))
        assertEquals(1, TabDrag.tabAt(41f, w, 4))
        assertEquals(3, TabDrag.tabAt(999f, w, 4))
    }

    @Test fun kedekatanIkon() {
        assertEquals(1f, TabDrag.proximity(80f, w, 1), 0.001f)
        assertEquals(0.5f, TabDrag.proximity(40f, w, 1), 0.001f)
        assertEquals(0f, TabDrag.proximity(0f, w, 2), 0.001f)
    }

    @Test fun geserPendekTanpaLontarKembaliKeAwal() {
        assertEquals(1, TabDrag.destination(1, 80f + 30f, 30f, 0.1f, w, screen, 4))
    }

    @Test fun geserJauhKomitKeTabDibawahIkon() {
        // > 20% lebar layar (72dp): geser 100dp dari tab 0 -> ikon di tab 1 (100/80 = 1,25 -> 1)
        assertEquals(1, TabDrag.destination(0, 100f, 100f, 0f, w, screen, 4))
    }

    @Test fun boleh_melewatiLebihDariSatuTab() {
        assertEquals(3, TabDrag.destination(0, 240f, 240f, 0f, w, screen, 4))
    }

    @Test fun lontarPendekPindahSatuTabSearah() {
        assertTrue(TabDrag.isFlick(25f, 0.8f))
        assertEquals(2, TabDrag.destination(1, 80f + 25f, 25f, 0.8f, w, screen, 4))
        assertEquals(0, TabDrag.destination(1, 80f - 25f, -25f, -0.8f, w, screen, 4))
    }

    @Test fun lontarLambatBukanLontar() {
        assertFalse(TabDrag.isFlick(25f, 0.4f))
        assertFalse(TabDrag.isFlick(15f, 2f))
    }

    @Test fun lontarDiUjungTidakKeluarBatas() {
        assertEquals(3, TabDrag.destination(3, 240f + 10f, 25f, 0.9f, w, screen, 4))
        assertEquals(0, TabDrag.destination(0, 0f, -25f, -0.9f, w, screen, 4))
    }

    @Test fun ambangKomitDuaPuluhPersen() {
        assertFalse(TabDrag.isFarEnough(72f, screen))
        assertTrue(TabDrag.isFarEnough(73f, screen))
    }
}
