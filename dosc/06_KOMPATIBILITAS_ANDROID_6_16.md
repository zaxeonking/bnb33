# 06 — Kompatibilitas Android 6 (API 23) → 16 (API 36)

## Konfigurasi dasar
`minSdk 23` · `targetSdk 36` · `compileSdk` & AGP dikunci Fase 0 · core library desugaring aktif · Java/Kotlin target 17.

## Jebakan per versi
| Android | Hal yang berubah | Tindakan di app |
|---|---|---|
| **6 (23)** | Tidak ada notification channel; Doze baru ada; `java.time` tidak ada; **`network_security_config` diabaikan** (baru API 24) | Notifikasi tanpa channel otomatis ditangani `NotificationCompat`; desugaring; TLS khusus (lihat bawah) |
| 7 (24–25) | Trust store belum memuat ISRG Root X1 di ≤7.1.0 | Lihat TLS |
| **8 (26–27)** | Wajib notification channel; ikon adaptif; batas eksekusi latar | Buat channel; ikon adaptif + fallback; pakai WorkManager (bukan service) |
| 9 (28) | Cleartext HTTP diblokir default | Hanya HTTPS (memang begitu) |
| 10 (29) | Scoped storage | Tanpa akses storage langsung — Photo Picker |
| 11 (30) | Package visibility | `<queries>` untuk WhatsApp/browser |
| **12 (31–32)** | Splash API wajib; `android:exported` eksplisit; PendingIntent harus FLAG_IMMUTABLE/MUTABLE; blur `RenderEffect` tersedia | `core-splashscreen`; set exported; PendingIntent immutable; blur hanya ≥31 |
| **13 (33)** | Izin runtime `POST_NOTIFICATIONS`; ikon tema | Minta izin kontekstual; ikon monokrom |
| 14 (34) | Aturan foreground service & penerima broadcast lebih ketat | Tidak pakai foreground service; hindari `registerReceiver` (pakai `NetworkCallback`) |
| **15 (35)** | **Edge-to-edge dipaksa** untuk target 35+; halaman memori 16 KB | `enableEdgeToEdge`, tangani insets (status, nav, IME); tanpa pustaka native → aman |
| **16 (36)** | Predictive back aktif default; **orientasi/resizability dikunci diabaikan di layar ≥600dp**; perubahan job/notification | `BackHandler` benar; layout adaptif, jangan kunci orientasi; uji di tablet/lipat |

## TLS di Android lama (RISIKO NYATA — cek di Fase 0)
- Android ≤7.1.0 tidak punya sertifikat root **ISRG Root X1** (Let's Encrypt). Bila domain Vercel/Supabase memakai rantai itu, koneksi gagal di Android 6.
- Karena `network_security_config` tidak berlaku di API 23, solusinya **di kode**: `X509TrustManager` gabungan (trust store sistem + ISRG Root X1 yang dibundel) dipasang ke OkHttp **hanya untuk API < 26** (atau yang terbukti perlu).
- Fase 0: lu cek penerbit sertifikat (klik gembok di browser untuk domain Vercel & `*.supabase.co`) dan kirim hasilnya. Bila rantainya bukan Let's Encrypt → `TlsCompat` tidak diperlukan.
- Uji nyata hanya bisa di HP/emulator Android 6 — masuk checklist F10.

## Jebakan Compose/UI
- **IME + keyboard kelas kustom:** jangan pakai `TextField` biasa untuk kelas; pakai komponen read-only + keypad sendiri, dan pastikan keyboard sistem tidak muncul.
- Insets: `Modifier.windowInsetsPadding`, `imePadding()` pada form; uji gesture nav vs 3-tombol.
- Skala font 200% tidak boleh memotong tombol utama.
- `Modifier.blur` pada API <31 tidak berefek — sediakan fallback visual sendiri.
- Memori Android 6 (RAM kecil): dekode bukti dengan `inSampleSize`, jangan muat bitmap penuh 12 MP.
- Proses bisa dimatikan sistem di latar: semua state penting (keranjang, form draft ringan) harus pulih; pakai `rememberSaveable`/`SavedStateHandle`.
- Back: layar overlay/sheet harus tertutup dulu sebelum keluar tab.

## Checklist QA manual (dipakai di F10)
- [ ] Install & buka di Android 6, 8, 10, 12, 13, 14, 15, 16 (minimal 6 dan 16 di perangkat/emulator nyata)
- [ ] Katalog muncul (TLS OK) di Android 6
- [ ] Pesanan Cash, pesanan QRIS dengan foto dari galeri & kamera
- [ ] WhatsApp terbuka dengan struk benar; tanpa WhatsApp terpasang → fallback
- [ ] Night Lock tampil pukul 01.00–05.59 WIB meski jam HP beda zona
- [ ] Izin notifikasi: izinkan / tolak / tolak permanen
- [ ] Notifikasi muncul saat status berubah (app terbuka, latar, ditutup)
- [ ] Ketuk notifikasi → tab Pesanan
- [ ] Rotasi, split-screen, tablet, lipat
- [ ] Mode pesawat → state offline & tombol coba lagi
- [ ] Font 200%, TalkBack dasar
- [ ] Back gesture di semua layar/sheet
- [ ] Build rilis (R8) sama perilakunya dengan debug
