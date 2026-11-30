package com.bnbcemilan.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.bnbcemilan.app.ui.AppRoot
import com.bnbcemilan.app.ui.theme.BnbTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Edge-to-edge wajib di Android 15+ (target 35+). Tema app terang saja → ikon bar gelap.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        // Katalog: muat saat app terlihat, lalu tiap 30 dtk; berhenti otomatis saat app ke latar
        // dan langsung muat ulang saat kembali (setara setInterval + visibilitychange di web).
        val container = (application as BnbApp).container
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    container.catalogRepo.refresh()
                    delay(CATALOG_REFRESH_MS)
                }
            }
        }
        setContent {
            BnbTheme {
                AppRoot((application as BnbApp).container)
            }
        }
    }

    private companion object {
        const val CATALOG_REFRESH_MS = 30_000L
    }
}
