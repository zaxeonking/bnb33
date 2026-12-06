package com.bnbcemilan.app

import android.content.Context
import com.bnbcemilan.app.data.api.ApiJson
import com.bnbcemilan.app.data.api.BnbApi
import com.bnbcemilan.app.data.api.RealtimeConfigCache
import com.bnbcemilan.app.data.api.SupabaseRest
import com.bnbcemilan.app.data.api.TlsCompat
import com.bnbcemilan.app.data.net.ConnectivityWatcher
import com.bnbcemilan.app.data.repo.CatalogRepo
import com.bnbcemilan.app.data.repo.InboxSync
import com.bnbcemilan.app.data.repo.StatusSync
import com.bnbcemilan.app.data.store.CartStore
import com.bnbcemilan.app.data.store.NotifStore
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.data.store.PrefStore
import com.bnbcemilan.app.data.store.ProfileStore
import com.bnbcemilan.app.data.store.bnbDataStore
import com.bnbcemilan.app.data.update.UpdateChecker
import com.bnbcemilan.app.notify.NotifReviewer
import com.bnbcemilan.app.notify.SystemNotifier
import com.bnbcemilan.app.push.BackgroundSync
import com.bnbcemilan.app.push.PushHandler
import com.bnbcemilan.app.push.PushRegistrar
import com.bnbcemilan.app.ui.cart.CheckoutState
import com.bnbcemilan.app.ui.nav.AppTab
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** DI manual (tanpa Hilt/KSP): merakit klien jaringan, penyimpanan lokal, dan repositori. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val httpClient: OkHttpClient = TlsCompat.apply(
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
    ).build()

    val api = BnbApi(httpClient, BuildConfig.API_BASE_URL)
    val realtimeConfig = RealtimeConfigCache(api)
    val supabase = SupabaseRest(httpClient, { realtimeConfig.get() })

    private val dataStore = bnbDataStore(appContext)
    val cartStore = CartStore(dataStore, ApiJson.store)
    val orderStore = OrderStore(dataStore, ApiJson.store)
    val notifStore = NotifStore(dataStore, ApiJson.store)
    val prefStore = PrefStore(dataStore)
    val profileStore = ProfileStore(dataStore)

    val catalogRepo = CatalogRepo(api, cartStore)

    /** Cek APK terbaru di GitHub Releases (halaman "Perbarui versi"). Nonaktif bila GITHUB_REPO kosong. */
    val updateChecker = UpdateChecker(httpClient, BuildConfig.GITHUB_REPO, BuildConfig.VERSION_CODE)

    val notifier = SystemNotifier(appContext)
    /** Pengingat menilai 24 jam setelah pesanan Selesai (sekali, hanya bila belum dinilai). */
    val ratingReminder = com.bnbcemilan.app.push.RatingReminder(appContext)
    val statusSync = StatusSync(supabase, orderStore, notifStore, catalogRepo, notifier, ratingReminder)
    /** Kotak masuk notifikasi server (v25): pengumuman + status pesanan yang dipush saat app tertutup. */
    val inboxSync = InboxSync(api, orderStore, notifStore)
    /** Ulasan langsung dari notifikasi "Pesanan Selesai" (bintang + komentar inline). */
    val notifReviewer = NotifReviewer(api, orderStore, notifStore, catalogRepo, notifier)
    val connectivity = ConnectivityWatcher(appContext)

    // Fase 8: notifikasi saat app ditutup. FCM = jalur cepat (push dari server), WorkManager = jaring pengaman.
    val pushRegistrar = PushRegistrar(appContext, api, orderStore, prefStore)
    val pushHandler = PushHandler(orderStore, notifStore, notifier, ratingReminder)
    val backgroundSync = BackgroundSync(appContext, orderStore)

    /**
     * Selaraskan pekerjaan latar dengan pesanan aktif: jadwalkan/hentikan WorkManager dan daftarkan
     * token FCM + id pesanan aktif ke server. Murah bila tak ada perubahan; aman dipanggil berulang.
     */
    fun refreshBackground(force: Boolean = false) {
        appScope.launch {
            backgroundSync.refresh()
            ratingReminder.scheduleAll(orderStore.snapshot())
            // force = true saat app dibuka: daftarkan ulang token ke server walau tanda lokal tak berubah,
            // supaya baris token yang sempat terhapus di server (token basi dibersihkan otomatis) pulih sendiri.
            pushRegistrar.sync(force = force)
        }
    }

    /** Permintaan pindah tab dari luar komposisi (ketuk notifikasi sistem). Dikonsumsi AppRoot. */
    val navRequests = MutableStateFlow<AppTab?>(null)

    /** Minta izin notifikasi (Android 13+) pada saat yang tepat; ditunda MainActivity sampai app terlihat. */
    val notifPermissionRequests = Channel<Unit>(Channel.CONFLATED)

    /** State form checkout: di sini (bukan di komposisi) agar selamat dari pindah tab & rotasi layar. */
    val checkout = CheckoutState(api, cartStore, orderStore, profileStore, catalogRepo, appScope, appContext) { order ->
        notifPermissionRequests.trySend(Unit)
        statusSync.onOrderPlaced(order)
        refreshBackground()
    }

    /** Intro hanya diputar sekali per proses (sama dengan sessionStorage di web). */
    @Volatile
    var introShown: Boolean = false

    /** Ajakan update hanya ditampilkan sekali per proses; "Nanti aja" menyimpannya sampai app dibuka lagi. */
    @Volatile
    var updatePromptDone: Boolean = false
}
