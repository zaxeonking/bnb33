package com.bnbcemilan.app.notify

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.bnbcemilan.app.MainActivity
import com.bnbcemilan.app.R
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.domain.Stage
import com.bnbcemilan.app.ui.nav.AppTab

object NotifChannels {
    const val ORDER_STATUS = "order_status"

    /** Pengumuman dari penjual (push broadcast bertipe "notification", ditampilkan sistem saat app di latar). */
    const val ANNOUNCEMENT = "announcements"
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
 *
 * Tahap "Selesai" punya 5 bintang yang bisa diketuk langsung di notifikasi; setelah menilai muncul
 * tombol balasan inline untuk menambah komentar (lihat [ReviewActionReceiver]).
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
        val announce = NotificationChannelCompat.Builder(NotifChannels.ANNOUNCEMENT, NotificationManagerCompat.IMPORTANCE_HIGH)
            .setName("Pengumuman")
            .setDescription("Pengumuman dan info dari BnB Cemilan.")
            .build()
        NotificationManagerCompat.from(appContext).createNotificationChannel(announce)
    }

    /** false bila izin ditolak (Android 13+) atau notifikasi app dimatikan di pengaturan. */
    fun enabled(): Boolean = NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    /**
     * [rating] null = otomatis: tahap COMPLETED mendapat bintang (keadaan awal), tahap lain notifikasi biasa.
     * [quiet] true untuk pembaruan di tempat (tanpa bunyi/getar ulang).
     */
    @SuppressLint("MissingPermission")
    fun show(notif: StoredNotif, rating: RatingUi? = null, quiet: Boolean = false) {
        if (!enabled()) return
        val pending = PendingIntent.getActivity(
            appContext,
            0,
            ordersIntent(appContext),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val ui = rating ?: if (notif.stage == Stage.COMPLETED.name) RatingUi() else null
        val builder = NotificationCompat.Builder(appContext, NotifChannels.ORDER_STATUS)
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
            .setOnlyAlertOnce(quiet)
        if (ui != null) applyRating(builder, notif, ui)
        try {
            NotificationManagerCompat.from(appContext).notify(notif.id.hashCode(), builder.build())
        } catch (e: SecurityException) {
            // izin dicabut di tengah jalan: abaikan, notifikasi dalam app tetap ada
        }
    }

    /** Ganti tampilan notifikasi dengan 5 bintang (ringkas + diperluas) dan, setelah menilai, tombol komentar. */
    private fun applyRating(builder: NotificationCompat.Builder, notif: StoredNotif, ui: RatingUi) {
        val hint = RatingText.hint(ui)
        val small = RemoteViews(appContext.packageName, R.layout.notif_rating_small)
        val big = RemoteViews(appContext.packageName, R.layout.notif_rating_big)
        small.setTextViewText(R.id.rating_title, if (ui.stage == RatingStage.ASK) notif.title else hint)
        big.setTextViewText(R.id.rating_title, notif.title)
        big.setTextViewText(R.id.rating_body, notif.body)
        big.setTextViewText(R.id.rating_hint, hint)
        for (views in listOf(small, big)) fillStars(views, notif.orderId, ui)

        builder
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomBigContentView(big)

        // Komentar hanya setelah bintang terkirim (ulasan wajib punya bintang).
        if (ui.stage == RatingStage.SENT) {
            val input = RemoteInput.Builder(ReviewActionReceiver.KEY_COMMENT)
                .setLabel("Tulis komentar…")
                .build()
            val intent = reviewIntent(notif.orderId, ui.rating, ui.comment, isComment = true)
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pi = PendingIntent.getBroadcast(appContext, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or mutable)
            val label = if (ui.comment.isNullOrBlank()) "Tambah komentar" else "Ubah komentar"
            builder.addAction(
                NotificationCompat.Action.Builder(R.drawable.ic_stat_order, label, pi)
                    .addRemoteInput(input)
                    .setAllowGeneratedReplies(false)
                    .build(),
            )
        }
    }

    private fun fillStars(views: RemoteViews, orderId: String, ui: RatingUi) {
        STAR_IDS.forEachIndexed { index, viewId ->
            val n = index + 1
            views.setImageViewResource(
                viewId,
                if (n <= ui.rating) R.drawable.ic_notif_star_on else R.drawable.ic_notif_star_off,
            )
            views.setContentDescription(viewId, "$n bintang")
            // Saat mengirim, bintang tidak bisa diketuk lagi (cegah kirim ganda).
            if (ui.stage != RatingStage.SENDING) {
                val pi = PendingIntent.getBroadcast(
                    appContext,
                    0,
                    reviewIntent(orderId, n, ui.comment, isComment = false),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                views.setOnClickPendingIntent(viewId, pi)
            }
        }
    }

    /** Intent eksplisit ke penerima; `data` unik per (jenis, pesanan, bintang) agar PendingIntent tidak bertabrakan. */
    private fun reviewIntent(orderId: String, rating: Int, comment: String?, isComment: Boolean): Intent =
        Intent(appContext, ReviewActionReceiver::class.java).apply {
            action = ReviewActionReceiver.ACTION_REVIEW
            data = Uri.parse("bnb://review/${if (isComment) "comment" else "rate"}/$orderId/$rating")
            putExtra(ReviewActionReceiver.EXTRA_ORDER_ID, orderId)
            putExtra(ReviewActionReceiver.EXTRA_RATING, rating)
            putExtra(ReviewActionReceiver.EXTRA_IS_COMMENT, isComment)
            if (!comment.isNullOrBlank()) putExtra(ReviewActionReceiver.EXTRA_COMMENT, comment)
        }

    companion object {
        const val ACTION_OPEN_ORDERS = "com.bnbcemilan.app.OPEN_ORDERS"
        const val EXTRA_OPEN_TAB = "open_tab"
        private val ACCENT = Color.rgb(0xD9, 0x77, 0x06)
        private val STAR_IDS = intArrayOf(R.id.star1, R.id.star2, R.id.star3, R.id.star4, R.id.star5)

        /** Buka app di tab Pesanan (ketuk notifikasi; juga cadangan Android 6 tanpa balasan inline). */
        fun ordersIntent(context: Context): Intent =
            Intent(context.applicationContext, MainActivity::class.java).apply {
                action = ACTION_OPEN_ORDERS
                putExtra(EXTRA_OPEN_TAB, AppTab.ORDERS.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
    }
}
