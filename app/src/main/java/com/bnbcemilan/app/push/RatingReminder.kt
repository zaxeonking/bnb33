package com.bnbcemilan.app.push

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bnbcemilan.app.BnbApp
import com.bnbcemilan.app.data.repo.StatusLogic
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.Stage
import com.bnbcemilan.app.domain.StageRules
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/** Aturan murni pengingat menilai: sekali, 24 jam setelah Selesai, hanya bila belum dinilai. */
object RatingReminderRules {
    /** Saat pengingat jatuh tempo; null bila pesanan tidak perlu pengingat (belum/tidak Selesai, tak diketahui, sudah diingatkan). */
    fun dueAt(o: StoredOrder): Long? =
        if (o.stage == Stage.COMPLETED && o.completedAt > 0L && !o.rateReminded) {
            o.completedAt + StageRules.RATE_REMINDER_DELAY_MS
        } else {
            null
        }

    /** Sisa waktu tunggu (>= 0), atau null bila tidak perlu dijadwalkan. */
    fun delayMs(o: StoredOrder, nowMs: Long): Long? = dueAt(o)?.let { maxOf(0L, it - nowMs) }

    /** Terlambat jauh (HP lama mati/Doze): dilewati saja. */
    fun tooLate(o: StoredOrder, nowMs: Long): Boolean =
        dueAt(o)?.let { nowMs - it > StageRules.RATE_REMINDER_MAX_LATE_MS } ?: false
}

/**
 * Menjadwalkan satu WorkManager sekali-jalan per pesanan Selesai (jatuh tempo 24 jam setelah selesai).
 * Aman dipanggil berulang: pekerjaan yang sudah terjadwal dibiarkan (KEEP).
 */
class RatingReminder(context: Context) {
    private val appContext = context.applicationContext

    fun scheduleAll(orders: List<StoredOrder>, nowMs: Long = System.currentTimeMillis()) {
        val wm = WorkManager.getInstance(appContext)
        for (o in orders) {
            val delay = RatingReminderRules.delayMs(o, nowMs) ?: continue
            val request = OneTimeWorkRequest.Builder(RateReminderWorker::class.java)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putString(KEY_ORDER, o.id).build())
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniqueWork(NAME_PREFIX + o.id, ExistingWorkPolicy.KEEP, request)
        }
    }

    companion object {
        const val KEY_ORDER = "order_id"
        const val NAME_PREFIX = "rate_remind_"
    }
}

class RateReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(RatingReminder.KEY_ORDER) ?: return Result.success()
        val c = (applicationContext as BnbApp).container
        val now = System.currentTimeMillis()
        val order = c.orderStore.snapshot().firstOrNull { it.id == id } ?: return Result.success()
        val due = RatingReminderRules.dueAt(order) ?: return Result.success()
        if (now < due) return Result.success()   // jam bergeser: dijadwalkan ulang saat app dibuka
        if (RatingReminderRules.tooLate(order, now)) {
            markDone(c, id)
            return Result.success()
        }
        // Sudah dinilai (dari app/notifikasi/web)? Tidak perlu diingatkan.
        val reviewed = try {
            c.api.getReviewsByOrder(id).isNotEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return if (runAttemptCount < 3) Result.retry() else Result.success()
        }
        markDone(c, id)   // sekali saja: setelah ini tidak diulang walau tetap belum dinilai
        if (reviewed) return Result.success()
        val notif = StatusLogic.rateReminderNotif(order, now)
        if (c.notifStore.pushIfNew(notif)) c.notifier.show(notif)
        return Result.success()
    }

    private suspend fun markDone(c: com.bnbcemilan.app.AppContainer, id: String) {
        c.orderStore.update { cur -> cur.map { if (it.id == id) it.copy(rateReminded = true) else it } }
    }
}
