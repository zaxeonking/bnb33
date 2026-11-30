# 07 — Rencana Workflow GitHub Actions

File `.yml` **belum ditulis** di zip ini. Dibuat di Fase 1 (build/tes) dan Fase 11 (rilis). Ini rancangannya.

## Kondisi repo sekarang
`.github/workflows/unzip.yml` (ada di zip web): jalan saat ada `*.zip` di-push ke root → ekstrak semua zip root ke root → **hapus zip** → commit otomatis.
Konsekuensi untuk kita:
1. Zip kode dari gue harus berstruktur **langsung ke root repo** (tanpa folder pembungkus).
2. `unzip -o` hanya **menimpa/menambah**, tidak menghapus. Bila suatu fase menghapus/mengganti nama file, gue sertakan `HAPUS_FILE.txt` dan (di Fase 1) langkah workflow kecil yang menghapus file yang tercantum.
3. **Jangan simpan file `.zip` lain di root repo** (akan ikut terhapus). Zip rencana ini **jangan** di-push ke repo.
4. Commit oleh `GITHUB_TOKEN` **tidak memicu** workflow `push` lain. Maka workflow build dipicu oleh **`workflow_run`** (setelah "Auto Extract ZIP" selesai) dan **`workflow_dispatch`** (tombol manual).

## Rekomendasi tata letak repo
**Repo terpisah** khusus Android (lebih bersih; Vercel tidak ikut deploy tiap push app). Salin `unzip.yml` ke repo baru. Bila tetap satu repo dengan web, proyek Android ditaruh di subfolder `android/` dan workflow memakai `working-directory: android`; dan matikan deploy Vercel yang tidak perlu (Ignored Build Step). Pilihan ditetapkan di Fase 0.

## Workflow 1 — `android-build.yml` (Fase 1)
Pemicu: `workflow_dispatch`; `workflow_run` dari "Auto Extract ZIP" (hanya bila `conclusion == success`).
Langkah:
1. `actions/checkout`
2. `actions/setup-java` (Temurin 17)
3. `gradle/actions/setup-gradle` dengan **versi Gradle eksplisit** (tanpa wrapper jar), cache aktif
4. Jalankan `gradle assembleDebug testDebugUnitTest lintDebug --stacktrace`
5. **Ringkasan error otomatis:** bila gagal, ekstrak baris `e: ` / `error:` / `FAILED` / `What went wrong` ke `$GITHUB_STEP_SUMMARY` → lu cukup salin ringkasan itu ke gue
6. Unggah artifact: `app-debug.apk`, laporan tes (`build/reports/tests`), laporan lint, log build (selalu, bahkan saat gagal)
Variabel: `API_BASE_URL` (GitHub → Settings → Secrets and variables → **Variables**) diteruskan sebagai `-PAPI_BASE_URL=…` ke Gradle.

## Workflow 2 — `android-emulator-tests.yml` (Fase 10)
Pemicu: manual (+ opsional terjadwal). Matriks API 23, 26, 29, 33, 34, 35, 36 memakai `reactivecircus/android-emulator-runner` (butuh KVM di runner Linux). Lambat → tidak dipasang di tiap push.

## Workflow 3 — `android-release.yml` (Fase 11)
Pemicu: manual dengan input `versionName`, atau push tag `v*`.
Langkah: decode keystore dari secret → `assembleRelease` + `bundleRelease` → tanda tangan → unggah artifact (opsional GitHub Release).
**Rahasia yang dibutuhkan** (Settings → Secrets and variables → Secrets):
| Nama | Isi |
|---|---|
| `KEYSTORE_BASE64` | keystore `.jks` di-encode base64 |
| `KEYSTORE_PASSWORD` | sandi keystore |
| `KEY_ALIAS` | alias kunci |
| `KEY_PASSWORD` | sandi kunci |
> **Cadangkan keystore di tempat aman di luar GitHub.** Bila hilang, update tidak bisa dipasang menimpa versi lama (dan Play Store menolak). Cara membuatnya dijelaskan di Fase 11 (perintah `keytool` atau workflow sekali-pakai yang menghasilkan artifact privat — **jangan** cetak rahasia ke log).

## Cara lu melapor saat build merah
1. Buka run yang merah → tab **Summary** → salin bagian "Ringkasan error".
2. Bila ringkasan kurang, unduh artifact log dan tempel 50–100 baris sekitar kata `error`.
3. Sebutkan fase yang sedang dikerjakan.
