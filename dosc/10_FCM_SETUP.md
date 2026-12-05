# Push FCM untuk Aplikasi Android BnB Cemilan

Notifikasi status pesanan muncul **walau app ditutup**. Dua jalur:

| Jalur | Kapan | Kecepatan |
|---|---|---|
| **FCM** (push dari server) | Admin mengubah status → Supabase Webhook → `/api/push-send` → Firebase → HP | Hitungan detik |
| **WorkManager** (cadangan) | Tiap ±15 menit selama ada pesanan aktif | Bisa telat (Doze, hemat baterai) |

Tanpa langkah di bawah, app tetap jalan dan hanya memakai WorkManager.

## Isi paket
- `api/push-subscribe.js` — app mendaftarkan token + id pesanan aktif.
- `api/push-send.js` — dipanggil Supabase Webhook, mengirim push lewat FCM HTTP v1 (tanpa paket npm).
- `07_FCM_PUSH.sql` — tabel `fcm_tokens` (hanya bisa diakses server).
- `10_NOTIFICATION_INBOX.sql` (web v25) — tabel `app_notifications`: riwayat pengumuman + status pesanan untuk menu Notifikasi. Tanpa ini app tetap jalan (daftar dari server kosong).

Pesan push **tidak memuat nama/kelas**: hanya id pesanan acak, tahap, teks status, dan cara pengambilan.

## Langkah (urut)

### 1. Firebase
1. Buka console.firebase.google.com → **Add project** (Analytics boleh dimatikan).
2. **Project settings → Your apps → Add app → Android**. Package name: `com.bnbcemilan.app`. SHA-1 tidak perlu untuk FCM. Unduh `google-services.json` **hanya untuk dibaca nilainya** (jangan di-commit).
3. Dari file itu catat empat nilai:

| Secret GitHub (repo Android) | Letak di google-services.json |
|---|---|
| `FIREBASE_PROJECT_ID` | `project_info.project_id` |
| `FIREBASE_SENDER_ID` | `project_info.project_number` |
| `FIREBASE_APP_ID` | `client[0].client_info.mobilesdk_app_id` |
| `FIREBASE_API_KEY` | `client[0].api_key[0].current_key` |

4. **Project settings → Service accounts → Generate new private key** → file JSON. Ini rahasia: hanya untuk Vercel, jangan ke GitHub/app.

### 2. GitHub (repo Android)
Settings → Secrets and variables → Actions → **New repository secret** × 4 (nama di tabel di atas). Setelah build, ringkasan workflow harus menulis **"FCM: aktif"**.

### 3. Vercel (project pelanggan) → Settings → Environment Variables
| Nama | Isi |
|---|---|
| `FCM_SERVICE_ACCOUNT` | Seluruh isi file JSON service account (tempel mentah, atau base64) |
| `PUSH_WEBHOOK_SECRET` | String acak panjang (mis. `openssl rand -hex 32`) |
| `SUPABASE_SERVICE_ROLE_KEY` | Sudah ada (dipakai `/api/orders`) |

Lalu **Redeploy**.

### 4. Supabase
1. SQL Editor → jalankan `07_FCM_PUSH.sql`.
2. **Database → Webhooks → Create a new hook**:
   - Table: `orders` · Events: **Update**
   - Type: HTTP Request · Method: **POST**
   - URL: `https://<domain-vercel-kamu>/api/push-send`
   - Headers: `Content-Type: application/json` dan `x-webhook-secret: <isi PUSH_WEBHOOK_SECRET>`
   - **Timeout: 5000 ms** (bawaan 1000 ms terlalu mepet untuk cold start)

### 5. Upload
Zip web → root repo web (diekstrak `unzip.yml`, Vercel deploy). Zip Android → repo Android.

## Cek berhasil
1. Pasang APK, buat satu pesanan. Di Supabase: `select count(*) from fcm_tokens;` → harus ≥ 1.
2. **Geser app dari recent apps** (jangan "Force stop").
3. Ubah status di admin web → notifikasi muncul. Ketuk → app terbuka di tab Pesanan.
4. Gagal? Lihat **Vercel → Logs → /api/push-send** dan **Supabase → Database → Webhooks → Logs**.

| Gejala | Penyebab umum |
|---|---|
| `fcm_tokens` kosong | Secret `FIREBASE_*` belum lengkap saat build (cek ringkasan CI), atau pesanan belum dibuat |
| Webhook 401 | `x-webhook-secret` tidak sama dengan `PUSH_WEBHOOK_SECRET` |
| Webhook 500 | `FCM_SERVICE_ACCOUNT` / `SUPABASE_SERVICE_ROLE_KEY` belum diisi, atau belum redeploy |
| `sent: 0` | Id pesanan belum terdaftar untuk token itu (buka app sekali, lalu coba lagi) |
| Tidak muncul di HP tertentu | Xiaomi/Oppo/Vivo/Realme: aktifkan Autostart + "Tanpa batasan" baterai untuk app |

## Batasan jujur
- **Force stop** (Setelan → Info app → Paksa berhenti) menghentikan semua push sampai app dibuka lagi. Ini aturan Android.
- FCM tidak menjamin 100% sampai; WorkManager menutup celahnya (bisa telat ≥15 menit).
- Android 13+: pelanggan harus mengizinkan notifikasi (diminta setelah pesanan pertama).
- Webhook terpicu untuk setiap UPDATE `orders`, tetapi server hanya mengirim bila **status berubah** ke Diproses / Siap / Selesai (bukan "Baru").
- Tidak ada pembatasan laju di `/api/push-subscribe` (sama seperti endpoint publik lain); token palsu hanya membuat baris yang dibersihkan otomatis.
