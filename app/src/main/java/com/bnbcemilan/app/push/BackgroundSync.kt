package com.bnbcemilan.app.push

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bnbcemilan.app.BnbApp
import com.bnbcemilan.app.data.store.OrderRules
import com.bnbcemilan.app.data.store.OrderStore
import java.util.concurrent.TimeUnit

/**
 * Jaring pengaman tanpa FCM: WorkManager periodik (minimum Android 15 menit, bisa tertunda Doze)
 * yang menyinkronkan pesanan aktif. Hanya dijadwalkan selama ada pesanan aktif; berhenti sendiri bila tidak ada.
 */
class BackgroundSync(context: Context, private val orderStore: OrderStore) {
    private val appContext = context.applicationContext

    suspend fun refresh() {
        val wm = WorkManager.getInstance(appContext)
        val hasActive = OrderRules.watched(orderStore.snapshot(), System.currentTimeMillis()).isNotEmpty()
        if (!hasActive) {
            wm.cancelUniqueWork(NAME)
            return
        }
        val request = PeriodicWorkRequest.Builder(StatusWorker::class.java, 15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        // KEEP: jangan mengulang jadwal (dan menggeser waktunya) tiap kali app dibuka.
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    companion object {
        const val NAME = "status_poll"
    }
}

class StatusWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as BnbApp).container
        val hasActive = OrderRules.watched(container.orderStore.snapshot(), System.currentTimeMillis()).isNotEmpty()
        if (!hasActive) {
            WorkManager.getInstance(applicationContext).cancelUniqueWork(BackgroundSync.NAME)
            return Result.success()
        }
        // Gagal jaringan = coba lagi pada jadwal berikutnya; hasil Failed tidak menghentikan pekerjaan periodik.
        container.statusSync.sync()
        container.pushRegistrar.sync()
        return Result.success()
    }
}
