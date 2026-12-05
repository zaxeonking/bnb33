# BnB Cemilan — Rencana Migrasi PWA → Aplikasi Native Kotlin

Isi zip ini **hanya catatan rencana** (belum ada kode). Kode ditulis per fase di zip terpisah, dan dibangun lewat GitHub Actions.

## Target
- Bahasa: **Kotlin** penuh, UI **Jetpack Compose** (tanpa WebView).
- Android **6.0 (API 23)** sampai **16 (API 36)** dan seterusnya.
- Fungsi & tampilan sama dengan website v27 (`bnb_33-v27.zip`; selaras bertahap dari v16), plus hal-hal native (notifikasi sistem, photo picker, dsb).
- Backend **tidak diubah**: Vercel `/api/*` + Supabase tetap dipakai. Admin web (`bnb-cemilan-admin`) tidak tersentuh.

## Cara kerja kita
1. Gue (Claude) hanya menulis kode + file `.yml`. Lu yang menjalankan build di GitHub.
2. Tiap fase = satu zip kode kecil. Upload ke repo → `unzip.yml` yang sudah ada mengekstrak otomatis → workflow build jalan.
3. Build merah? Kirim log error (bagian yang merah saja) ke gue, gue perbaiki. Karena gue tidak bisa compile sendiri, fase sengaja dibuat kecil supaya error cepat ketahuan.
4. Setelah tiap fase, update `09_CATATAN_PROGRES.md` dan tempel ke chat baru kalau percakapan terlalu panjang.

## Daftar dokumen
| File | Isi |
|---|---|
| `01_ANALISIS_WEB_EXISTING.md` | Hasil bedah project web: fitur, aturan bisnis, data |
| `02_KEPUTUSAN_ARSITEKTUR.md` | Stack, struktur paket, alasan pilihan |
| `03_FASE_DAN_LANGKAH.md` | **Inti**: fase 0–11, langkah, kriteria selesai |
| `04_PEMETAAN_WEB_KE_KOTLIN.md` | File web → file Kotlin pengganti |
| `05_KONTRAK_API_DAN_DATA.md` | Endpoint, bentuk data, kode error, template WhatsApp |
| `06_KOMPATIBILITAS_ANDROID_6_16.md` | Jebakan per versi Android + solusinya |
| `07_ALUR_KERJA_GITHUB_ACTIONS.md` | Rencana workflow build/rilis (yml-nya dibuat di Fase 1 & 11) |
| `08_RISIKO_DAN_PERTANYAAN.md` | Risiko + **pertanyaan yang harus lu jawab sebelum Fase 1** |
| `09_CATATAN_PROGRES.md` | Lembar centang progres |

## Urutan baca singkat
`08` (jawab pertanyaan) → `03` (lihat fase) → sisanya sebagai referensi.
