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
- [ ] F5 Menu & katalog
- [ ] F6 Keranjang & checkout (6a ☐ 6b ☐ 6c ☐ 6d ☐)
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
| 2026-11-30 | F4 | Menunggu CI | Shell UI: tab bar statis, header, beranda, NightLock overlay, intro sederhana, sheet notifikasi dasar. Layar debug Fase 3 dibuang |

## Bug / utang teknis
- Kotlin mendukung komentar BERSARANG: jangan menulis `/*` (mis. `/api/*`) di dalam komentar `/** ... */`. Tulis `/api/...`.
- Font Poppins belum dibundel (pakai font sistem). Tambahkan file font ke `res/font/` lalu pasang di `Type.kt` (tak bisa diunduh dari sisi Claude tanpa jaringan).
- NightLock memakai jam perangkat. Web mengoreksi dengan header `Date` server; belum diport (jam HP meleset bisa membuka/menutup kunci salah).
- Tab bar belum blur sungguhan & belum bisa digeser (Fase 9). Intro goo juga Fase 9.
- Sheet notifikasi masih dasar: belum ada waktu relatif & ketuk-untuk-buka-pesanan (Fase 7).
- Teks "Cara Pesan" memakai tangkapan layar versi web (gambar lama); ganti dengan tangkapan layar aplikasi bila sudah mau.
