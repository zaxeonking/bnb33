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
- [ ] F7 Pesanan, notifikasi, ulasan
- [ ] F8 Realtime & latar belakang
- [ ] F9 Poles Liquid Glass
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
- F6: notifikasi awal "Menunggu Konfirmasi" yang di web dibuat saat `addOrder` BELUM dibuat; ikut Fase 7 bersama sheet notifikasi, `StatusSync`, dan tab Pesanan.
- F6: file baru tanpa tes (sesuai instruksi): `ProofImage`, `QrisSaver`, `domain/Checkout.kt`, `CheckoutState`. Tes untuk `Checkout` (validasi, ringkasan, request) mudah ditambah bila diminta.
- Kotlin mendukung komentar BERSARANG: jangan menulis `/*` (mis. `/api/*`) di dalam komentar `/** ... */`. Tulis `/api/...`.
- Font Poppins belum dibundel (pakai font sistem). Tambahkan file font ke `res/font/` lalu pasang di `Type.kt` (tak bisa diunduh dari sisi Claude tanpa jaringan).
- NightLock memakai jam perangkat. Web mengoreksi dengan header `Date` server; belum diport (jam HP meleset bisa membuka/menutup kunci salah).
- Tab bar belum blur sungguhan & belum bisa digeser (Fase 9). Intro goo juga Fase 9.
- Sheet notifikasi masih dasar: belum ada waktu relatif & ketuk-untuk-buka-pesanan (Fase 7).
- Teks "Cara Pesan" memakai tangkapan layar versi web (gambar lama); ganti dengan tangkapan layar aplikasi bila sudah mau.
- `Dp.toPx()` hanya bisa di scope Density (DrawScope, `drawBehind`, `with(density)`). Blok transform `withTransform({ ... })` BUKAN scope Density: hitung nilainya di luar.
- Log CI sangat panjang (±74 rb baris) karena D8 di AGP 8.13.0 tidak paham metadata Kotlin 2.3 dan mencetak stack trace per class `kotlinx.serialization`. Hanya peringatan. Hilang bila AGP dinaikkan (tunggu keputusan pemilik, aturan "jangan ubah versi di tengah jalan").
- F5: tambah ke keranjang dari ProductSheet menutup sheet dulu agar toast terlihat (web membiarkan sheet terbuka).
- F5: refresh 30 dtk berjalan selama app terlihat (seperti web), bukan hanya saat tab Menu terbuka.
