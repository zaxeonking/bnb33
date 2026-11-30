package com.bnbcemilan.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Kolom isi maksimal 1200dp di tengah + jarak 16dp kiri-kanan (sama dengan `.wrap` di web). */
fun Modifier.wrapWidth(maxWidth: Dp = 1200.dp): Modifier = this.widthIn(max = maxWidth).fillMaxWidth().padding(horizontal = 16.dp)

/** true bila pengguna mematikan animasi sistem (skala durasi animator = 0): animasi dilewati. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (e: Exception) {
            false
        }
    }
}

/** Buka tautan di aplikasi luar (WhatsApp/browser/email). false bila tak ada aplikasi yang bisa menangani. */
object Links {
    fun open(context: Context, url: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    fun email(context: Context, to: String, subject: String): Boolean = try {
        val uri = Uri.parse("mailto:$to?subject=${Uri.encode(subject)}")
        context.startActivity(Intent(Intent.ACTION_SENDTO, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
