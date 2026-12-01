package com.bnbcemilan.app.notify

import com.bnbcemilan.app.data.api.ApiErrors
import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.api.BnbApi
import com.bnbcemilan.app.data.repo.CatalogRepo
import com.bnbcemilan.app.data.repo.StatusLogic
import com.bnbcemilan.app.data.store.NotifStore
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.domain.ReviewRules
import com.bnbcemilan.app.domain.Stage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout

/**
 * Kirim ulasan dari notifikasi. Bintang yang diketuk berlaku untuk SEMUA produk di pesanan itu
 * (server menyimpan ulasan per produk); komentar (opsional) ikut ke tiap produk.
 * Kirim ulang untuk pesanan+produk yang sama = ubah ulasan, jadi mengganti bintang aman.
 */
class NotifReviewer(
    private val api: BnbApi,
    private val orderStore: OrderStore,
    private val notifStore: NotifStore,
    private val catalogRepo: CatalogRepo,
    private val notifier: SystemNotifier,
) {
    suspend fun submit(orderId: String, rating: Int, comment: String?) {
        if (!RatingText.validRating(rating)) return
        val order = orderStore.snapshot().firstOrNull { it.id == orderId } ?: return
        val notif = notifStore.snapshot().firstOrNull { it.id == StatusLogic.notifId(orderId, Stage.COMPLETED) }
            ?: StatusLogic.notifFor(order, Stage.COMPLETED, order.pickup, System.currentTimeMillis())
            ?: return
        val clean = ReviewRules.commentOrNull(comment.orEmpty())

        // Wajib memperbarui notifikasi yang sama, kalau tidak indikator "mengirim" balasan inline tidak hilang.
        notifier.show(notif, RatingUi(rating, clean, RatingStage.SENDING), quiet = true)

        val result = try {
            // Pesanan lama tanpa productId dicocokkan lewat nama: butuh katalog.
            if (order.items.any { it.productId.isNullOrBlank() } && catalogRepo.state.value.products.isEmpty()) {
                catalogRepo.refresh()
            }
            val targets = ReviewRules.targets(order.items, catalogRepo.state.value.products)
            if (targets.isEmpty()) {
                RatingUi(rating, clean, RatingStage.ERROR, RatingText.NO_TARGET)
            } else {
                // Batas waktu < 10 dtk: penerima siaran tidak boleh menggantung.
                withTimeout(SEND_TIMEOUT_MS) {
                    coroutineScope {
                        targets.map { t -> async { api.postReview(orderId, t.productId, rating, clean) } }.awaitAll()
                    }
                }
                RatingUi(rating, clean, RatingStage.SENT)
            }
        } catch (e: TimeoutCancellationException) {
            RatingUi(rating, clean, RatingStage.ERROR, "Koneksi lambat. Ketuk bintang untuk coba lagi.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = (e as? ApiException)?.let { ReviewRules.errorMessage(it) } ?: ApiErrors.MSG_UNKNOWN
            RatingUi(rating, clean, RatingStage.ERROR, msg)
        }
        notifier.show(notif, result, quiet = true)
    }

    private companion object {
        const val SEND_TIMEOUT_MS = 8_000L
    }
}
