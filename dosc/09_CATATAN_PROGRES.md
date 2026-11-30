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
- [ ] F8 Realtime & latar belakang
- [~] F9 Poles Liquid Glass (bagian 1: tab bar geser; bagian 4a: transisi antar tab; sisanya — intro goo, blur, transisi kategori, haptic lain, aksesibilitas — belum)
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
- Tab bar belum blur sungguhan & belum bisa digeser (Fase 9). Intro goo juga Fase 9.
- Teks "Cara Pesan" memakai tangkapan layar versi web (gambar lama); ganti dengan tangkapan layar aplikasi bila sudah mau.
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
