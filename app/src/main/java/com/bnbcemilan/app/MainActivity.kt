package com.bnbcemilan.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bnbcemilan.app.ui.StartScreen
import com.bnbcemilan.app.ui.debug.DebugScreen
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
        setContent {
            BnbTheme {
                // Fase 3: layar debug hanya di build debug; rilis tetap layar awal.
                if (BuildConfig.DEBUG) {
                    DebugScreen((application as BnbApp).container)
                } else {
                    StartScreen()
                }
            }
        }
    }
}
