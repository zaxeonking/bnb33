package com.bnbcemilan.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.AppContainer
import com.bnbcemilan.app.core.Greeting
import com.bnbcemilan.app.core.NightLock
import com.bnbcemilan.app.domain.CartRules
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.home.HomeScreen
import com.bnbcemilan.app.ui.nav.AppTab
import com.bnbcemilan.app.ui.nav.BnbTabBar
import com.bnbcemilan.app.ui.nav.NavRules
import com.bnbcemilan.app.ui.nav.TabBarSpace
import com.bnbcemilan.app.ui.notif.NotifSheet
import com.bnbcemilan.app.ui.overlay.IntroOverlay
import com.bnbcemilan.app.ui.overlay.NightLockOverlay
import com.bnbcemilan.app.ui.tabs.CartTabPlaceholder
import com.bnbcemilan.app.ui.tabs.MenuTabPlaceholder
import com.bnbcemilan.app.ui.tabs.OrdersTabPlaceholder
import com.bnbcemilan.app.ui.theme.BnbColors
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth

/** Akar aplikasi: header, 4 tab (state dipertahankan), tab bar, lembar notifikasi, dan overlay. */
@Composable
fun AppRoot(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val catalog by container.catalogRepo.state.collectAsState()
    val cart by container.cartStore.entries.collectAsState(initial = emptyList())
    val notifs by container.notifStore.notifs.collectAsState(initial = emptyList())
    val unread by container.notifStore.unreadCount.collectAsState(initial = 0)
    val cartCount = remember(cart) { CartRules.count(cart) }

    var tab by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.Saver<AppTab, String>(
        save = { it.name },
        restore = { AppTab.fromName(it) },
    )) { mutableStateOf(AppTab.HOME) }
    var showNotif by rememberSaveable { mutableStateOf(false) }
    val stateHolder = rememberSaveableStateHolder()

    // Jam: dicek tiap detik (jam sistem dibaca ulang setiap kali, jadi tetap benar setelah app di latar).
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick = System.currentTimeMillis()
        }
    }
    val locked = remember(tick) { NightLock.isLocked() }
    LaunchedEffect(locked) { if (locked) showNotif = false }

    // Muat katalog sekali saat app dibuka (auto-refresh 30 dtk menyusul di Fase 5).
    LaunchedEffect(Unit) { container.catalogRepo.refresh() }

    // Intro: sekali per proses, dan tidak diputar bila sedang terkunci malam.
    var showIntro by remember { mutableStateOf(!container.introShown && !NightLock.isLocked()) }
    LaunchedEffect(Unit) { container.introShown = true }

    val greeting = remember { Greeting.text(LocalTime.now().hour) }

    // Predictive back: dari Menu/Keranjang/Pesanan kembali ke Beranda dulu, baru keluar.
    BackHandler(enabled = NavRules.interceptsBack(tab)) { tab = NavRules.backTarget(tab) }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomSpace = TabBarSpace + navBottom

    Box(
        Modifier
            .fillMaxSize()
            .background(BnbColors.Cream)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            AppHeader(
                isHome = tab == AppTab.HOME,
                greeting = greeting,
                unreadCount = unread,
                onBellClick = { showNotif = true },
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Tiap tab menyimpan state-nya sendiri (scroll, panel terbuka) saat berpindah.
                stateHolder.SaveableStateProvider(tab.name) {
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            onOpenMenu = { tab = AppTab.MENU },
                            bottomSpace = bottomSpace,
                        )
                        AppTab.MENU -> MenuTabPlaceholder(
                            state = catalog,
                            onRetry = { scope.launch { container.catalogRepo.refresh() } },
                            bottomSpace = bottomSpace,
                        )
                        AppTab.CART -> CartTabPlaceholder(bottomSpace)
                        AppTab.ORDERS -> OrdersTabPlaceholder(bottomSpace)
                    }
                }
            }
        }

        if (!imeVisible) {
            BnbTabBar(
                selected = tab,
                cartCount = cartCount,
                onSelect = { tab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
        }

        if (showNotif) {
            NotifSheet(
                notifs = notifs,
                onMarkRead = { id -> scope.launch { container.notifStore.markRead(id) } },
                onMarkAllRead = { scope.launch { container.notifStore.markAllRead() } },
                onDismiss = { showNotif = false },
            )
        }

        if (showIntro) {
            IntroOverlay(onFinished = { showIntro = false })
        }

        NightLockOverlay(locked = locked, nowTick = tick)
    }
}
