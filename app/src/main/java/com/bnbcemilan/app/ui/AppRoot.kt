package com.bnbcemilan.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import com.bnbcemilan.app.ui.cart.CartStep
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.bnbcemilan.app.ui.home.HomePanel
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.input.pointer.pointerInput
import com.bnbcemilan.app.ui.home.HomeScreen
import com.bnbcemilan.app.ui.home.InfoPageScreen
import com.bnbcemilan.app.ui.nav.AppTab
import com.bnbcemilan.app.ui.nav.BnbTabBar
import com.bnbcemilan.app.ui.tabs.ProfileScreen
import com.bnbcemilan.app.ui.nav.NavRules
import com.bnbcemilan.app.ui.nav.TabBarSpace
import com.bnbcemilan.app.ui.nav.TabDrag
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.glass.glassSource
import com.bnbcemilan.app.ui.glass.rememberGlassBackdrop
import com.bnbcemilan.app.ui.notif.NotifSheet
import com.bnbcemilan.app.ui.overlay.IntroOverlay
import com.bnbcemilan.app.ui.overlay.NightLockOverlay
import com.bnbcemilan.app.ui.cart.CartScreen
import com.bnbcemilan.app.ui.cart.CheckoutEvent
import com.bnbcemilan.app.ui.components.WhatsApp
import androidx.compose.ui.platform.LocalContext
import com.bnbcemilan.app.ui.menu.MenuScreen
import com.bnbcemilan.app.ui.components.ToastHost
import com.bnbcemilan.app.ui.components.ToastState
import com.bnbcemilan.app.data.repo.SyncResult
import com.bnbcemilan.app.ui.orders.OrdersScreen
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
    // null = belum dimuat dari penyimpanan (dipakai agar animasi +N tidak menyala saat app dibuka).
    val loadedCart by container.cartStore.entries.collectAsState(initial = null)
    val cart = loadedCart ?: emptyList()
    val cartReady = loadedCart != null
    val notifs by container.notifStore.notifs.collectAsState(initial = emptyList())
    val unread by container.notifStore.unreadCount.collectAsState(initial = 0)
    val orders by container.orderStore.orders.collectAsState(initial = emptyList())
    val profile by container.profileStore.profile.collectAsState(initial = com.bnbcemilan.app.data.store.UserProfile())
    var profileKeypadOpen by remember { mutableStateOf(false) }
    val syncing by container.statusSync.syncing.collectAsState()
    val navRequest by container.navRequests.collectAsState()
    val cartCount = remember(cart) { CartRules.count(cart) }
    // Naik tiap pengguna mengurangi/menghapus/mengosongkan keranjang: menandai animasi "-N" (bukan pengosongan otomatis).
    var cartCutToken by remember { mutableStateOf(0) }

    var menuCategoryRequest by remember { mutableStateOf<String?>(null) }
    var menuFocusSearch by remember { mutableStateOf(false) }
    var tab by rememberSaveable(stateSaver = androidx.compose.runtime.saveable.Saver<AppTab, String>(
        save = { it.name },
        restore = { AppTab.fromName(it) },
    )) { mutableStateOf(AppTab.HOME) }
    var showNotif by rememberSaveable { mutableStateOf(false) }
    // Halaman info (Kontak Admin / Cara Pesan / Sosial Media): layar penuh seperti checkout.
    var infoPanelName by rememberSaveable { mutableStateOf<String?>(null) }
    val infoPanel: HomePanel? = infoPanelName?.let { n -> HomePanel.entries.firstOrNull { it.name == n } }
    // Halaman "Perbarui versi": muncul sekali per proses bila ada APK yang lebih baru.
    var pendingUpdate by remember { mutableStateOf<com.bnbcemilan.app.data.update.AppUpdate?>(null) }
    var showUpdate by remember { mutableStateOf(false) }
    // Pindah tab (mis. lewat notifikasi sistem) menutup halaman info, jadi tidak tersisa saat balik ke Profile.
    LaunchedEffect(tab) { if (tab != AppTab.PROFILE) infoPanelName = null }
    val stateHolder = rememberSaveableStateHolder()
    val reducedMotion = rememberReducedMotion()
    // Latar untuk tab bar kaca: isi halaman direkam di sini, tab bar memburamkan bagian di belakangnya.
    val glass = rememberGlassBackdrop()

    // Ketukan notifikasi sistem -> pindah tab (MainActivity menaruh permintaannya di container).
    LaunchedEffect(navRequest) {
        val requested = navRequest
        if (requested != null) {
            tab = requested
            showNotif = false
            container.navRequests.value = null
        }
    }
    // Meninggalkan tab = posisi gulir tab itu kembali ke awal (naikkan penanda milik tab yang ditinggalkan).
    val resetTokens = remember { androidx.compose.runtime.mutableStateMapOf<AppTab, Int>() }
    var prevTab by remember { mutableStateOf(tab) }
    // Riwayat tab untuk tombol Kembali (terbaru di belakang); disimpan sebagai teks supaya selamat dari rotasi.
    var historyText by rememberSaveable { mutableStateOf("") }
    var backNavigating by remember { mutableStateOf(false) }
    LaunchedEffect(tab) {
        if (prevTab != tab) {
            resetTokens[prevTab] = (resetTokens[prevTab] ?: 0) + 1
            // Pindah karena Kembali tidak dicatat lagi (riwayatnya sudah dikurangi).
            if (!backNavigating) historyText = NavRules.encode(NavRules.pushed(NavRules.decode(historyText), prevTab, tab))
        }
        backNavigating = false
        prevTab = tab
    }
    // Keypad kelas di Profil menutup bila pindah tab.
    LaunchedEffect(tab) { if (tab != AppTab.PROFILE) profileKeypadOpen = false }
    // Tab Pesanan terbuka = status diperbarui otomatis: segera saat dibuka, lalu tiap 10 dtk selama tetap
    // di tab ini (di luar tab ini cukup jadwal 30 dtk dari MainActivity). Berhenti sendiri saat pindah tab
    // atau app ke latar (repeatOnLifecycle STARTED), supaya tak boros baterai/kuota di belakang layar.
    val ordersLifecycle = (androidx.compose.ui.platform.LocalContext.current as? androidx.lifecycle.LifecycleOwner)?.lifecycle
    LaunchedEffect(tab, ordersLifecycle) {
        if (tab != AppTab.ORDERS) return@LaunchedEffect
        val poll: suspend () -> Unit = {
            while (true) {
                container.statusSync.sync(minGapMs = 3_000L)
                delay(ORDERS_POLL_MS)
            }
        }
        if (ordersLifecycle != null) {
            ordersLifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) { poll() }
        } else {
            poll()
        }
    }

    // Jam: dicek tiap detik (jam sistem dibaca ulang setiap kali, jadi tetap benar setelah app di latar).
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick = System.currentTimeMillis()
        }
    }
    // Server menolak pesanan (403 Night Lock) padahal jam HP belum terkunci: kunci layar sementara.
    // Kunci paksa kedaluwarsa sendiri; bila masih terkunci di server, pesan berikutnya memicunya lagi.
    var forcedLockUntil by remember { mutableLongStateOf(0L) }
    val locked = remember(tick, forcedLockUntil) { NightLock.isLocked() || tick < forcedLockUntil }
    LaunchedEffect(locked) { if (locked) showNotif = false }

    // Katalog dimuat & di-refresh tiap 30 dtk oleh MainActivity selama app terlihat (repeatOnLifecycle STARTED).
    val toast = remember { ToastState() }
    // Pesan "ditambahkan ✓" bisa diketuk: langsung membuka tab Keranjang. Pesan lain hanya tertutup bila diketuk.
    val showAppToast: (String) -> Unit = { text ->
        toast.show(
            text,
            onClick = if (com.bnbcemilan.app.ui.components.ToastContent.isAddedToCart(text)) ({ tab = AppTab.CART }) else null,
        )
    }
    val context = LocalContext.current
    val checkout = container.checkout

    // Kejadian checkout (toast, buka WhatsApp, kunci malam dari server) ditangani di sini karena AppRoot
    // selalu ada di komposisi, walau pengguna sudah pindah tab saat pesanan selesai dikirim.
    LaunchedEffect(checkout) {
        checkout.events.collect { event ->
            when (event) {
                is CheckoutEvent.Toast -> toast.show(event.text, event.ms)
                is CheckoutEvent.OpenWhatsApp -> when (WhatsApp.open(context, event.url, event.receipt)) {
                    WhatsApp.Outcome.OPENED -> Unit
                    WhatsApp.Outcome.COPIED ->
                        toast.show("WhatsApp tidak bisa dibuka. Struk disalin, tempel di WhatsApp.", 4000L)
                    WhatsApp.Outcome.FAILED ->
                        toast.show("WhatsApp tidak bisa dibuka. Gunakan tombol di layar berikutnya.", 4000L)
                }
                CheckoutEvent.ServerLocked -> forcedLockUntil = System.currentTimeMillis() + SERVER_LOCK_MS
            }
        }
    }

    // Item keranjang yang habis/tidak tersedia sudah dibuang saat katalog dimuat; beri tahu pelanggan sekali.
    LaunchedEffect(container) {
        container.catalogRepo.cartDropped.collect {
            toast.show(com.bnbcemilan.app.domain.Checkout.MSG_CART_DROPPED, com.bnbcemilan.app.domain.Checkout.TOAST_MS)
        }
    }

    // Pengumuman/notifikasi baru dari server (v25) yang masuk saat app terbuka: satu toast berjudul notifikasi itu.
    LaunchedEffect(container) {
        container.inboxSync.fresh.collect { title -> toast.show("\uD83D\uDD14 $title", 3500L) }
    }

    // Intro: sekali per proses, dan tidak diputar bila sedang terkunci malam.
    var showIntro by remember { mutableStateOf(!container.introShown && !NightLock.isLocked()) }
    LaunchedEffect(Unit) { container.introShown = true }

    val greeting = remember { Greeting.text(LocalTime.now().hour) }

    // Predictive back: dari Menu/Keranjang/Pesanan kembali ke Beranda dulu, baru keluar.
    val tabHistory = NavRules.decode(historyText)
    BackHandler(enabled = NavRules.interceptsBack(tab, tabHistory)) {
        val target = NavRules.backTarget(tab, tabHistory)
        historyText = NavRules.encode(NavRules.popped(tabHistory))
        backNavigating = true
        tab = target
    }
    // Dideklarasikan sesudahnya supaya diprioritaskan: Kembali menutup halaman info dulu.
    BackHandler(enabled = infoPanel != null) { infoPanelName = null }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomSpace = TabBarSpace + navBottom

    // Header olive -> ikon status bar putih; saat header disembunyikan (checkout) kembali gelap.
    val hdrView = androidx.compose.ui.platform.LocalView.current
    // Halaman info TIDAK menyembunyikan header/tab bar: ia jadi lapisan di atas seluruh layar, jadi saat
    // masuk/keluar tak ada lompatan tata letak (header muncul mendadak & isi terdorong).
    val hdrHidden = tab == AppTab.CART && (checkout.step == CartStep.CHECKOUT || checkout.step == CartStep.SKELETON)
    val darkStatusIcons = hdrHidden || infoPanel != null || showUpdate
    androidx.compose.runtime.SideEffect {
        (hdrView.context as? android.app.Activity)?.window?.let {
            androidx.core.view.WindowCompat.getInsetsController(it, hdrView).isAppearanceLightStatusBars = darkStatusIcons
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(BnbColors.Cream)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Saat checkout, sapaan di atas disembunyikan; judul "Checkout" milik CartScreen jadi header.
            val hideHeader = hdrHidden
            if (!hideHeader) {
                AppHeader(
                    greeting = greeting,
                    unreadCount = unread,
                    onBellClick = {
                        showNotif = true
                        scope.launch { container.inboxSync.sync(minGapMs = 3_000L) }
                    },
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (hideHeader) Modifier.statusBarsPadding() else Modifier)
                    // Urutan penting: latar Cream di SESUDAH glassSource supaya ikut terekam (blur tak tembus).
                    .glassSource(glass)
                    .background(BnbColors.Cream),
            ) {
                // Tiap tab menyimpan state-nya sendiri (scroll, panel terbuka) saat berpindah.
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            // Tanpa geser horizontal: pita olive (HeaderBridge) ikut isi halaman, jadi
                            // bila digeser/dipudarkan tepi bundarnya tampak berkedip di bawah header.
                            // Halaman lama tetap utuh di bawah, halaman baru memudar masuk di atasnya.
                            fadeIn(tween(TabDrag.ANIM_MS * 2 / 3, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(TabDrag.ANIM_MS), targetAlpha = 0.999f) using SizeTransform(clip = false)
                        }
                    },
                    label = "tabTransition",
                ) { current ->
                  // Latar Cream tak tembus: halaman baru menutup halaman lama selagi memudar masuk.
                  Box(Modifier.fillMaxSize().background(BnbColors.Cream)) {
                  stateHolder.SaveableStateProvider(current.name) {
                  androidx.compose.runtime.CompositionLocalProvider(
                    com.bnbcemilan.app.ui.components.LocalTabReset provides (resetTokens[current] ?: 0),
                  ) {
                    when (current) {
                        AppTab.HOME -> HomeScreen(
                            state = catalog,
                            onRetry = { scope.launch { container.catalogRepo.refresh() } },
                            addToCart = { productId, optionId ->
                                container.cartStore.add(container.catalogRepo.state.value.catalog, productId, optionId)
                            },
                            loadReviews = { id -> container.api.getReviewsByProduct(id) },
                            showToast = showAppToast,
                            onOpenMenu = { tab = AppTab.MENU },
                            onOpenCategory = { id -> menuCategoryRequest = id; tab = AppTab.MENU },
                            onOpenSearch = { menuFocusSearch = true; tab = AppTab.MENU },
                            bottomSpace = bottomSpace,
                        )
                        AppTab.MENU -> MenuScreen(
                            state = catalog,
                            onRetry = { scope.launch { container.catalogRepo.refresh() } },
                            addToCart = { productId, optionId ->
                                container.cartStore.add(container.catalogRepo.state.value.catalog, productId, optionId)
                            },
                            loadReviews = { id -> container.api.getReviewsByProduct(id) },
                            showToast = showAppToast,
                            bottomSpace = bottomSpace,
                            requestedCategory = menuCategoryRequest,
                            onRequestedCategoryHandled = { menuCategoryRequest = null },
                            focusSearch = menuFocusSearch,
                            onFocusSearchHandled = { menuFocusSearch = false },
                        )
                        AppTab.CART -> CartScreen(
                            checkout = checkout,
                            catalogState = catalog,
                            entries = cart,
                            onInc = { key -> scope.launch { container.cartStore.inc(key) } },
                            onDec = { key -> cartCutToken += 1; scope.launch { container.cartStore.dec(key) } },
                            onRemove = { key -> cartCutToken += 1; scope.launch { container.cartStore.remove(key) } },
                            onClear = { cartCutToken += 1; scope.launch { container.cartStore.clear() } },
                            onRetryCatalog = { scope.launch { container.catalogRepo.refresh() } },
                            onGoMenu = { tab = AppTab.MENU },
                            bottomSpace = bottomSpace,
                        )
                        AppTab.ORDERS -> OrdersScreen(
                            orders = orders,
                            products = catalog.products,
                            onGoMenu = { tab = AppTab.MENU },
                            loadReviews = { id -> container.api.getReviewsByOrder(id) },
                            submitReview = { orderId, productId, rating, comment ->
                                container.api.postReview(orderId, productId, rating, comment)
                                // Rating produk di katalog berubah di server: muat ulang di latar.
                                scope.launch { container.catalogRepo.refresh() }
                            },
                            onCancelOrder = { id ->
                                val outcome = container.statusSync.cancel(id)
                                toast.show(outcome.message, if (outcome.ok) 6000L else 4000L)
                                // Pesanan batal tidak dipantau lagi: selaraskan WorkManager + pendaftaran FCM.
                                container.refreshBackground()
                            },
                            bottomSpace = bottomSpace,
                        )
                        AppTab.PROFILE -> ProfileScreen(
                            profile = profile,
                            orders = orders,
                            keypadOpen = profileKeypadOpen,
                            onKeypadOpenChange = { profileKeypadOpen = it },
                            onSave = { n, k ->
                                scope.launch {
                                    container.profileStore.save(n, k)
                                    toast.show("Profil disimpan", kind = com.bnbcemilan.app.ui.components.ToastKind.SUCCESS)
                                }
                            },
                            onSeeAllOrders = { tab = AppTab.ORDERS },
                            onClearHistory = {
                                container.orderStore.clear()
                                toast.show("Riwayat pesanan dihapus", kind = com.bnbcemilan.app.ui.components.ToastKind.SUCCESS)
                                // Tidak ada pesanan yang dipantau lagi: selaraskan WorkManager + pendaftaran FCM.
                                container.refreshBackground()
                            },
                            onOpenInfo = { infoPanelName = it.name },
                            bottomSpace = bottomSpace,
                        )
                    }
                  }
                  }
                  }
                }
            }
        }

        if (!imeVisible && !checkout.keypadOpen && !profileKeypadOpen && !hdrHidden) {
            BnbTabBar(
                selected = tab,
                cartCount = cartCount,
                cartReady = cartReady,
                cartCutToken = cartCutToken,
                onSelect = { tab = it },
                backdrop = glass,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
        }

        // Halaman info: lapisan penuh di atas header & tab bar. Masuk geser dari kanan sambil memudar,
        // keluar sebaliknya; Profil (dengan header) sudah utuh di bawahnya, jadi Kembali terasa mulus.
        var lastInfo by remember { mutableStateOf<HomePanel?>(null) }
        LaunchedEffect(infoPanel) { if (infoPanel != null) lastInfo = infoPanel }
        androidx.compose.animation.AnimatedVisibility(
            visible = infoPanel != null,
            modifier = Modifier.fillMaxSize(),
            enter = if (reducedMotion) EnterTransition.None else
                androidx.compose.animation.slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeIn(tween(260)),
            exit = if (reducedMotion) ExitTransition.None else
                androidx.compose.animation.slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeOut(tween(240, easing = FastOutSlowInEasing)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    // Tahan sentuhan supaya tidak tembus ke tab bar / isi di bawahnya.
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                    .background(BnbColors.Cream)
                    // Halaman Tim Pengembang menggambar ilustrasinya sampai ke bawah status bar sendiri.
                    .then(if ((infoPanel ?: lastInfo) == HomePanel.TIM) Modifier else Modifier.statusBarsPadding()),
            ) {
                (infoPanel ?: lastInfo)?.let { InfoPageScreen(panel = it, onBack = { infoPanelName = null }, onResyncPush = { container.pushRegistrar.sync(force = true) }) }
            }
        }

        // Spanduk dari atas layar (di bawah status bar), seperti notifikasi Android.
        ToastHost(
            state = toast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp),
        )

        if (showNotif) {
            NotifSheet(
                notifs = notifs,
                nowMs = tick,
                onOpen = { n ->
                    scope.launch { container.notifStore.markRead(n.id) }
                    // Pengumuman tidak terkait pesanan: cukup ditandai dibaca, lembar tetap terbuka.
                    if (!n.isAnnouncement) {
                        tab = AppTab.ORDERS
                        showNotif = false
                    }
                },
                onMarkAllRead = { scope.launch { container.notifStore.markAllRead() } },
                // Tanpa toast: lembar notifikasi menutupi toast; kartu yang hilang sudah jadi tandanya.
                onDelete = { n -> scope.launch { container.notifStore.remove(n.id) } },
                onDismiss = { showNotif = false },
            )
        }

        // Cek update setelah intro selesai (tidak menimpa intro / kunci malam). Gagal apa pun = diam saja.
        LaunchedEffect(showIntro, locked) {
            if (!showIntro && !locked && !container.updatePromptDone) {
                container.updatePromptDone = true
                container.updateChecker.check()?.let { pendingUpdate = it; showUpdate = true }
            }
        }
        BackHandler(enabled = showUpdate) { showUpdate = false }
        androidx.compose.animation.AnimatedVisibility(
            visible = showUpdate,
            modifier = Modifier.fillMaxSize(),
            enter = if (reducedMotion) EnterTransition.None else
                androidx.compose.animation.slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 6 } +
                    fadeIn(tween(260, easing = FastOutSlowInEasing)),
            exit = if (reducedMotion) ExitTransition.None else
                fadeOut(tween(200, easing = FastOutSlowInEasing)),
        ) {
            pendingUpdate?.let { u ->
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }) {
                    com.bnbcemilan.app.ui.update.UpdateScreen(
                        update = u,
                        onUpdate = {
                            if (!com.bnbcemilan.app.ui.components.Links.open(ctx, u.downloadUrl)) {
                                android.widget.Toast.makeText(ctx, "Tidak ada aplikasi yang bisa membuka tautan ini.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        onLater = { showUpdate = false },
                    )
                }
            }
        }

        if (showIntro) {
            IntroOverlay(onFinished = { showIntro = false }, reducedMotion = reducedMotion)
        }

        NightLockOverlay(locked = locked, nowTick = tick)
    }
}

/** Lama kunci layar paksa setelah server menolak pesanan karena Night Lock (jam HP belum terkunci). */
private const val SERVER_LOCK_MS = 60_000L

/** Jeda pembaruan otomatis status pesanan selama tab Pesanan terbuka. */
private const val ORDERS_POLL_MS = 10_000L
