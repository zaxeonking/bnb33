# BnB Cemilan — Android (Kotlin + Jetpack Compose)

Fase 9 (bagian 3): efek kaca/blur tab bar (blur sungguhan Android 12+, fallback translusen Android 6-11).
Fase 4: shell UI (tema, navigasi 4 tab + BackHandler, header, beranda, Night Lock, intro sederhana). Layar debug Fase 3 dibuang.
Fase 1: skeleton aplikasi + CI (selesai).
Fase 3: data layer (OkHttp + kotlinx.serialization, DataStore, CatalogRepo) + layar debug di build debug.
Fase 2: domain murni (Money, NightLock, Kelas, Catalog, CartRules, Payment, Stage, Receipt) + tes JUnit.

## Cara pakai
1. Upload zip fase ke **root repo** (zip langsung di root, bukan di folder).
   `unzip.yml` mengekstrak otomatis, lalu **Android Build** jalan sendiri.
2. Atau jalankan manual: tab **Actions → Android Build → Run workflow**.
3. Build hijau → buka run → bagian **Artifacts** → unduh `bnb-debug-apk` → ekstrak → pasang `app-debug.apk` di HP
   (izinkan "pasang dari sumber tidak dikenal").
4. Build merah → buka run → tab **Summary** → salin bagian **"Ringkasan error"** ke Claude.

## Pengaturan repo yang dibutuhkan
- Settings → Secrets and variables → Actions → **Variables** → `API_BASE_URL` = `https://bnb33.vercel.app`
  (bila kosong, dipakai nilai bawaan yang sama).
- Settings → Actions → General → Workflow permissions → **Read and write permissions**
  (dibutuhkan `unzip.yml` untuk commit hasil ekstrak).

## Versi terkunci
JDK 17 · Gradle 8.13 · AGP 8.13.0 · Kotlin 2.3.21 · Compose BOM 2026.05.00 · compileSdk/targetSdk 36 · minSdk 23
