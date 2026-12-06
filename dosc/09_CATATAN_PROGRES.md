# 09 — Catatan Progres (tempel file ini ke chat baru bila perlu)

## Keputusan yang sudah dikunci
- applicationId: com.bnbcemilan.app
- Nama app: BnB Cemilan
- API_BASE_URL: https://bnb33.vercel.app
- Repo: _(terpisah / satu repo + subfolder android/)_
- Distribusi: _(APK / Play Store)_
- Versi pustaka Fase 3: kotlinx-serialization-json 1.10.0 · OkHttp 4.12.0 · DataStore 1.2.1 · coroutines 1.10.2
- Versi terkunci: AGP 8.13.0 · Gradle 8.13 · Kotlin 2.3.21 · Compose BOM 2026.05.00 · compileSdk/targetSdk 36 · minSdk 23 · JDK 17
- Hasil cek TLS (penerbit sertifikat Vercel / Supabase): _(isi)_ → TlsCompat dibutuhkan? _(ya/tidak)_

## Status fase
- [x] F0 Keputusan & kunci versi
- [x] F1 Skeleton + CI hijau (APK terpasang di HP, build 3, Android API 34)
- [x] F2 Domain murni + tes (CI hijau)
- [~] F3 Data layer & jaringan (build pertama merah karena `/*` di KDoc BnbApi.kt, sudah diperbaiki; menunggu CI hijau)
- [~] F4 Shell UI & beranda (kode ditulis, menunggu CI + cek di HP)
- [~] F5 Menu & katalog (kode ditulis, menunggu CI + cek di HP)
- [~] F6 Keranjang & checkout (6a ☑ 6b ☑ 6c ☑ 6d ☑ kode ditulis; menunggu CI + cek di HP + checkpoint pesanan sungguhan)
- [~] F7 Pesanan, notifikasi, ulasan (kode ditulis; menunggu CI + cek di HP + checkpoint ubah status lewat admin web)
- [~] F8 Notifikasi latar belakang: FCM + WorkManager (kode ditulis; butuh setup Firebase/Vercel/Supabase, lihat 10_FCM_SETUP.md; klien Realtime WebSocket DITUNDA, lihat catatan F8)
- [~] F9 Poles Liquid Glass (bagian 1: tab bar geser; bagian 2: intro goo; bagian 3: efek kaca/blur; bagian 4a: transisi antar tab; sisanya — transisi kategori, animasi lonceng, haptic lain, aksesibilitas — belum)
- [ ] F10 QA kompatibilitas
- [ ] F11 Rilis

## Log
| Tanggal | Fase | Hasil build | Catatan / bug terbuka |
|---|---|---|---|
| 2026-11-30 | F1 | Hijau, APK terpasang di HP | Layar skeleton tampil |
| 2026-11-30 | F2 | Hijau | 73 tes domain |
| 2026-11-30 | F3 | Merah → diperbaiki | `Unclosed comment` di BnbApi.kt:71 (tulisan `/api/*` di dalam KDoc). Sudah diganti `/api/...` |
| 2026-11-30 | F4 | Merah → diperbaiki | `Dp.toPx()` di dalam blok transform `withTransform({...})` (NightLockOverlay.kt:310) tak punya scope Density; nilai dihitung di luar blok. |
| 2026-11-30 | F4 | Menunggu CI | Shell UI: tab bar statis, header, beranda, NightLock overlay, intro sederhana, sheet notifikasi dasar. Layar debug Fase 3 dibuang |

| 2026-11-30 | F5 | Menunggu CI | MenuScreen (cari + chip + grid 2/3/4 kolom), ProductCard (stiker BEST SELLER, cap SOLD OUT, baris rating/terjual), VariantSheet, ProductSheet (ulasan), toast, refresh katalog 30 dtk di MainActivity. Tes baru: MenuRulesTest, VariantPickTest, DateTextTest |

| 2026-11-30 | F6 | Menunggu CI | Tab Keranjang (daftar, qty, hapus, kosong-state), kerangka 0,75 dtk, form Detail Pesanan (nama ≤60, kelas lewat keypad Compose sendiri, pengambilan, catatan ≤200), pembayaran QRIS (gambar + simpan ke galeri + Photo Picker + `ProofImage`) & Cash (pas/kembali + pecahan + input bebas), kirim `POST /api/orders`, sukses → OrderStore → WhatsApp → kosongkan keranjang → layar sukses. **Sesuai instruksi pemilik: tidak ada tes baru & tidak ada build dijalankan di sisi Claude.** |

## Checkpoint F6 (belum dilakukan, tugas pemilik)
1. CI hijau, pasang APK.
2. Satu pesanan **Cash** (uang pas atau kembali) sungguhan → cek tabel `orders` di Supabase.
3. Satu pesanan **QRIS** dengan foto bukti sungguhan → cek `orders` + bukti tersimpan.
4. Uji cepat: keypad kelas (tombol tak valid redup, salah kelas → pesan error sama dengan web), putar layar saat mengisi form, pindah tab saat form terisi, tolak izin penyimpanan (Android 9-), WhatsApp tidak terpasang.
Laporkan hasil ke chat berikutnya sebelum lanjut Fase 7.

## Bug / utang teknis
- F6: state form checkout ada di `AppContainer.checkout` (memori proses): selamat dari pindah tab & rotasi, hilang bila proses dimatikan sistem (foto bukti juga). Keranjang sendiri tetap tersimpan di DataStore.
- F6: meninggalkan tab Keranjang mengembalikan tampilan ke daftar keranjang (isi form tetap), seperti menutup panel di web. Saat sedang mengirim, tampilan tidak direset.
- F6: pengiriman berjalan di `appScope` (bukan scope layar) supaya pindah tab tidak membatalkan permintaan yang sudah dikirim. Struk WhatsApp dibuka oleh `AppRoot` (selalu aktif), jadi tetap terbuka walau pengguna sudah pindah tab.
- F6: 403 dari `/api/orders` = Night Lock → `AppRoot` mengunci layar paksa 60 dtk (`SERVER_LOCK_MS`) karena hitung mundur memakai jam HP. Koreksi jam lewat header `Date` server masih belum diport (utang lama NightLock).
- F6: 413 (bukti > batas server) → bukti dikompres ulang otomatis ke ≤ 900 KB dari foto yang sama (sekali), pengguna menekan PESAN SEKARANG lagi. Bila gagal, pesan server ditampilkan apa adanya.
- F6: tidak ada fallback "gambar QRIS gagal dimuat" seperti web, karena gambar dibundel di `res/drawable-nodpi/qris.webp` (lossless dari `qris.png` web). Ganti file itu bila QRIS toko berubah.
- F6: izin `WRITE_EXTERNAL_STORAGE` hanya sampai API 28 (simpan QRIS ke galeri). Android 10+ memakai MediaStore tanpa izin.
- F6 → F7: notifikasi awal "Menunggu Konfirmasi" kini dibuat `StatusSync.onOrderPlaced` (hanya di dalam app, tanpa notifikasi sistem). Pesanan F6 yang dibuat sebelum F7 tidak mendapat notifikasi awal (sengaja, agar tidak muncul terlambat).
- F6: file baru tanpa tes (sesuai instruksi): `ProofImage`, `QrisSaver`, `domain/Checkout.kt`, `CheckoutState`. Tes untuk `Checkout` (validasi, ringkasan, request) mudah ditambah bila diminta.
- Kotlin mendukung komentar BERSARANG: jangan menulis `/*` (mis. `/api/*`) di dalam komentar `/** ... */`. Tulis `/api/...`.
- Font Poppins belum dibundel (pakai font sistem). Tambahkan file font ke `res/font/` lalu pasang di `Type.kt` (tak bisa diunduh dari sisi Claude tanpa jaringan).
- NightLock memakai jam perangkat. Web mengoreksi dengan header `Date` server; belum diport (jam HP meleset bisa membuka/menutup kunci salah).
- Cara Pesan: gambar lama (tangkapan layar web) SUDAH diganti 6 ilustrasi layar aplikasi (lihat log 2026-12-01 Cara Pesan). Ilustrasi digambar, bukan tangkapan layar asli; ganti file `cara_pesan_1..6.webp` bila ingin screenshot sungguhan (rasio 390:844).
- `Dp.toPx()` hanya bisa di scope Density (DrawScope, `drawBehind`, `with(density)`). Blok transform `withTransform({ ... })` BUKAN scope Density: hitung nilainya di luar.
- Log CI sangat panjang (±74 rb baris) karena D8 di AGP 8.13.0 tidak paham metadata Kotlin 2.3 dan mencetak stack trace per class `kotlinx.serialization`. Hanya peringatan. Hilang bila AGP dinaikkan (tunggu keputusan pemilik, aturan "jangan ubah versi di tengah jalan").
- F5: tambah ke keranjang dari ProductSheet menutup sheet dulu agar toast terlihat (web membiarkan sheet terbuka).
- F5: refresh 30 dtk berjalan selama app terlihat (seperti web), bukan hanya saat tab Menu terbuka.

| 2026-11-30 | F7 | Menunggu CI | `StatusLogic` (port applyStatus, murni) + `StatusSync` (RPC get_orders_status, satu sinkron pada satu waktu, notifikasi dedup, refresh katalog bila ada yang selesai), pemicu: ON_START + tiap 30 dtk (MainActivity, selama app terlihat), koneksi pulih (`ConnectivityWatcher`, registerNetworkCallback API 21+), setelah pesanan dibuat, saat membuka tab Pesanan. Tab Pesanan (`OrdersScreen`: kartu, stepper 4 tahap, status asli bila tahap tak dikenal, tombol Beri/Ubah Penilaian), `ReviewSheet` (bintang wajib, komentar ≤500, muat ulasan per pesanan, pesan error diterjemahkan), `NotifSheet` (waktu relatif, ketuk → tab Pesanan), `SystemNotifier` (channel `order_status`, PendingIntent FLAG_IMMUTABLE → tab Pesanan, tanpa nama/kelas), izin POST_NOTIFICATIONS diminta kontekstual setelah pesanan pertama (menunggu app di depan). **Sesuai instruksi pemilik: tidak ada tes baru & tidak ada build/tes dijalankan di sisi Claude.** |

## Checkpoint F7 (tugas pemilik)
1. CI hijau, pasang APK.
2. Buat satu pesanan → tab Pesanan menampilkan kartu "Menunggu konfirmasi"; lonceng punya badge 1; di Android 13+ dialog izin notifikasi muncul **setelah** kembali dari WhatsApp (hanya sekali).
3. Ubah status pesanan lewat admin web → dalam ≤30 dtk (app terbuka) stepper maju, lonceng bertambah, notifikasi sistem muncul; ketuk notifikasi sistem → app terbuka di tab Pesanan (uji juga saat app benar-benar ditutup).
4. Tandai pesanan Selesai di admin → tombol "Beri Penilaian" muncul; kirim bintang+komentar; buka lagi → tombol jadi "Ubah Penilaian" dan isi lama terisi.
5. Matikan internet lalu nyalakan lagi → status tersinkron tanpa menunggu 30 dtk. Tolak izin notifikasi → app tetap jalan, notifikasi dalam app tetap ada.
Laporkan hasil ke chat berikutnya sebelum lanjut Fase 8.

## Bug / utang teknis F7
- Notifikasi sistem hanya muncul saat app terlihat (polling berhenti di latar). Saat app ditutup/di latar: Fase 8 (WorkManager ≥15 mnt, tanpa FCM, bisa terlambat karena Doze).
- Notifikasi sistem juga muncul saat app sedang di depan (tidak ada deteksi foreground tanpa dependensi tambahan); in-app badge tetap sebagai sumber utama.
- Tidak ada petunjuk "aktifkan notifikasi" bila izin ditolak permanen (belum diminta di spesifikasi).
- Konfigurasi realtime (URL + anon key) disimpan di memori tanpa kedaluwarsa: bila kunci diputar di server, app perlu dibuka ulang (invalidate belum dipicu oleh 401/403).
- `ui/tabs/TabScreens.kt` kini hanya berisi komentar (unzip tidak bisa menghapus file); aman dihapus dari repo.
- Pencocokan produk untuk pesanan lama tanpa `productId` memakai nama produk/cartName (case-insensitive); bila tak cocok, item tak bisa dinilai.
- F7: file baru tanpa tes (sesuai instruksi): `StatusLogic`, `StatusSync`, `ReviewRules`, `OrderView`, `TimeText`, `NotifPermission`. Semuanya murni/mudah dites bila diminta.

| 2026-12-01 | F9 (nav) | Menunggu CI | Tab bar geser mengikuti jari: `TabDrag` (aturan murni + `TabDragTest`) dan `BnbTabBar` (pointerInput Initial pass, kunci 8dp, ikon naik keluar kapsul, indikator melar, komit >20% lebar layar atau flick >20dp & >0,5dp/ms, animasi 340ms, boleh lompat >1 tab, haptic ringan saat ikon berganti). Belum dibuild di sisi Claude. |
| 2026-12-01 | F9 (transisi tab) | Menunggu CI | `AnimatedContent` di `AppRoot`: geser 1/10 lebar + fade searah urutan tab (`NavRules.direction`), 340ms, state tiap tab tetap tersimpan, dimatikan bila animasi sistem = 0. Belum dibuild di sisi Claude. |
| 2026-12-01 | F9 (kaca/blur) | Menunggu CI | Paket baru `ui/glass`: `GlassRules` (murni + `GlassRulesTest`), `GlassBackdrop` (`rememberGlassBackdrop`, `Modifier.glassSource`, `Modifier.glassPanel`, `drawGlassBubble`). Isi halaman (di bawah header) direkam ke satu `GraphicsLayer`; tab bar menggambar salinan terburamkan (sigma 20dp, saturasi 1,7, area blur diperlebar 3 sigma) dari bagian yang tepat di belakangnya, lalu lapisan warna 0,78 -> 0,56, pantulan cahaya 118deg, dan garis tepi dalam. Android 12+ (API 31) = blur sungguhan; Android 6-11 = fallback latar krem 0,96 + garis tepi + pantulan (tanpa `GraphicsLayer`, tanpa biaya tambahan). Gelembung kaca kecil muncul di belakang ikon yang terangkat saat digeser. `BnbTabBar` kini menerima `backdrop`; `AppRoot` memasang `glassSource` di wadah isi. Belum dibuild di sisi Claude. |

## Checkpoint F9 bagian 3 (tugas pemilik)
1. CI hijau (termasuk `GlassRulesTest`), pasang APK.
2. HP Android 12+: geser daftar menu pelan-pelan; kartu produk di belakang tab bar harus tampak buram (bukan tajam) dan ikut bergerak mulus tanpa patah. Cek juga saat pindah tab (animasi geser) dan saat daftar kosong.
3. HP Android 6-11 (atau emulator API 23/29): tab bar tampak krem hampir pekat dengan garis tepi; isi di belakang hampir tak terlihat, tidak ada crash.
4. Geser tab bar dengan jari: gelembung kaca muncul di belakang ikon yang naik, hilang saat jari diangkat.
5. Putar layar & tab bar di tablet/lipat (lebar maks 480dp di tengah): blur tetap pas di belakang bar, tidak bergeser.
Laporkan: apakah blur terlihat benar, apakah ada kedipan saat pertama kali tampil, dan rasa gerak dibanding PWA.

## Bug / utang teknis F9 (kaca)
- Radial-gradient elips "pantulan cahaya" di web (`radial-gradient(120% 80% at 12% -30%)`) tidak diport (Compose hanya punya radial bulat); yang diport pantulan linear 118deg + sorot garis tepi atas.
- Tetesan air dekoratif (`.tabbar__drop`) belum diport.
- Blur memakai `GraphicsLayer` + `RenderEffect` (API 31+). Kalau perangkat Android 12+ tertentu menampilkan blur salah posisi, kembalikan dengan membuat `GlassRules.supportsBlur` selalu false (fallback otomatis).
- Satu frame pertama bisa tanpa blur (posisi panel baru diketahui setelah tata letak pertama); tertutup oleh intro saat app dibuka.
- Hanya tab bar yang berkaca (sama dengan web: hanya `.tabbar` memakai backdrop-filter). ModalBottomSheet berada di jendela terpisah sehingga tidak bisa memburamkan isi di belakangnya.

| 2026-12-01 | F9 (splash) | Menunggu CI | Laporan: ada "kotak" sebelum splash saat app dibuka. Dugaan: ikon splash `splash_empty` berupa `<shape>` 1dp ditolak Android 12+ lalu ikon peluncur tampil di kotak. Diganti vektor 108dp transparan + `windowSplashScreenIconBackgroundColor` = krem. Belum dibuild; bila kotak masih ada, kirim tangkapan layar + versi Android. |
| 2026-12-01 | F9 (splash 2) | Menunggu CI | Permintaan: hilangkan kotak. Ditambah `values-v31/themes.xml`: atribut platform splash (latar, ikon kosong, latar ikon, branding) diisi langsung, semuanya krem/transparan. Splash sistem Android 12+ tidak bisa dimatikan total, tapi kini polos krem. |
| 2026-12-01 | F9 (splash 3) | Merah → diperbaiki | `processReleaseResources` gagal: `values-v31/values-v31.xml:9` "failed linking references" (atribut `android:windowSplash...` yang saya tulis langsung tidak terpetakan benar). `values-v31/themes.xml` DIHAPUS. Pengaturan splash cukup lewat atribut pustaka core-splashscreen di `values/themes.xml` (latar, ikon kosong, latar ikon krem); pustaka memetakannya ke atribut platform sendiri. |

| 2026-12-01 | F9 (kaca) | Merah → diperbaiki | `GlassBackdrop.kt`: kurang import `Offset.isSpecified` (geometry) dan `drawOutline` (drawscope). `BnbTabBar.kt`: `tween(ANIM_MS, SettleEasing)` salah urutan (parameter ke-2 = delay) -> `easing = SettleEasing` (bug lama dari bagian tab bar geser). |
| 2026-12-01 | F9 (kaca) | Merah → diperbaiki | `drawOutline` ternyata tidak tersedia untuk dipakai dari luar pustaka Compose (import-nya pun tak ada). Diganti helper `drawOutlinePath` (gambar lewat `Path` dari Outline). |
| 2026-12-01 | F9 (tab bar) | Menunggu CI | Dari tangkapan layar: ikon terangkat terpotong di tepi atas kapsul. Penyebab: `Modifier.shadow` memotong isi sesuai bentuk secara bawaan -> `clip = false`. Ditambah: ikon juga terangkat (naik, membesar, gelembung kaca) saat tab hanya DITEKAN/DITAHAN tanpa geser (`pressedIndex`, dilepas saat jari diangkat atau saat geser terkunci). Ketukan biasa tetap pindah tab. |

| 2026-12-01 | F9 (skeleton) | Menunggu CI | Semua keadaan memuat diganti skeleton: file baru `ui/components/Skeleton.kt` (`Skel` dipindah dari CartComponents, + `SkelCircle`, `ProductCardSkeleton`, `MenuGridSkeleton`, `HomeSectionsSkeleton`, `CartSkeleton`, `ReviewsSkeleton`). Dipasang di: tab Menu & Beranda (katalog dimuat), Keranjang (katalog belum ada), ulasan di ProductSheet & ReviewSheet. Skeleton Checkout lama tetap. Denyut dimatikan bila animasi sistem mati. `LoadingState` (spinner) tak dipakai lagi tapi dibiarkan. Spinner kecil di tombol geser pesan (SlideToOrder) sengaja dipertahankan (indikator aksi, bukan loading halaman). Belum dibuild di sisi Claude. |

| 2026-12-01 | F9 (transisi tab 2) | Menunggu CI | Laporan: bagian atas (di bawah header) berkedip saat Beranda -> Menu. Penyebab (dari video): pita olive `HeaderBridge` ada DI DALAM isi halaman, jadi ikut digeser 1/10 lebar dan dipudarkan oleh `AnimatedContent`; saat dua halaman sama-sama setengah transparan, ujung bundar pita tampak pucat/bergeser sementara header tetap diam. Perbaikan di `AppRoot`: geser horizontal DIHAPUS; halaman lama tetap utuh (`fadeOut` ke alpha 0,999 selama 340 ms (menahan halaman lama; API KeepUntilTransitionsFinished tak dipakai karena mungkin butuh opt-in)), halaman baru memudar masuk di atasnya (`fadeIn` ±227 ms) dengan latar Cream tak tembus, jadi pita olive tidak pernah transparan. Mode animasi sistem mati tetap tanpa animasi. `NavRules.direction` tak dipakai lagi di sini (tes tetap hijau). Belum dibuild di sisi Claude. Bila ingin geser kembali, pita olive perlu dipindah keluar dari isi halaman (diam di AppRoot). |

| 2026-12-01 | F9 (tab bar) | Merah → diperbaiki | `BnbTabBar.kt:467/470` "Unresolved reference 'animateFloat'" (bukan dari skeleton/transisi; sisa busur cahaya tombol tengah). Ditambah `import androidx.compose.animation.core.animateFloat`. |

| 2026-12-01 | F9 (checkout rapi) | Menunggu CI | (1) Baris konfirmasi geser: Kembali & Batal kini sama lebar (`weight(1f)`) mengapit centang dengan jarak 12 dp, sehingga centang tepat di tengah (sebelumnya SpaceBetween dengan lebar pil berbeda → centang bergeser ke kanan). (2) Pasangan `SegOption` (Uang Pas/Uang Kembali, QRIS/Cash, Ambil/Antar) sama tinggi lewat `IntrinsicSize.Min` + `fillMaxHeight()` (sebelumnya "Uang Kembali" membungkus 2 baris → kotaknya lebih tinggi). (3) Ikon Uang Pas diganti `BnbIcons.Cash` (sama seperti tombol Cash); `BnbIcons.Equal` tak dipakai lagi. Belum dibuild di sisi Claude. |

| 2026-12-01 | F9 (layar sukses) | Menunggu CI | "Pesanan Dikirim": tombol terbawah ("Kembali ke Menu") tertutup tab bar karena langkah SUCCESS tak punya footer/ruang bawah. `SuccessView` kini menerima `bottomSpace` (dari `CartScreen`) dan menambah `Spacer(bottomSpace + 16 dp)` di ujung isi yang sudah bisa di-scroll. Belum dibuild di sisi Claude. |

| 2026-12-01 | F9 (tab bar) | Menunggu CI | Indikator tab aktif dikembalikan ke gaya kaca bening (sesuai tangkapan layar versi sebelumnya): pil translusen (dasar olive 16% + sorot putih atas→bawah), garis tepi gradasi putih→olive, bayangan tipis; ikon & label tab aktif kini hijau tua (`OliveDeep`) bukan putih (sebelumnya pil olive pekat). Gelembung saat ikon terangkat & tombol tengah Keranjang tak berubah. Belum dibuild di sisi Claude. |

| 2026-12-01 | F9 (geser pesan) | Menunggu CI | Kotak terang bertepi lurus di belakang bulatan pada posisi awal = "isian terang" jalur geser (lebar = offset + knob) yang selalu digambar. Kini ujungnya bulat (`clip(CircleShape)`) dan alpha-nya 0 di posisi awal, penuh setelah ±17% geseran. Belum dibuild di sisi Claude. |

| 2026-12-01 | F9 (tab bar) | Menunggu CI | Tombol "Lihat Menu" (footer keranjang kosong) bentrok dengan tombol Keranjang yang menonjol di tab bar. Penyebab: `TabBarSpace` = 88 dp hanya setinggi bar + 24, padahal puncak tombol tengah ada di 64 + 28 (menonjol) + 12 (jarak bawah bar di AppRoot) = 104 dp dari bawah. Kini `TabBarSpace` = `DockHeight + Protrude + 12 + 8` = 112 dp; berlaku untuk semua layar yang memakai `bottomSpace` (footer & akhir isi scroll). Toast di AppRoot (`TabBarSpace + 32`) ikut naik 24 dp. Belum dibuild di sisi Claude. |

| 2026-12-01 | F9 (tab bar) | Menunggu CI | Tombol tengah Keranjang diturunkan 10 dp (`Protrude` 28 → 18 dp): masih ada ruang lega antara tombol dan label di dalam bar (±17 dp → ±7 dp). `TabBarSpace` otomatis jadi 102 dp (64 + 18 + 12 + 8), jadi footer/isi scroll ikut turun dan tetap tidak bentrok dengan tombol. Belum dibuild di sisi Claude. |

| 2026-12-01 | F8 | Menunggu CI | **FCM + WorkManager.** Android: paket `push/` (`PushConfig` Firebase manual dari BuildConfig tanpa google-services.json, `PushRegistrar` daftar token + id pesanan aktif ke `/api/push-subscribe` hanya bila berubah, `BnbMessagingService` menerima pesan data, `PushPayload`/`PushLogic` murni (pesan lebih lama/sama tidak memundurkan tahap, anti-duplikat per pesanan+tahap lewat `StatusLogic.apply`), `PushHandler` simpan + notifikasi sistem tanpa jaringan, `BackgroundSync`/`StatusWorker` WorkManager periodik 15 mnt, hanya selama ada pesanan aktif). `AppContainer.refreshBackground()` dipanggil di `BnbApp`, tiap ON_START, dan setelah pesanan dibuat. Dependensi baru: `firebase-bom 33.16.0` + `firebase-messaging`, `work-runtime-ktx 2.10.0`. Secret CI baru (opsional): `FIREBASE_API_KEY/APP_ID/PROJECT_ID/SENDER_ID`; kosong = FCM nonaktif, build tetap hijau. Backend (zip web terpisah): `api/push-subscribe.js`, `api/push-send.js` (FCM HTTP v1, JWT service account via crypto bawaan), `07_FCM_PUSH.sql`. Belum dibuild di sisi Claude; logika JS diuji dengan stub (tanpa jaringan). |

## Keputusan F8
- Klien Realtime WebSocket (langkah 1-3 rencana F8) **ditunda/dibatalkan**: pesan FCM sudah memberi pembaruan hampir instan saat app terbuka maupun tertutup, jadi Realtime hanya menambah kode Phoenix sendiri tanpa manfaat baru. Polling 30 dtk saat app terlihat tetap ada sebagai pembanding.
- Push berupa pesan DATA prioritas tinggi (bukan pesan "notification") agar app yang menyusun notifikasi: teks dari `StageRules`, anti-duplikat, dan masuk ke daftar notifikasi dalam app.
- Pemicu push: Supabase Database Webhook pada UPDATE `orders` -> `/api/push-send` (sesuai `PUSH_NOTIFICATION_DESIGN.md`), dengan header rahasia `x-webhook-secret`.

## Checkpoint F8 (tugas pemilik)
1. Ikuti `10_FCM_SETUP.md` (Firebase, 4 secret GitHub, env Vercel, SQL, Webhook, upload dua zip).
2. CI hijau dan ringkasan menulis "FCM: aktif". Bila `Could not resolve com.google.firebase:firebase-bom:33.16.0` atau `androidx.work`, kirim log: versi perlu disesuaikan.
3. Buat pesanan -> `select count(*) from fcm_tokens` >= 1.
4. Swipe app dari recent apps (bukan Force stop), ubah status di admin -> notifikasi muncul dalam hitungan detik; ketuk -> tab Pesanan.
5. Matikan FCM sengaja (mis. hapus secret, build ulang) -> app normal; notifikasi latar hanya lewat WorkManager (telat >= 15 mnt).
6. Selesaikan pesanan -> tidak ada lagi pekerjaan WorkManager `status_poll`.

## Bug / utang teknis F8
- Tidak ada tes baru (sesuai instruksi pemilik); `PushPayload.parse` dan `PushLogic.plan` murni dan mudah dites bila diminta.
- Versi `firebase-bom 33.16.0` dan `work-runtime-ktx 2.10.0` dipilih dari ingatan (tidak ada jaringan di sisi Claude): bila CI gagal resolve, ganti di `gradle/libs.versions.toml`.
- Pesan push tidak memuat nama; `StatusLogic.notifFor` mengisi `name` dari pesanan lokal.
- Katalog tidak di-refresh saat push "Selesai" (hanya saat app dibuka); sinkron resmi lewat `StatusSync` tetap berjalan di foreground dan lewat `StatusWorker`.
- Force stop menghentikan FCM dan WorkManager sampai app dibuka (aturan Android).
- Tidak ada layar "aktifkan notifikasi" bila izin ditolak permanen (utang F7 yang sama).

| 2026-12-01 | F8 (izin notif) | Menunggu CI | Permintaan: izin notifikasi (Android 13+) kini diminta saat app dibuka (`MainActivity`, tiap RESUMED, tapi `NotifPermission.shouldAsk` membatasi: hanya bila belum diizinkan dan belum pernah ditanya). Permintaan setelah pesanan pertama dipertahankan sebagai cadangan. Bila ditolak, tidak ditanya lagi (aturan Android: dua kali tolak = permanen). |

## Notif berhasil dari atas + tombol ✓ (+ perbaikan build: hapus import animation.using, tambah import layout.ime)
- `ui/components/Toast.kt`: toast kapsul gelap di bawah diganti spanduk putih bergaya notifikasi Android, turun dari atas (di bawah status bar). Ikon centang olive (peringatan: tanda seru oranye), judul tebal + nama menu. Ketuk atau geser ke atas untuk menutup. Pesan "<menu> ditambahkan ✓" otomatis jadi judul "Berhasil ditambahkan" + nama menu.
- `ui/menu/ProductCard.kt`: `AddedFlash` + `LocalAddedFlash`. Setelah berhasil menambah dari lembar detail, tombol + di kartu produk itu berubah jadi ✓ (olive) ±1,5 dtk lalu kembali ke + (oranye). Dipasang di `HomeScreen` dan `MenuScreen`.
- build.gradle.kts: lint disable InvalidFragmentVersionForActivityResult (false positive, MainActivity = ComponentActivity)

| 2026-12-01 | Cara Pesan | Menunggu CI | `HowToCarousel`: 4 langkah (gambar web lama) diganti 6 langkah sesuai alur aplikasi: Pilih Menu, Cek Keranjang, Isi Data Pesanan, Pilih Pembayaran, Geser untuk Memesan, Pantau Pesanan. Gambar baru `cara_pesan_1..6.webp` (600x1299, ilustrasi layar aplikasi dengan sorotan oranye pada elemen kunci). Hanya `HowToCarousel.kt` + aset yang berubah. Belum dibuild di sisi Claude. |

| 2026-12-01 | Cara Pesan v2 | Menunggu CI | Ilustrasi buatan diganti 4 screenshot asli aplikasi (`cara_pesan_1..4.webp`: beranda, keranjang, form checkout, QRIS). Status bar dipotong, nama pada form diganti "Budi". Langkah jadi 4 lagi; `cara_pesan_5/6.webp` dihapus. |

| 2026-12-01 | Ulasan dari notifikasi | Menunggu CI | Notifikasi tahap "Pesanan Selesai" kini punya 5 bintang yang bisa diketuk langsung (tampilan ringkas + diperluas, `notif_rating_small/big.xml`). Ketuk bintang -> `ReviewActionReceiver` -> `NotifReviewer.submit` mengirim ulasan ke `api/reviews` untuk SEMUA produk di pesanan itu (kirim ulang = ubah, jadi ganti bintang aman), notifikasi yang sama diperbarui ("Terima kasih! Kamu memberi N bintang"). Setelah bintang terkirim muncul tombol "Tambah komentar" (balasan inline, `RemoteInput`); komentar ikut terkirim ke semua produk. Android 6 (API 23) tak punya balasan inline: tombol membuka tab Pesanan. Tahap lain tetap notifikasi biasa. Tes: `RatingTextTest`. Belum dibuild/diuji di perangkat di sisi Claude. |

| 2026-12-02 | Profil: Tim Pengembang | Menunggu CI | Kartu baru `ui/tabs/DeveloperCard.kt` di bawah tombol Sosial Media (tab Profil): judul "Tim Pengembang"; Website: Anra (X-E4), Aplikasi Android: Aziz (X-E7), Desain: Anra & Aziz (avatar inisial, kelas di bawah nama); tombol "Lapor Bug / Kasih Masukan" membuka WhatsApp admin (`StoreConfig.WHATSAPP_NUMBER`) dengan teks berisi versi app + merek/model HP + versi Android; ucapan terima kasih (guru, pemilik BnB Cemilan, tester); "Versi v1.0.0 (build N)" (N = versionCode dari CI); "© 2026 BnB Cemilan". Label versi diambil otomatis dari `versionName` di `app/build.gradle.kts` (sekarang 1.0.0). Belum dibuild di sisi Claude. |

| 2026-12-02 | Kartu produk | Menunggu CI | Baris "No Rating \| 0 terjual" (`MetaRow` di `ProductCard.kt`) pecah jadi 2 baris di kartu sempit / font HP besar. Kini `maxLines = 1`, `softWrap = false`, pemisah dirapatkan ("  \|  " -> " \| "), dan bila masih tak muat ukuran huruf dikecilkan bertahap (x0,92 lewat `onTextLayout`) sampai muat, minimal 9 sp; di bawah itu dipotong "...". Belum dibuild di sisi Claude. |

| 2026-12-02 | Profil: Tim Pengembang v2 | Menunggu CI | Kartu tidak lagi langsung di Profil. Kini tombol keempat "Tim Pengembang" (ikon "</>" `BnbIcons.Code`, warna gelap, subjudul "Anra & Aziz") di bawah Sosial Media, sama gaya dengan 3 tombol info lain; ketuk -> halaman penuh `InfoPageScreen` (`HomePanel.TIM`) berisi `DeveloperCard` (judul kartu "Dibuat oleh"). Belum dibuild di sisi Claude. |

## Redesign halaman Tim Pengembang
- `ui/tabs/DeveloperCard.kt`: sekarang berisi `DeveloperPage` (header ilustrasi, kartu pengembang, tombol Lapor Bug, Terima Kasih, footer). Aksi Lapor Bug (WhatsApp admin + versi/HP) dan data pengembang tidak berubah.
- `ui/tabs/DeveloperArt.kt`: ilustrasi Fuji/torii/pagoda/awan/bukit dengan Canvas (tanpa aset/dependency baru) + `DevPalette` (palet lokal halaman ini).
- `ui/icons/BnbIcons.kt`: tambah Bug, Palette, People, Info, Android, Sparkle.
- `InfoPageScreen` mengarahkan panel TIM ke `DeveloperPage`; `AppRoot` tidak menambah padding status bar untuk panel TIM (ilustrasi sampai ke atas layar). Halaman info lain tidak berubah.

## Halaman "Perbarui versi" (cek update)
- `data/update/UpdateChecker.kt`: membaca GitHub Releases repo (`BuildConfig.GITHUB_REPO`, otomatis dari `GITHUB_REPOSITORY` di Actions), mencari release dengan nomor build ("versionCode: N" / "(run #N)") lebih besar dari `BuildConfig.VERSION_CODE`. Gagal apa pun = tidak ada update (diam). Tes: `UpdateCheckerTest`.
- `ui/update/UpdateScreen.kt`: halaman penuh (panah kembali, ilustrasi, "Update sekarang" = buka unduhan APK, "Nanti aja" = tutup). Muncul sekali per proses setelah intro, lewat `AppRoot`.
- Workflow: catatan release kini memuat "versionCode: N". Repo harus publik agar API GitHub bisa dibaca tanpa token.

| 2026-12-05 | Selaras web v20 | Menunggu CI | **Port perubahan frontend web v20 ke Android** (backend v19 sudah ada di zip web). (1) Anti-duplikat: `OrderRequest.orderId` -> `order_id` di body (dihilangkan bila null); `CheckoutState` menyimpan `PendingOrder` (id + isi pesanan tanpa id) lewat `Checkout.pendingFor`: id sama dipakai lagi saat isi pesanan sama, id baru bila isi berubah, dibuang setelah sukses. Jawaban server `200 replayed:true` diterima seperti 201. (2) Galat: koneksi putus/waktu habis menampilkan "Koneksi terputus. Geser untuk memesan lagi; pesananmu tidak akan tercatat dua kali."; 429 (`RATE_LIMITED`) tampil 6,5 dtk, galat lain 4,5 dtk. (3) Item keranjang habis: `CartStore.sanitize` kini mengembalikan jumlah baris dibuang; `CatalogRepo.cartDropped` (CONFLATED) memicu satu toast di `AppRoot`: "Beberapa menu sudah tidak tersedia dan dihapus dari keranjang." (4) Refund QRIS: `StoredOrder.payment` ("QRIS"/"Cash", null untuk pesanan lama) diisi saat pesanan dibuat; kartu pesanan berstatus Dibatalkan + QRIS menampilkan "Sudah membayar via QRIS? Hubungi penjual untuk pengembalian dana." (`StageRules.refundNote`). Tes: `CheckoutResilienceTest` (baru), `OrderRequestJsonTest` (+order_id). Dokumen 05 diperbarui. Belum dibuild/diuji di perangkat di sisi Claude. |

## Catatan selaras web v20
- Tombol "Batalkan Pesanan" dibuat setelahnya (lihat entri "Tombol Batalkan Pesanan").
- **Tidak perlu:** render ulang parsial katalog (Compose sudah hanya menggambar ulang yang berubah) dan `.card__sold-wrap` (baris "terjual" sudah diperbaiki di entri 2026-12-02).
- `KELAS_RESMI` di server harus sama dengan `Kelas.kt` di app; ubah di kedua tempat bila kelas berubah.

| 2026-12-05 | Tombol Batalkan Pesanan | Menunggu CI | Port fitur batal web v18+. `Stage.CANCELLED` (paling akhir di enum agar push terlambat tak menghidupkan lagi), `stageOf` mengenali "batal|cancel", label/teks "Dibatalkan", tidak lagi dipantau (`isActive`). `SupabaseRest.cancelOrder` memanggil RPC `cancel_order` (hasil "ok/expired/final/processed/notfound"); `StatusSync.cancel` memperbarui pesanan lokal tanpa notifikasi, atau sinkron status terbaru bila ditolak. Kartu pesanan: tombol merah "Batalkan Pesanan" hanya saat Menunggu konfirmasi & umur < 3 jam (`StageRules.canCancel`, disegarkan tiap menit), dialog konfirmasi, chip "Dibatalkan", toast refund QRIS. Prasyarat server: `08_CANCEL_ORDER.sql` dan `09_BACKEND_HARDENING.sql` sudah dijalankan. Tes: `CheckoutResilienceTest` (+4), `StageTest` disesuaikan. Belum dibuild/diuji di perangkat di sisi Claude. |

| 2026-12-05 | Foto Tim Pengembang | Menunggu CI | Halaman Tim Pengembang: avatar inisial diganti foto bulat (`res/drawable-nodpi/dev_anra.webp`, `dev_aziz.webp`, 320 px, dipotong persegi di wajah), diperbesar 52 -> 72 dp; lencana ikon Website/Android/Desain diperbesar 26 -> 32 dp dan dipindah ke tengah-bawah foto. Kartu "Desain" memakai dua foto bertumpuk dengan satu lencana di tengah-bawah. Untuk mengganti foto: timpa file webp dengan nama sama (persegi). |

## Selaras web v26 (dari v20)
Perubahan web v21-v26 yang berlaku untuk Android hanya **riwayat notifikasi server (v25)**. Sisanya tidak perlu: intro maskot v21/v24 (Android punya `GooIntro` sendiri), `sw.js`/PWA v22-v23, dan pendaftaran push website v26 (`push-register.js`, env `FIREBASE_WEB_*`; app Android sudah mendaftarkan token FCM sendiri lewat `PushRegistrar`).

| 2026-12-05 | Selaras web v26 | Menunggu CI | **Riwayat notifikasi server (v25).** (1) `BnbApi.getNotifications` + `Parsers.inbox` untuk `GET /api/notifications?orders=<maks 20 id>` (pengumuman 30 hari + status pesanan). (2) `InboxLogic`/`InboxSync` (`data/repo/InboxSync.kt`): dipetakan ke `StoredNotif` (id `bc:<uuid>` untuk pengumuman, `<orderId>:<TAHAP>` untuk status, nama dari pesanan lokal), digabung lewat `NotifRules.mergeInbox` (anti-duplikat, yang lebih lama dari `since` = riwayat sudah dibaca, tidak memuat ulang yang terpangkas, id yang dihapus pengguna dicatat `notif_dismissed_ids` agar tidak muncul lagi). (3) Pemicu: app terlihat, tiap 60 dtk (`StoreConfig.INBOX_POLL_MS`), koneksi pulih, lonceng ditekan; notifikasi baru saat app terbuka memunculkan toast judulnya. (4) `StoredNotif` + `kind`, `orderId`/`stage` boleh kosong (`isAnnouncement`); `MAX_NOTIFS` 50 -> 100. (5) Push broadcast: `BroadcastPayload` + `PushHandler.handleBroadcast` (app di depan); saat di latar sistem menampilkan pesan dan `InboxSync` mengambilnya. Channel baru "Pengumuman" (`announcements`) jadi default channel FCM di manifest. (6) `NotifSheet`: ketuk pengumuman hanya menandai dibaca (tidak pindah ke Pesanan), label kecil "Pengumuman"/"Info"/"nama · #ID", teks kosong diperbarui. Tes: `InboxTest` (baru), `StoreRulesTest` (batas 100). **Prasyarat server:** jalankan `10_NOTIFICATION_INBOX.sql` dan deploy zip web v26. Belum dibuild/diuji di perangkat di sisi Claude (tanpa jaringan untuk Gradle).


| 2026-12-05 | Dialog bertema | Menunggu CI | Dialog "Batalkan pesanan?" dan "Kosongkan keranjang?" tidak lagi memakai AlertDialog bawaan Material (tombol bertumpuk rata kanan dengan lebar berbeda). Komponen baru `ui/components/BnbDialog.kt` (`BnbDialog`, `BnbDialogText`, `BnbOutlineButton`): kartu krem membulat 28 dp + bingkai, ikon bundar, judul tengah, dua tombol selebar kartu (aksi utama terisi, aksi aman berbingkai olive). Belum dibuild di sisi Claude. |

| 2026-12-05 | Selaras web v27 | Menunggu CI | Satu-satunya perubahan web v27 (`live.js`, `liquid.css`, `sw.js` v1.24.0): tombol hijau WhatsApp "Chat Admin (Refund)" di bawah catatan refund pada pesanan QRIS yang dibatalkan. Android: `StageRules.refundMessage(id, total)` (teks sama dengan web: id pesanan, total, "QRIS (pesanan dibatalkan)") + `RefundWhatsAppButton` di `OrdersScreen.kt` (warna #1EA952, ikon WhatsApp, membuka `wa.me/<StoreConfig.WHATSAPP_NUMBER>`; gagal buka = toast). Tes: `CheckoutResilienceTest` (+1). `sw.js` tidak relevan. Belum dibuild di sisi Claude. |

| 2026-12-06 | Selaras web v28 | Menunggu CI | **Progres Refund QRIS di halaman Pesanan.** Prasyarat server: jalankan `11_REFUND_PROGRESS.sql` (lalu ulang `06_BEST_SELLER.sql`). (1) `get_orders_status` kini mengirim `refund_state`; `OrderStatusRow.refund` (null = tidak dikirim, `"none"` = tidak ada refund, `"Perlu Refund"`, `"Sudah Direfund"`) dan `StoredOrder.refund` menyimpannya (`StatusLogic.apply` mempertahankan nilai lama bila server tidak mengirim). (2) Kartu pesanan QRIS yang dibatalkan memakai stepper `Pesanan -> Dibatalkan -> Refund -> Selesai` (`OrderView.REFUND_STEPS`): langkah Refund aktif (oranye) sampai admin menandai sudah direfund, lalu semua langkah bercentang. Warna stepper, catatan, dan tombol mengikuti tema app (Olive/Orange). (3) Tombol "Chat Admin (Refund)" hilang otomatis dan diganti keterangan "Refund selesai. Dana pesanan ini sudah dikembalikan oleh penjual." (4) `OrderRules.watched`: sinkron juga memantau pesanan QRIS dibatalkan yang refund-nya belum selesai, maks. 30 hari (`StageRules.awaitingRefund`); setelah pembatalan QRIS, `StatusSync.cancel` langsung sinkron untuk membaca status refund. Android memakai polling/FCM (tanpa kanal Realtime), jadi perubahan masuk lewat sinkron berkala. Pesanan tunai atau QRIS dengan refund `none` tampil seperti sebelumnya. Tes: `RefundProgressTest` (baru). Belum dibuild di sisi Claude. |

| 2026-12-06 | Push FCM refund selesai | Menunggu CI | **Notifikasi "Refund Selesai".** Server (`api/push-send.js` di zip web, deploy ulang): saat `orders.refund_status` menjadi "Sudah Direfund" webhook UPDATE yang sudah ada mengirim push `stage=REFUNDED` (+ baris kotak masuk `app_notifications`, satu per pesanan; kiriman ulang tidak mengirim push kedua). Android: `PushPayload.parse` mengenali `REFUNDED` (`refunded=true`), `PushLogic.plan` hanya memperbarui `StoredOrder.refund` + satu notifikasi (`<id>:REFUNDED`) tanpa mengubah tahap; `StatusLogic.apply` membuat notifikasi yang sama bila sinkron/polling yang lebih dulu mendeteksinya (id sama dengan push dan kotak masuk server, jadi tidak dobel). `PushRegistrar` dan `BackgroundSync`/`StatusWorker` kini memakai `OrderRules.watched`, sehingga pesanan QRIS dibatalkan yang refund-nya belum selesai tetap terdaftar di `fcm_tokens` dan dipantau (maks. 30 hari). Tes: `RefundProgressTest` (+2). Belum dibuild di sisi Claude. |

| 2026-12-06 | Notifikasi: batal oleh penjual, pembayaran ditolak, pengingat menilai | Menunggu CI | **Server** (zip web v28.2): `push-send.js` kini mengirim push `CANCELLED` (hanya bila `orders.cancelled_by` ada dan bukan `customer`; `12_CANCELLED_BY.sql` mengisi `customer` di `cancel_order()`), `PAYMENT_REJECTED` (`payment_status` Ditolak), dan `REFUNDED`; ketiganya "sekali per pesanan" dijaga baris kotak masuk (`return=representation`: tidak ada baris baru = tidak dipush). **Android:** `PushPayload` mengenali `CANCELLED` (tahap biasa) dan `PAYMENT_REJECTED` (`paymentRejected`, hanya notifikasi `<id>:PAYMENT_REJECTED`); teks batal QRIS menambah arahan refund (`StageRules.copyFor(..., payment)`). **Pengingat menilai (lokal, tanpa server):** `StoredOrder.completedAt` diisi saat pesanan menjadi Selesai; `RatingReminder.scheduleAll` menjadwalkan WorkManager sekali-jalan 24 jam setelahnya (dipanggil dari sinkron, push, dan saat app dibuka); `RateReminderWorker` mengecek `GET /api/reviews?order_id=` — bila belum dinilai membuat satu notifikasi "Bagaimana pesananmu?" (`<id>:RATE_REMINDER`) lalu menandai `rateReminded` sehingga **tidak diulang** walau tetap belum dinilai. Terlambat > 3 hari = dilewati; pesanan lama tanpa `completedAt` tidak diingatkan. Tes: `ExtraNotifTest` (baru). Belum dibuild di sisi Claude. |
