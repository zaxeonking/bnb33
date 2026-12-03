package com.bnbcemilan.app.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.bnbcemilan.app.push.PushConfig
import com.bnbcemilan.app.push.PushDiag
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.launch

private fun diagRows(c: Context): List<Pair<String, String>> {
    val notifOn = try { NotificationManagerCompat.from(c).areNotificationsEnabled() } catch (e: Exception) { null }
    val battery = try {
        val pm = c.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(c.packageName)) "Tanpa batasan (bagus)" else "Dioptimalkan (sistem bisa menunda atau menghentikan notifikasi)"
    } catch (e: Exception) {
        "tidak diketahui"
    }
    return listOf(
        "Firebase di build ini" to if (PushConfig.enabled) "Aktif" else "NONAKTIF",
        "Format kunci Firebase" to PushConfig.problems().let { if (it.isEmpty()) "OK" else it.joinToString("\n") },
        "Inisialisasi Firebase" to (PushDiag.display(c, PushDiag.INIT) ?: "belum tercatat"),
        "Token FCM" to (PushDiag.display(c, PushDiag.TOKEN) ?: "belum tercatat"),
        "Pendaftaran ke server" to (PushDiag.display(c, PushDiag.SUBSCRIBE) ?: "belum tercatat"),
        "Push terakhir diterima" to (PushDiag.display(c, PushDiag.RECEIVED) ?: "belum pernah"),
        "Izin notifikasi" to when (notifOn) { true -> "Aktif"; false -> "MATI (nyalakan di pengaturan)"; null -> "tidak diketahui" },
        "Pembatasan baterai" to battery,
        "Perangkat" to "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
    )
}

private fun openSettings(c: Context, intent: Intent) {
    try {
        c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(c, "Pengaturan tidak bisa dibuka.", Toast.LENGTH_SHORT).show()
    }
}

/** Halaman diagnosis notifikasi: menunjukkan langkah push mana yang gagal + jalan pintas ke pengaturan. */
@Composable
fun NotifCheckPanel(onResync: (suspend () -> Unit)?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val rows = remember(tick) { diagRows(context) }
    val fullToken = remember(tick) { PushDiag.raw(context, PushDiag.TOKEN_FULL).orEmpty() }
    Column(Modifier.wrapWidth(520.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Kalau notifikasi tidak muncul saat app ditutup, lihat baris yang berisi GAGAL, NONAKTIF, atau MATI.",
            fontSize = 13.5.sp, lineHeight = 20.sp, color = BnbColors.Dark,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        CardColumn {
            rows.forEach { (k, v) ->
                Column {
                    Text(k, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp, color = BnbColors.OliveDeep)
                    Text(v, fontSize = 13.sp, lineHeight = 18.sp, color = BnbColors.Dark)
                }
            }
        }
        CardColumn {
            Text("Token FCM lengkap", fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp, color = BnbColors.OliveDeep)
            if (fullToken.isBlank()) {
                Text("Belum ada token. Tekan Daftarkan ulang token.", fontSize = 13.sp, lineHeight = 18.sp, color = BnbColors.Dark)
            } else {
                // Bisa ditekan lama untuk memilih/menyalin sebagian; teks otomatis turun baris sampai semua huruf terlihat.
                SelectionContainer {
                    Text(
                        fullToken,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp, lineHeight = 17.sp, color = BnbColors.Dark,
                    )
                }
                Text("${fullToken.length} karakter", fontSize = 12.sp, lineHeight = 16.sp, color = BnbColors.Muted)
            }
        }
        CardColumn {
            ContactLink(
                title = if (busy) "Mendaftarkan..." else "Daftarkan ulang token",
                subtitle = "Kirim token dan pesanan aktif ke server sekarang",
                icon = BnbIcons.Refresh,
                background = solid(BnbColors.Olive),
            ) {
                if (onResync != null && !busy) {
                    busy = true
                    scope.launch {
                        try { onResync() } finally { busy = false; tick++ }
                    }
                }
            }
            ContactLink(
                title = "Salin token FCM",
                subtitle = "Untuk tes kirim dari Firebase Console",
                icon = BnbIcons.Send,
                background = solid(BnbColors.Brown),
            ) {
                val token = PushDiag.raw(context, PushDiag.TOKEN_FULL)
                if (token.isNullOrBlank()) {
                    Toast.makeText(context, "Belum ada token. Coba daftarkan ulang dulu.", Toast.LENGTH_SHORT).show()
                } else {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("FCM token", token))
                    Toast.makeText(context, "Token disalin.", Toast.LENGTH_SHORT).show()
                }
            }
            ContactLink(
                title = "Bagikan token",
                subtitle = "Kirim token lengkap ke WhatsApp/email sendiri",
                icon = BnbIcons.Send,
                background = solid(BnbColors.OliveDeep),
            ) {
                if (fullToken.isBlank()) {
                    Toast.makeText(context, "Belum ada token. Coba daftarkan ulang dulu.", Toast.LENGTH_SHORT).show()
                } else {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, fullToken)
                    openSettings(context, Intent.createChooser(send, "Bagikan token"))
                }
            }
            ContactLink(
                title = "Pengaturan notifikasi",
                subtitle = "Pastikan notifikasi BnB Cemilan aktif",
                icon = BnbIcons.Bell,
                background = solid(BnbColors.Orange),
            ) {
                openSettings(
                    context,
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
            ContactLink(
                title = "Info aplikasi (baterai & izin)",
                subtitle = "Atur baterai ke Tanpa batasan, aktifkan Autostart",
                icon = BnbIcons.Lock,
                background = solid(BnbColors.Dark),
            ) {
                openSettings(
                    context,
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }
        }
    }
}
