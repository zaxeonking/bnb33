package com.bnbcemilan.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.notify.NotifPermission
import com.bnbcemilan.app.notify.SystemNotifier
import com.bnbcemilan.app.ui.AppRoot
import com.bnbcemilan.app.ui.nav.AppTab
import com.bnbcemilan.app.ui.theme.BnbTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Hasil dialog izin tidak perlu diproses: status izin dibaca ulang tiap kali notifikasi akan tampil. */
    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Edge-to-edge wajib di Android 15+ (target 35+). Tema app terang saja → ikon bar gelap.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        val container = (application as BnbApp).container

        // Ketukan notifikasi sistem yang membuka app dari nol. Saat layar diputar (savedInstanceState != null)
        // intent lama tidak diproses ulang.
        if (savedInstanceState == null) handleIntent(intent)

        // Katalog: muat saat app terlihat, lalu tiap 30 dtk; berhenti otomatis saat app ke latar
        // dan langsung muat ulang saat kembali (setara setInterval + visibilitychange di web).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    container.catalogRepo.refresh()
                    delay(CATALOG_REFRESH_MS)
                }
            }
        }

        // Status pesanan: sinkron saat app terlihat (ON_START), lalu tiap 30 dtk, dan saat koneksi pulih.
        // Seluruhnya berhenti saat app ke latar; di latar/tertutup ditangani FCM + WorkManager (Fase 8).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.refreshBackground(force = true)
                launch {
                    while (true) {
                        container.statusSync.sync()
                        delay(StoreConfig.POLL_MS)
                    }
                }
                launch {
                    container.connectivity.availability().collect {
                        container.statusSync.sync(minGapMs = NETWORK_MIN_GAP_MS)
                        container.inboxSync.sync(minGapMs = NETWORK_MIN_GAP_MS)
                    }
                }
                // Kotak masuk server (v25): saat app terlihat, lalu tiap 60 dtk (sama dengan web).
                launch {
                    while (true) {
                        container.inboxSync.sync()
                        delay(StoreConfig.INBOX_POLL_MS)
                    }
                }
            }
        }

        // Izin notifikasi (Android 13+): diminta saat app dibuka (sekali; hanya bila belum diizinkan dan belum
        // pernah ditanya), dan hanya saat app di depan. Permintaan setelah pesanan pertama tetap ada sebagai
        // cadangan (bila dialog pertama tak sempat tampil).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                askNotifPermissionIfNeeded(container)
                container.notifPermissionRequests.receiveAsFlow().collect {
                    askNotifPermissionIfNeeded(container)
                }
            }
        }

        setContent {
            BnbTheme {
                AppRoot(container)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(source: Intent?) {
        val i = source ?: return
        val name = i.getStringExtra(SystemNotifier.EXTRA_OPEN_TAB) ?: return
        (application as BnbApp).container.navRequests.value = AppTab.fromName(name)
        i.removeExtra(SystemNotifier.EXTRA_OPEN_TAB)
    }

    private suspend fun askNotifPermissionIfNeeded(container: AppContainer) {
        val granted = Build.VERSION.SDK_INT < NotifPermission.FIRST_SDK ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val asked = container.prefStore.notifPermissionAsked.first()
        if (NotifPermission.shouldAsk(Build.VERSION.SDK_INT, granted, asked)) {
            container.prefStore.setNotifPermissionAsked()
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private companion object {
        const val CATALOG_REFRESH_MS = 30_000L

        /** Callback jaringan sering datang beruntun (Wi-Fi + seluler, atau sesaat setelah ON_START). */
        const val NETWORK_MIN_GAP_MS = 3_000L
    }
}
