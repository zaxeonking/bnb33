package com.bnbcemilan.app.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavRulesTest {
    @Test fun berandaTidakMencegatBack() {
        assertFalse(NavRules.interceptsBack(AppTab.HOME))
    }

    @Test fun tabLainKembaliKeBeranda() {
        for (t in listOf(AppTab.MENU, AppTab.CART, AppTab.ORDERS, AppTab.PROFILE)) {
            assertTrue(NavRules.interceptsBack(t))
            assertEquals(AppTab.HOME, NavRules.backTarget(t))
        }
    }

    @Test fun urutanTabKeranjangDiTengah() {
        assertEquals(listOf("BERANDA", "MENU", "KERANJANG", "PESANAN", "PROFIL"), AppTab.entries.map { it.label })
        assertEquals(AppTab.entries.size / 2, AppTab.CART.ordinal)
    }

    @Test fun namaTakDikenalJatuhKeBeranda() {
        assertEquals(AppTab.HOME, AppTab.fromName(null))
        assertEquals(AppTab.HOME, AppTab.fromName("XYZ"))
        assertEquals(AppTab.CART, AppTab.fromName("CART"))
    }

    @Test fun arahTransisiSearahUrutanTab() {
        assertEquals(1, NavRules.direction(AppTab.HOME, AppTab.CART))
        assertEquals(-1, NavRules.direction(AppTab.ORDERS, AppTab.MENU))
        assertEquals(0, NavRules.direction(AppTab.MENU, AppTab.MENU))
    }
}
