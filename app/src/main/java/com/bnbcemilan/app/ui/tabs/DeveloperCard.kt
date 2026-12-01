package com.bnbcemilan.app.ui.tabs

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.BuildConfig
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.components.Links
import com.bnbcemilan.app.ui.components.staggerIn
import com.bnbcemilan.app.ui.theme.BnbColors

/** Label versi di Profil: "v" + versionName dari app/build.gradle.kts; build = versionCode dari CI, jadi laporan bug bisa dicocokkan ke APK-nya. */
private val APP_VERSION = "v${BuildConfig.VERSION_NAME}"

private data class Dev(val name: String, val kelas: String, val color: Color)

private val Anra = Dev("Anra", "X-E4", BnbColors.Olive)
private val Aziz = Dev("Aziz", "X-E7", BnbColors.Orange)

/**
 * Isi halaman "Tim Pengembang" (dibuka dari tombol keempat di tab Profil, lewat InfoPageScreen):
 * peran tiap orang, versi aplikasi, tombol lapor bug (WhatsApp admin), ucapan terima kasih, dan hak cipta.
 */
@Composable
fun DeveloperCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versionText = "$APP_VERSION (build ${BuildConfig.VERSION_CODE})"
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier
            .staggerIn(1)
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), shape)
            .padding(16.dp),
    ) {
        Text(
            "Dibuat oleh", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))

        DevRow(role = "Website", devs = listOf(Anra))
        DevDivider()
        DevRow(role = "Aplikasi Android", devs = listOf(Aziz))
        DevDivider()
        DevRow(role = "Desain", devs = listOf(Anra, Aziz))

        Spacer(Modifier.height(14.dp))
        BnbButton(
            text = "Lapor Bug / Kasih Masukan",
            onClick = {
                val text = android.net.Uri.encode(
                    "Halo Admin BnB Cemilan, saya mau lapor bug / kasih masukan.\n\n" +
                        "Masalah: \n\n" +
                        "Versi app: $versionText\n" +
                        "HP: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
                )
                if (!Links.open(context, "https://wa.me/${StoreConfig.WHATSAPP_NUMBER}?text=$text")) {
                    Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            color = BnbColors.Olive,
        )

        Spacer(Modifier.height(16.dp))
        Text("Terima Kasih", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
        Spacer(Modifier.height(4.dp))
        Text(
            "Untuk bapak/ibu guru yang membimbing, pemilik BnB Cemilan yang sudah percaya, " +
                "dan teman-teman tester yang rela mencoba versi yang masih banyak bug-nya.",
            fontSize = 13.sp, lineHeight = 18.sp, color = BnbColors.Muted,
        )

        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(BnbColors.Line.copy(alpha = 0.8f)))
        Spacer(Modifier.height(12.dp))
        Text(
            "Versi $versionText",
            fontSize = 12.sp, color = BnbColors.Muted, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "© 2026 ${StoreConfig.NAME}",
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Muted, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DevDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(BnbColors.Line.copy(alpha = 0.8f)))
}

/** Satu baris peran: avatar inisial (bertumpuk bila lebih dari satu), nama, kelas di bawahnya. */
@Composable
private fun DevRow(role: String, devs: List<Dev>) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val size = 42.dp
        val overlap = 14.dp
        Box(Modifier.width(size + (size - overlap) * (devs.size - 1)).height(size)) {
            devs.forEachIndexed { i, dev ->
                Initial(dev, size, Modifier.offset(x = (size - overlap) * i))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(role, fontSize = 12.sp, color = BnbColors.Muted, fontWeight = FontWeight.SemiBold)
            Text(
                devs.joinToString(" & ") { it.name },
                fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
            )
            Text(devs.joinToString(" · ") { it.kelas }, fontSize = 12.5.sp, color = BnbColors.OliveDeep)
        }
    }
}

@Composable
private fun Initial(dev: Dev, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(dev.color, CircleShape)
            .border(2.dp, BnbColors.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(dev.name.first().uppercase(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.White)
    }
}
