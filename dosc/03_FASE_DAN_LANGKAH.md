# 03 — Fase & Langkah

Legenda ukuran: **S** kecil · **M** sedang · **L** besar (kemungkinan >1 zip kode).
Setiap fase diakhiri **Checkpoint**: apa yang lu jalankan di GitHub dan apa yang dilaporkan ke gue.

```
F0 Keputusan ─ F1 Skeleton+CI ─ F2 Domain+Tes ─ F3 Data ─ F4 Shell UI ─ F5 Menu ─ F6 Checkout
                                                                                      │
        F11 Rilis ─ F10 QA Kompatibilitas ─ F9 Poles Liquid ─ F8 Realtime/Background ─ F7 Pesanan+Notif+Ulasan
```
Fase 2 dan 3 bisa dikerjakan berurutan atau digabung bila F1 hijau. Fase 9 (poles) sengaja di belakang agar fungsi jalan dulu.

---
## Fase 0 — Keputusan & kunci versi (S) · tanpa kode aplikasi
**Tujuan:** semua hal yang tak boleh diubah-ubah sudah pasti sebelum menulis kode.
1. Lu jawab pertanyaan di `08_RISIKO_DAN_PERTANYAAN.md` (domain Vercel, applicationId, nama app, lokasi repo, dsb).
2. Gue cek ulang tabel kompatibilitas resmi AGP ↔ Gradle ↔ Kotlin ↔ Compose BOM ↔ compileSdk, lalu mengunci `libs.versions.toml`.
3. Cek rantai sertifikat TLS domain Vercel & Supabase (lihat `06` bagian TLS) — lu jalankan satu perintah/cek di browser, kirim hasilnya.
4. Tetapkan nama file keystore & rahasia GitHub yang dibutuhkan (daftar di `07`).
**Selesai bila:** semua pertanyaan terjawab; matriks versi final tertulis di `09_CATATAN_PROGRES.md`.

## Fase 1 — Skeleton proyek + CI hijau (M)
**Tujuan:** APK kosong yang bisa di-build di GitHub dan dipasang di HP.
1. Struktur Gradle: `settings.gradle.kts`, `build.gradle.kts` (root), `gradle/libs.versions.toml`, `app/build.gradle.kts` (minSdk 23, target 36, desugaring, compose, serialization, R8 off untuk debug).
2. `AndroidManifest.xml`: `INTERNET`, `POST_NOTIFICATIONS` (belum dipakai), `<queries>` (https/WhatsApp), `usesCleartextTraffic=false`, `allowBackup` + aturan ekstraksi data, tema splash.
3. `MainActivity` + layar "BnB Cemilan" sederhana (cream, logo) memakai tema final (warna/font).
4. Ikon peluncur adaptif dari logo (vector/foreground + monokrom untuk Android 13+), `values/strings.xml`.
5. Splash lewat `core-splashscreen` (kompatibel API 23+).
6. Workflow `android-build.yml`: dipicu manual **dan** setelah workflow `Auto Extract ZIP` selesai; build `assembleDebug`, jalankan `testDebugUnitTest`, unggah APK + laporan tes sebagai artifact.
7. Jalankan tes sampel (`1+1`) agar jalur tes terbukti hidup.
**Checkpoint:** Actions hijau → unduh artifact APK → pasang di HP → layar muncul. Laporkan: lolos/gagal + versi Android HP.

## Fase 2 — Domain murni + tes (M)
**Tujuan:** semua aturan bisnis terport & teruji tanpa UI.
1. `core/Money.kt`: format `Rp12.000` (locale id-ID, tanpa bergantung locale perangkat), `soldText` (`1RB+`).
2. `domain/Kelas.kt`: 21 kelas, validator, **mesin keyboard** (tombol aktif/nonaktif, auto-hyphen, hapus) berbasis awalan yang masih mungkin.
3. `domain/Catalog.kt` + `CartRules.kt`: grup variasi (1 & banyak), `unitPrice`, `key`, resolve, total. Port persis `cart.js` dan `priceFromDb` di server.
4. `domain/Payment.kt`: `quickAmounts`, `cashCalc`, `parseMoney`.
5. `domain/Stage.kt`: `stageOf` (urutan regex penting), `copyFor`, `stageLabel`, `shortId`.
6. `domain/NightLock.kt`: apakah tutup (WIB), sisa waktu buka 06.00, dengan `Clock` yang bisa disuntik untuk tes.
7. `domain/Receipt.kt`: template WhatsApp (lihat `05`).
8. Tes JUnit untuk tiap file di atas (tabel kasus dari aturan di `01`), termasuk kasus tepi: `00:59`, `01:00`, `05:59`, `06:00` WIB; `"X"→"X-"` dll; uang pas; nominal < total; `asName`; sku gabungan.
**Checkpoint:** `testDebugUnitTest` hijau. Laporkan jumlah tes lulus.

## Fase 3 — Data layer & jaringan (L)
**Tujuan:** app bisa bicara ke backend yang ada dan menyimpan data lokal.
1. `Dto.kt` (lenient): `ProductsResponse`, `ProductDto`, `VariantGroupDto/OptionDto`, `CategoryDto`, `OrderRequest/Response`, `ReviewDto`, `RealtimeConfig`, `StatusRow`.
2. `BnbApi` (Retrofit) untuk 4 endpoint Vercel + `SupabaseRest.getOrdersStatus()` (RPC).
3. `ApiError`: ambil `error` + `code` dari body JSON; pesan jaringan ramah ("Periksa koneksi…"); timeout wajar (QRIS upload lebih lama).
4. `TlsCompat.kt`: pastikan koneksi jalan di Android 6–7 (lihat `06`). Aktif hanya bila hasil cek Fase 0 menunjukkan perlu.
5. `data/store/*` dengan DataStore: `CartStore`, `OrderStore` (maks 20, sama bentuk `live.js`), `NotifStore` (maks 50, dedup), `PrefStore`.
6. `CatalogRepo`: muat, cache memori, `refresh()`, kategori cadangan bila server kosong, hapus otomatis item keranjang yang habis.
7. `AppContainer` merakit semuanya.
8. Layar **debug sementara** (disembunyikan di rilis): daftar produk + status koneksi.
**Checkpoint:** APK menampilkan daftar produk asli dari server. Laporkan: muncul/tidak; bila gagal, pesan error di layar.

## Fase 4 — Shell UI: tema, navigasi, beranda (L)
1. `ui/theme`: warna, tipografi, bentuk, komponen dasar (tombol olive/orange, chip, kartu).
2. Edge-to-edge benar (insets status/nav bar, IME) — wajib karena target 35+ memaksa edge-to-edge.
3. `AppNav`: 4 tab, state dipertahankan saat pindah tab, **BackHandler** (predictive back Android 13+/16): dari Menu/Pesanan kembali ke Beranda, baru keluar.
4. `TabBar` kaca (versi statis: indikator berpindah dengan animasi; geser penuh di Fase 9). Badge jumlah di tab Keranjang.
5. Header: logo, sapaan (berdasar jam), lonceng + badge (data dari `NotifStore`).
6. Beranda: hero + tombol "LIHAT DAFTAR MENU", panel Cara Pesan (carousel 4 gambar + titik + panah), Kontak (tombol WhatsApp admin), Sosial (tautan dari `index.html`), footer.
7. `NightLockOverlay` (kunci layar penuh + hitung mundur) + `IntroOverlay` versi sederhana (fade logo; goo menyusul di Fase 9).
8. State offline/gagal muat yang konsisten (tombol "Coba lagi").
**Checkpoint:** navigasi 4 tab jalan, beranda mirip web. Laporkan screenshot + catatan beda tampilan.

## Fase 5 — Menu & katalog (L)
1. `MenuScreen`: kolom pencarian (debounce), chip kategori (🔥 Best Seller → Semua Menu → kategori DB) dengan state aktif default **Semua Menu**.
2. `ProductCard`: nama, deskripsi, harga, baris `★ 4.9 | 125 terjual` / `Belum ada rating | …`, stiker BEST SELLER, label & redup untuk `isSold`, tombol + (hilang bila habis).
3. Grid responsif: 2 kolom ponsel, 3 kolom ≥700dp, 4 kolom ≥1100dp (pakai `WindowSizeClass`/lebar).
4. `VariantSheet`: satu & banyak grup, wajib pilih, tombol aktif hanya bila lengkap, teks bantu (`hint`).
5. `ProductSheet`: ringkasan rating + daftar ulasan (`GET /api/reviews?product_id=`).
6. Aturan Best Seller: chip disembunyikan bila `bestSellerReady=false`; pesan kosong; judul "bulan ini & 30 hari terakhir" bila `bestSellerFill`.
7. Auto-refresh 30 detik hanya saat layar terlihat (`repeatOnLifecycle(STARTED)`) + saat kembali ke app.
8. Tambah ke keranjang + toast + animasi badge.
**Checkpoint:** cari, filter, pilih variasi, tambah ke keranjang. Laporkan bug tampilan.

## Fase 6 — Keranjang & Checkout (L, kemungkinan 2 zip)
**6a Keranjang**
1. Tab Keranjang: daftar baris (nama, variasi, qty +/−, hapus), total, kosong-state. Skeleton ±0,75 dtk lalu "Detail Pesanan".
**6b Form & kelas**
2. Nama (≤60), Pengambilan (radio), Catatan (≤200).
3. **Keyboard Kelas kustom**: bidang kelas *tidak* memunculkan keyboard sistem; keypad Compose sendiri memakai mesin dari Fase 2; pesan error sama persis dengan web. Pindah ke kolom lain → keypad tertutup.
**6c Pembayaran**
4. Pilih QRIS/Cash. Cash: Uang Pas / Uang Kembali (tombol pecahan + input bebas, tampil kembalian, error "kurang Rp…").
5. QRIS: tampilkan gambar QRIS + nominal, tombol pilih bukti (Photo Picker), pratinjau, ganti/hapus.
6. `ProofImage`: decode aman (inSampleSize), koreksi rotasi EXIF, latar putih, kompres JPEG ≤1,5 MB dengan loop kualitas/skala (meniru `prepareProof`), base64 `NO_WRAP`. Dilakukan di dispatcher IO; jaga memori.
**6d Kirim**
7. `POST /api/orders` dengan payload persis (lihat `05`); tombol berubah teks ("MENGUNGGAH BUKTI…"/"MENYIMPAN PESANAN…") dan nonaktif saat proses.
8. Sukses: catat ke `OrderStore` → buka WhatsApp (struk dari `Receipt`) → kosongkan keranjang → layar sukses (ringkasan pembayaran memakai angka dari server).
9. Error: tampilkan pesan server apa adanya; kode `PRICE_CHANGED/MENU_CHANGED/MENU_UNAVAILABLE` → refresh katalog + kembali ke keranjang; 403 Night Lock → tampilkan overlay.
10. WhatsApp tidak terpasang → fallback ke browser / salin struk.
**Checkpoint:** satu pesanan Cash dan satu QRIS **sungguhan ke Supabase**; cek tabel `orders`. Laporkan hasil.

## Fase 7 — Pesanan, notifikasi, ulasan (L)
1. `StatusSync`: ambil pesanan aktif → `get_orders_status` (maks 20 id) → `applyStatus` (ubah tahap, buat notifikasi dedup, refresh katalog bila COMPLETED).
2. Pemicu sinkron: tiap 30 dtk saat app terlihat, saat `ON_START`, saat koneksi pulih (`ConnectivityManager.NetworkCallback`, aman API 23+), dan setelah pesanan dibuat.
3. Tab Pesanan: kartu pesanan + stepper (Menunggu · Disiapkan · Siap diambil/diantar · Selesai), daftar item, total, status teks asli bila tahap tak dikenal.
4. Sheet Notifikasi: daftar, tandai dibaca satu/semua, waktu relatif, badge di lonceng.
5. **Notifikasi sistem:** channel `order_status` (Android 8+), izin `POST_NOTIFICATIONS` diminta **kontekstual** (saat pesanan pertama berhasil, bukan saat buka app) di Android 13+; ketuk → buka tab Pesanan (`PendingIntent` dengan `FLAG_IMMUTABLE`). Tidak memuat nama/kelas.
6. Ulasan: tombol "Beri Penilaian/Ubah", `ReviewSheet` (bintang wajib, komentar ≤500), muat ulasan per pesanan, terjemah pesan error.
7. Pesanan lama tanpa `productId`: cocokkan lewat nama (meniru `productOf`).
**Checkpoint:** ubah status pesanan lewat admin web → status & notifikasi berubah di app (via polling). Laporkan.

## Fase 8 — Realtime & latar belakang (M)
1. Ambil URL + anon key dari `/api/realtime-config` (tolak bila kunci rahasia — meniru web).
2. Klien Realtime: **kandidat A** pustaka resmi supabase-kt; **kandidat B** WebSocket OkHttp + protokol Phoenix sendiri (kecil, tanpa dependency). Pilih saat Fase 8 setelah cek dokumentasi Realtime terbaru & dukungan minSdk — jangan diputuskan dari ingatan.
3. Berlangganan `order:<id>` event `status` **hanya untuk pesanan aktif**; sinyal → panggil `StatusSync`. Tutup saat app ke latar; sambung ulang + sinkron saat kembali.
4. `StatusWorker` (WorkManager periodik 15 mnt, syarat jaringan): sinkron pesanan aktif dan tampilkan notifikasi sistem bila ada perubahan; berhenti sendiri bila tak ada pesanan aktif.
5. Dokumentasikan batasan jujur: tanpa FCM, saat app ditutup notifikasi bisa terlambat (Doze, ≥15 mnt).
6. (Opsional, rancangan saja) jalur FCM mengikuti `PUSH_NOTIFICATION_DESIGN.md` — butuh `google-services.json`, endpoint `push-subscribe`/`push-send`, tabel `push_subscriptions`.
**Checkpoint:** perubahan status muncul < beberapa detik saat app terbuka.

## Fase 9 — Poles "Liquid Glass" (L)
1. **Tab bar geser mengikuti jari** persis spesifikasi: kunci geser horizontal setelah 8px, ikon di bawah jari naik keluar kapsul, indikator cair mengikuti ikon, halaman tidak ikut bergerak saat jari menggeser; tujuan = tab tempat ikon berada saat jari diangkat; komit bila >20% lebar layar **atau** (>20px dan kecepatan >0,5px/ms); animasi 340ms; boleh melewati >1 tab. Implementasi `pointerInput` + `Animatable` + `VelocityTracker`.
2. Intro **goo** (dua titik oranye/hijau menyatu jadi logo) di `Canvas`; durasi ±4,6 dtk; tombol Lewati; lewati bila skala animasi sistem = 0.
3. Efek kaca: blur sungguhan di Android 12+ (`RenderEffect`/`Modifier.blur` pada lapisan latar), **fallback** panel translusen + garis tepi di Android 6–11.
4. Transisi antar tab/kategori, animasi lonceng, badge, haptic ringan (`HapticFeedback`), dukungan reduce-motion.
5. Penyempurnaan aksesibilitas: `contentDescription`, `semantics` untuk tab/stepper/bintang, target sentuh ≥48dp.
**Checkpoint:** lu bandingkan rasa gerak dengan PWA; kirim daftar beda.

## Fase 10 — QA kompatibilitas (M)
1. Workflow matriks emulator di CI (API 23, 26, 29, 31/33, 34, 35, 36): jalankan tes instrumented dasar (buka app, pindah tab, tambah keranjang, layar checkout tampil). 
2. Daftar uji manual (lu di HP): lihat `06` bagian checklist.
3. Uji: font 200%, layar lipat/tablet/split-screen (API 36 mengabaikan kunci orientasi di layar ≥600dp), rotasi, edge-to-edge/gesture nav, mode penghemat daya, tanpa internet, internet lambat, kembali dari latar setelah lama (proses mati → state pulih).
4. Lint (`lintDebug`) dan perbaiki peringatan penting.
**Selesai bila:** tidak ada crash di matriks, checklist `06` tercentang.

## Fase 11 — Rilis (M)
1. R8/ProGuard (`minifyEnabled`, `shrinkResources`) + aturan keep untuk kotlinx.serialization/Retrofit; uji ulang di build rilis (R8 sering memunculkan bug yang tidak ada di debug).
2. Penandatanganan: keystore dari GitHub Secrets; `versionCode` otomatis dari nomor run; `versionName` semver.
3. Workflow `android-release.yml`: APK rilis bertanda tangan + AAB sebagai artifact (dan GitHub Release bila lu mau).
4. Siap Play Store (bila dipakai): kebijakan privasi, Data Safety (nama, kelas, foto bukti pembayaran dikirim ke server), target API terkini, dukungan halaman 16 KB (tidak ada pustaka native → aman, tetap diverifikasi), ikon & screenshot.
5. Dokumentasi untuk lu: cara rilis versi baru, cara ganti `API_BASE_URL`, cara rotasi keystore.
**Selesai bila:** APK rilis terpasang & lolos checklist di Android 6 dan Android 16.

---
## Aturan tiap fase (untuk gue)
- Setiap zip kode: **jalur file relatif ke root repo**, kompatibel dengan `unzip.yml` (ekstrak ke root, tanpa folder pembungkus).
- Selalu sertakan daftar file yang ditambah/diubah/dihapus di awal jawaban.
- Jangan ubah versi library di tengah jalan kecuali lu minta.
- Tulis kode defensif (null-safe, parser longgar) karena tidak bisa dikompilasi di sisi gue.
- Tiap fase menambah tes untuk logika murni.
