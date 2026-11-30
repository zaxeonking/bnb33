package com.bnbcemilan.app.notify

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bnbcemilan.app.MainActivity
import com.bnbcemilan.app.R
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.ui.nav.AppTab

object NotifChannels {
    const val ORDER_STATUS = "order_status"
}

/** Kapan izin POST_NOTIFICATIONS diminta: Android 13+, belum diizinkan, dan belum pernah ditanya. */
object NotifPermission {
    const val FIRST_SDK = 33

    fun shouldAsk(sdk: Int, granted: Boolean, alreadyAsked: Boolean): Boolean =
        sdk >= FIRST_SDK && !granted && !alreadyAsked
}

/**
 * Notifikasi sistem status pesanan. Isi hanya judul + teks tahap (tanpa nama/kelas pelanggan).
 * Ketuk -> membuka tab Pesanan (PendingIntent FLAG_IMMUTABLE).
 */
class SystemNotifier(context: Context) {
    private val appContext = context.applicationContext

    init {
        // Android 8+: wajib ada channel. Di bawahnya NotificationChannelCompat tidak melakukan apa-apa.
        val channel = NotificationChannelCompat.Builder(NotifChannels.ORDER_STATUS, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName("Status pesanan")
            .setDescription("Pemberitahuan saat status pesananmu berubah.")
            .build()
        NotificationManagerCompat.from(appContext).createNotificationChannel(channel)
    }

    /** false bila izin ditolak (Android 13+) atau notifikasi app dimatikan di pengaturan. */
    fun enabled(): Boolean = NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    @SuppressLint("MissingPermission")
    fun show(notif: StoredNotif) {
        if (!enabled()) return
        val intent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_OPEN_ORDERS
            putExtra(EXTRA_OPEN_TAB, AppTab.ORDERS.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(appContext, NotifChannels.ORDER_STATUS)
            .setSmallIcon(R.drawable.ic_stat_order)
            .setContentTitle(notif.title)
            .setContentText(notif.body.replace('\n', ' '))
            .setStyle(NotificationCompat.BigTextStyle().bigText(notif.body))
            .setColor(ACCENT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setWhen(if (notif.ts > 0L) notif.ts else System.currentTimeMillis())
            .setShowWhen(true)
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(notif.id.hashCode(), notification)
        } catch (e: SecurityException) {
            // izin dicabut di tengah jalan: abaikan, notifikasi dalam app tetap ada
        }
    }

    companion object {
        const val ACTION_OPEN_ORDERS = "com.bnbcemilan.app.OPEN_ORDERS"
        const val EXTRA_OPEN_TAB = "open_tab"
        private val ACCENT = Color.rgb(0xD9, 0x77, 0x06)
    }
}
