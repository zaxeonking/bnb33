package com.bnbcemilan.app.ui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.BuildConfig
import com.bnbcemilan.app.R
import com.bnbcemilan.app.ui.theme.BnbColors

/** Layar sementara Fase 1: bukti bahwa build, tema, ikon, dan konfigurasi bekerja. */
@Composable
fun StartScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BnbColors.Cream)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(150.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = BnbColors.Olive
        )
        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.labelLarge,
            color = BnbColors.Orange
        )
        Spacer(Modifier.height(32.dp))
        Text(
            text = "Fase 1 · Skeleton aplikasi native",
            style = MaterialTheme.typography.bodyLarge,
            color = BnbColors.Dark,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Server: ${BuildConfig.API_BASE_URL}",
            style = MaterialTheme.typography.bodySmall,
            color = BnbColors.Muted,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Versi ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · Android API ${Build.VERSION.SDK_INT}",
            style = MaterialTheme.typography.bodySmall,
            color = BnbColors.Muted,
            textAlign = TextAlign.Center
        )
    }
}
