# 02 — Keputusan Arsitektur

Prinsip utama: **karena gue tidak bisa compile dan lu hanya jalan lewat GitHub, kurangi hal yang bisa bikin build error.** Pilih dependency sedikit dan umum, hindari annotation processing bila tidak perlu.

## Keputusan
| # | Keputusan | Alasan |
|---|---|---|
| D1 | Backend tetap (Vercel + Supabase); app = klien baru | Validasi harga, Night Lock, upload bukti QRIS (butuh service key) sudah di server. Kunci rahasia tidak boleh masuk APK |
| D2 | Kotlin + Jetpack Compose + Material 3 (tema kustom) | Native penuh, mendukung API 21+ jadi aman untuk minSdk 23 |
| D3 | Single Activity + Navigation Compose, 1 modul `app` | Sederhana; pecah modul tidak perlu untuk skala ini |
| D4 | Arsitektur: UI → ViewModel (StateFlow) → Repository → API/Store; logika murni di `domain` | Logika murni bisa dites JUnit di CI tanpa emulator |
| D5 | Jaringan: OkHttp 4.12 + kotlinx.serialization (**tanpa Retrofit**, diputuskan di Fase 3: lebih sedikit dependency & penanganan error sepenuhnya di `HttpCaller`) | OkHttp 4.x stabil di API 21+. Parser **longgar** (`ignoreUnknownKeys`, `coerceInputValues`) karena JSON variasi dari DB bebas bentuk |
| D6 | DI manual (`AppContainer`), **tanpa Hilt/KSP** | Menghilangkan kelas error build yang paling sering |
| D7 | Penyimpanan lokal: **DataStore + JSON** (keranjang, pesanan, notifikasi, flag intro) — **tanpa Room** | Data kecil (≤20 pesanan, ≤50 notifikasi), setara localStorage web, tanpa KSP |
| D8 | Gambar: webp/png di `res/drawable-nodpi`, `painterResource`. **Tanpa Coil** | Hanya aset statis (logo, 4 gambar cara pesan, QRIS) |
| D9 | `minSdk 23`, `targetSdk 36`, `compileSdk` & AGP & Kotlin & Compose BOM **dikunci di Fase 0** | Lihat catatan versi di bawah |
| D10 | `java.time` lewat **core library desugaring** | `java.time` baru tersedia API 26; app minSdk 23 butuh WIB/format tanggal |
| D11 | Realtime: **bertahap** — polling+RPC dulu (Fase 7), WebSocket Realtime menyusul (Fase 8) | Realtime di web hanya sinyal; kebenaran tetap dari RPC `get_orders_status`. Polling saja sudah benar secara fungsi |
| D12 | Notifikasi saat app ditutup: **WorkManager** (polling berkala ≥15 mnt) di v1; **FCM** = opsional pasca v1 | FCM butuh proyek Firebase + endpoint push baru di backend |
| D13 | Konfigurasi `API_BASE_URL` dari **GitHub Variable** → `BuildConfig`. Anon key diambil saat runtime dari `/api/realtime-config` (sama seperti web) | Tidak ada rahasia di APK / repo |
| D14 | Tema terang saja (web tidak punya dark mode) | Samakan tampilan; dark mode = pekerjaan tambahan |
| D15 | Bahasa UI Indonesia saja, string di `strings.xml` | |
| D16 | Foto bukti QRIS lewat **Photo Picker** (`PickVisualMedia`) | Tanpa izin storage di semua versi Android (ada fallback di API rendah) |
| D17 | Buka WhatsApp via `Intent.ACTION_VIEW` ke `https://wa.me/...` + deklarasi `<queries>` | Perlu untuk Android 11+ (package visibility) |
| D18 | Build tanpa Gradle wrapper jar: workflow memakai `gradle/actions/setup-gradle` dengan versi Gradle eksplisit | Gue tidak bisa membuat biner `gradle-wrapper.jar` |
| D19 | Push saat app ditutup: **FCM** (pesan data prioritas tinggi) + WorkManager sebagai cadangan; Firebase diinisialisasi manual dari BuildConfig (tanpa google-services.json); backend = 2 fungsi Vercel tanpa dependensi + Supabase Database Webhook | Melengkapi D12 atas permintaan pemilik; detail di `10_FCM_SETUP.md` |

## Catatan versi (WAJIB dikunci di Fase 0, jangan asal "terbaru")
Hasil cek dokumentasi resmi Android: versi Compose BOM terbaru yang tertulis beda-beda per halaman (2026.06 s.d. 2026.09), dan **Compose 1.12 mensyaratkan `compileSdk 37` + AGP 9**. AGP 9 membawa perubahan besar (Kotlin bawaan, DSL berubah) → risiko build merah untuk proyek yang ditulis tanpa bisa dikompilasi.

Strategi:
1. Pilih **satu set versi yang saling cocok dan sudah matang** (kandidat: BOM dari jalur Compose **sebelum 1.12**, Kotlin 2.3.x dengan plugin `org.jetbrains.kotlin.plugin.compose` bernomor sama, AGP 8.x terbaru yang mendukung compileSdk 36, Gradle sesuai tabel kompatibilitas AGP).
2. Di awal Fase 0, gue cek ulang tabel kompatibilitas resmi (AGP ↔ Gradle ↔ Kotlin ↔ compileSdk) dan menulis `libs.versions.toml` final.
3. Naik ke AGP 9 / Compose 1.12 = fase terpisah di akhir (opsional), bukan di awal.
> Angka pasti **belum** ditetapkan di dokumen ini supaya tidak salah; ditetapkan & diverifikasi di Fase 0–1.

## Struktur paket (rencana)
```
app/src/main/java/id/bnb/cemilan/          (applicationId final: lihat 08)
├── BnbApp.kt                  Application + AppContainer
├── MainActivity.kt            edge-to-edge, splash, root Compose
├── core/        Money.kt, Clock.kt (WIB), Json.kt, Result.kt, Haptics.kt
├── domain/
│   ├── model/   Product, Category, VariantGroup, VariantOption, CartLine, Order, Notif, Review
│   ├── Catalog.kt     (port cart.js: groups/option/unitPrice)
│   ├── CartRules.kt   (key, resolve, total)
│   ├── Kelas.kt       (daftar resmi + validator + logika keyboard)
│   ├── Stage.kt       (stageOf + copyFor + stageLabel)
│   ├── Payment.kt     (quickAmounts, cashCalc, parseMoney)
│   ├── NightLock.kt   (hitung buka/tutup WIB + hitung mundur)
│   └── Receipt.kt     (template pesan WhatsApp)
├── data/
│   ├── api/     BnbApi.kt (Retrofit), SupabaseRest.kt, Dto.kt, ApiError.kt, TlsCompat.kt
│   ├── store/   CartStore, OrderStore, NotifStore, PrefStore (DataStore)
│   ├── repo/    CatalogRepo, OrderRepo, ReviewRepo, StatusSync
│   └── realtime/ RealtimeClient.kt (Fase 8)
├── notify/      NotifChannels.kt, SystemNotifier.kt, StatusWorker.kt
├── ui/
│   ├── theme/   Color, Type, Shape, Theme
│   ├── nav/     AppNav, TabBar (glass, swipe), Routes
│   ├── intro/   IntroOverlay, NightLockOverlay
│   ├── home/    HomeScreen, HowToCarousel, Panels
│   ├── menu/    MenuScreen, ProductCard, CategoryChips, ProductSheet, VariantSheet
│   ├── cart/    CartScreen, Checkout, KelasKeyboard, PaymentSection, SuccessScreen
│   ├── orders/  OrdersScreen, Stepper, ReviewSheet, NotifSheet
│   └── components/ Sheet, Toast, Skeleton, Stars, Badge
└── res/  drawable-nodpi (logo, cara-pesan, qris), values/strings.xml, xml/ (backup/data-extraction rules)
app/src/test/   tes JUnit untuk domain/*
app/src/androidTest/   tes instrumented (Fase 10)
```

