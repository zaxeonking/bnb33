package com.bnbcemilan.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.bnbcemilan.app.BnbApp
import kotlinx.coroutines.launch

/**
 * Menerima ketukan bintang / balasan komentar dari notifikasi "Pesanan Selesai".
 * Tidak membuka app: kirim ulasan di latar, lalu perbarui notifikasi yang sama.
 */
class ReviewActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REVIEW) return
        val orderId = intent.getStringExtra(EXTRA_ORDER_ID)?.takeIf { it.isNotBlank() } ?: return
        val rating = intent.getIntExtra(EXTRA_RATING, 0)
        if (!RatingText.validRating(rating)) return

        val isComment = intent.getBooleanExtra(EXTRA_IS_COMMENT, false)
        val comment: String?
        if (isComment) {
            val results = RemoteInput.getResultsFromIntent(intent)
            if (results == null) {
                // Android 6 (API 23) tidak punya balasan inline: buka app di tab Pesanan.
                context.startActivity(SystemNotifier.ordersIntent(context))
                return
            }
            comment = results.getCharSequence(KEY_COMMENT)?.toString()
        } else {
            // Ketuk bintang: komentar yang sudah terkirim ikut dibawa agar tidak terhapus saat bintang diubah.
            comment = intent.getStringExtra(EXTRA_COMMENT)
        }

        val container = (context.applicationContext as BnbApp).container
        val pending = goAsync()
        container.appScope.launch {
            try {
                container.notifReviewer.submit(orderId, rating, comment)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REVIEW = "com.bnbcemilan.app.REVIEW_FROM_NOTIF"
        const val EXTRA_ORDER_ID = "order_id"
        const val EXTRA_RATING = "rating"
        const val EXTRA_COMMENT = "comment"
        const val EXTRA_IS_COMMENT = "is_comment"
        const val KEY_COMMENT = "comment_input"
    }
}
