# 11 — Rilis ke Google Play Store

Status: CI sudah membuat **AAB** (artifact `bnb-cemilan-aab`, 30 hari) dan APK. AAB hanya layak diunggah bila ringkasan CI **tidak** memuat peringatan "kunci debug".

## 1. Keystore (sekali, simpan selamanya)
Di komputer berJDK:
```
keytool -genkeypair -v -keystore bnb-release.jks -alias bnb -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 bnb-release.jks      # Windows PowerShell: [Convert]::ToBase64String([IO.File]::ReadAllBytes("bnb-release.jks"))
```
GitHub repo > Settings > Secrets and variables > Actions > Secrets: `KEYSTORE_BASE64` (hasil base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (= `bnb`), `KEY_PASSWORD` (boleh kosong bila sama).
- Cadangkan `.jks` + kata sandi di 2 tempat (jangan di repo). Kehilangan kunci = app tidak bisa diperbarui.
- Saat pertama mengunggah, aktifkan **Play App Signing** (Google menyimpan kunci utama; kunci kita jadi kunci unggah).
- Setelah build, cek ringkasan CI "Tanda tangan APK" tidak berisi peringatan.

## 2. Play Console
1. Daftar akun developer (sekali bayar USD 25). Akun pribadi baru biasanya wajib **uji tertutup** (jumlah tester + durasi tertentu) sebelum produksi: cek syaratnya di Console, aturan bisa berubah.
2. Buat app: nama "BnB Cemilan", bahasa Indonesia, app gratis.
3. Kebijakan privasi: `https://kebijakan-privasi-nine.vercel.app` (HARUS memuat teks yang sama dengan `legal/kebijakan-privasi/` (index.html + css + js) versi 5 Desember 2026; unggah ulang folder itu ke Vercel).
4. App content: Ads = Tidak; Target usia = 13+ / semua (app dipakai siswa; jangan pilih khusus anak <13 kecuali siap memenuhi aturan Families); Akses app = tidak perlu login; Rating konten (kuesioner IARC) = jawab jujur, tanpa kekerasan/judi.
5. Data safety (sesuai kebijakan privasi):

| Data | Dikumpulkan | Dibagikan | Tujuan | Opsional |
|---|---|---|---|---|
| Nama (Personal info) | Ya | Tidak* | Fungsi app | Tidak |
| Info lain: kelas | Ya | Tidak* | Fungsi app | Tidak |
| Foto (bukti bayar QRIS) | Ya | Tidak* | Fungsi app | Ya (hanya QRIS) |
| Riwayat pembelian/pesanan | Ya | Tidak* | Fungsi app | Tidak |
| Ulasan/komentar | Ya | Tidak* | Fungsi app | Ya |
| Device ID (token FCM) | Ya | Tidak* | Fungsi app (notifikasi) | Ya (bila izin notifikasi ditolak, tidak dikirim) |

\* Supabase/Vercel/Firebase bertindak sebagai penyedia layanan (pemroses), umumnya tidak dihitung "dibagikan". Data **dienkripsi saat transit** (HTTPS): Ya. **Bisa minta hapus data**: Ya (hubungi admin; cantumkan email/WA di Console).
6. Izin: `POST_NOTIFICATIONS` (notifikasi status). Tidak ada lokasi/kontak/kamera. Pemilih foto memakai Photo Picker (tanpa izin penyimpanan).
7. Unggah AAB ke jalur **Pengujian tertutup** dulu, ajak tester, perbaiki bug, baru **Produksi**.

## 3. Materi toko (siap tempel)
- **Nama:** BnB Cemilan
- **Deskripsi singkat (maks 80):** Pesan jajanan BnB Cemilan lewat HP, pantau status pesananmu.
- **Deskripsi lengkap:**
  BnB Cemilan memudahkan siswa dan warga SMAN 33 Jakarta memesan jajanan tanpa antre.
  - Pilih menu, variasi, dan jumlah; lihat rating serta produk Best Seller.
  - Bayar dengan QRIS atau Cash, lalu geser untuk memesan.
  - Pantau status pesanan dan terima notifikasi saat diproses, siap, dan selesai.
  - Batalkan pesanan selagi masih menunggu konfirmasi.
  - Beri bintang dan ulasan langsung dari notifikasi.
  Tidak perlu akun, tanpa iklan.
- Aset wajib: ikon 512x512 PNG, feature graphic 1024x500, minimal 2 screenshot HP (ada 4 screenshot asli di `res/drawable-nodpi/cara_pesan_*.webp`, ukuran asli perlu diambil ulang).
- Kategori: Makanan & Minuman. Email kontak: anrasyauqiybahij@gmail.com

## 4. Daftar cek sebelum menekan "Kirim"
- [ ] CI hijau, ringkasan "FCM: aktif", tanpa peringatan kunci debug
- [ ] Uji di HP: pesan Cash + QRIS, batalkan, notifikasi saat app tertutup, riwayat notifikasi/pengumuman, update app
- [ ] Android 6, 10, 13, 14+ (minimal 2 perangkat berbeda)
- [ ] `10_NOTIFICATION_INBOX.sql` dijalankan dan web v26 sudah deploy
- [ ] Kebijakan privasi di URL sudah versi 5 Des 2026
- [ ] `versionCode` naik otomatis (run number CI); `versionName` di `app/build.gradle.kts` bila ingin diubah
