# 08 — Risiko & Pertanyaan

## Pertanyaan yang harus dijawab sebelum Fase 1
1. **Domain Vercel produksi** (mis. `https://xxx.vercel.app` atau domain sendiri)? → jadi `API_BASE_URL`. *(Tidak ada di zip.)*
2. **applicationId** dan nama app di launcher? *(usul: `id.bnbcemilan.app`, nama "BnB Cemilan")*. applicationId tidak bisa diganti setelah rilis.
3. **Satu repo atau repo baru** untuk Android? *(usul: repo baru, lihat `07`)*.
4. **Distribusi:** hanya APK dibagikan langsung, atau Google Play? *(menentukan Fase 11)*.
5. Apakah **semua SQL** (`SUPABASE_SETUP`, `01`–`06`) sudah dijalankan di Supabase produksi, termasuk `02_PAYMENT_LOCKDOWN` dan **Realtime → Allow public access** aktif, dan env `SUPABASE_SERVICE_ROLE_KEY` terisi di Vercel (wajib untuk QRIS)?
6. **QRIS**: gambar `qris.png` dibundel di app (ganti QRIS = rilis app baru), atau diambil dari web? *(usul v1: bundel; v2: ambil dari server)*.
7. Perangkat uji lu: merek & versi Android (terutama adakah HP Android 6/7)?
8. **Push saat app ditutup**: cukup WorkManager (tertunda ≥15 mnt) untuk v1, atau mau FCM nanti?
9. Tema gelap: tidak ada di web — **tidak dibuat** di v1 (setuju?).
10. Tautan sosial media & nomor WhatsApp yang ada di web masih berlaku?

## Risiko
| # | Risiko | Dampak | Mitigasi |
|---|---|---|---|
| R1 | Gue tidak bisa compile; error baru terlihat di CI | Siklus perbaikan | Fase kecil, tes JUnit murni, ringkasan error otomatis, kode defensif, versi dikunci |
| R2 | Versi AGP/Compose/Kotlin bergeser (Compose 1.12 butuh compileSdk 37 + AGP 9) | Build merah | Kunci set versi matang di Fase 0; upgrade besar = fase terpisah |
| R3 | **TLS gagal di Android 6/7** (root ISRG X1) | Katalog tidak muncul di HP lama | Cek rantai sertifikat Fase 0; `TlsCompat` bila perlu; uji di emulator API 23 |
| R4 | Tab bar geser (physics) rumit | Waktu & bug gestur | Ditunda ke Fase 9; versi tap-saja sudah fungsional sebelumnya |
| R5 | Pustaka Realtime tak mendukung minSdk 23 / berat | Fase 8 terhambat | Jalur B: WebSocket OkHttp sendiri; polling tetap jadi dasar |
| R6 | Notifikasi saat app ditutup terlambat tanpa FCM | Ekspektasi pelanggan | Dijelaskan jujur; FCM opsional pasca v1 |
| R7 | OOM saat kompres foto bukti di RAM kecil | Crash di checkout | `inSampleSize`, dekode bertahap, batas dimensi, tangani `OutOfMemoryError` dengan pesan ramah |
| R8 | R8/minify merusak serialisasi | Crash hanya di rilis | Aturan keep + uji build rilis di F11 |
| R9 | Backend mengubah bentuk JSON | App error | Parser longgar; field opsional; versi API dicatat |
| R10 | `unzip.yml` tidak menghapus file lama & menghapus semua zip root | File sisa / zip hilang | Lihat `07` (HAPUS_FILE.txt; jangan simpan zip di root) |
| R11 | Keystore hilang / bocor | Tak bisa update / rilis palsu | Cadangan offline, Secrets, jangan di repo |
| R12 | Data pelanggan = nama + kelas siswa (kemungkinan di bawah umur) + foto bukti bayar | Privasi | Kebijakan privasi, kirim hanya data yang perlu, tidak ada analitik pihak ketiga di v1 |
| R13 | Aturan Play Store (target API, Data Safety, izin) | Penolakan | Checklist di F11 |
| R14 | Perbedaan perilaku keyboard kustom kelas di berbagai IME | Input kelas rusak | Tanpa `TextField`; keypad sendiri; uji di beberapa HP |
| R15 | Tidak ada akun pelanggan → riwayat hilang saat uninstall / ganti HP | Pelanggan kehilangan riwayat | Sama dengan web; dicatat sebagai batasan (akun = fitur masa depan) |

## Di luar cakupan v1 (bisa jadi fase lanjutan)
FCM push · akun pelanggan & sinkron riwayat lintas perangkat · tema gelap · foto produk · pembayaran online otomatis · multi bahasa · aplikasi admin native · iOS.
