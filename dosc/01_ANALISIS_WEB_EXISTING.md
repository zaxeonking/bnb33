# 01 — Analisis Project Web Existing (v16)

## Stack sekarang
- Frontend: HTML/CSS/JS murni, satu `index.html` (SPA), PWA (service worker `sw.js` v1.16.0).
- Backend: fungsi serverless Vercel (`api/*.js`, Node) → Supabase (Postgres + Storage + Realtime).
- Database: skrip SQL `SUPABASE_SETUP`, `01`–`06` (RLS tertutup untuk anon; akses lewat fungsi RPC).
- Brand: nama **BnB Cemilan**, tagline JAJANAN FAVORIT, WhatsApp penerima `6287722011556`.
- Warna: cream `#F8F5F0`, olive `#556B2F` / deep `#435524`, orange `#D97706` / deep `#B96205`.
- Hanya tema terang. Kartu produk teks saja (tanpa foto produk).

## Layar & fitur yang harus ada di native
| # | Fitur | Sumber web | Catatan |
|---|---|---|---|
| 1 | Animasi pembuka (goo oranye/hijau) + tombol Lewati | `style.css`, `app.js` | Sekali per sesi proses; lewati bila animasi dimatikan sistem |
| 2 | Night Lock 01.00–05.59 WIB (overlay + hitung mundur) | `app.js`, `api/orders.js` | Pakai zona **Asia/Jakarta**, bukan zona perangkat; server juga menolak (403) |
| 3 | Beranda: hero, tombol LIHAT DAFTAR MENU, panel Cara Pesan (carousel 4 gambar), Kontak (WA), Sosial, footer | `index.html`, `home.css` | Gambar `assets/cara-pesan/*.webp` |
| 4 | Header: logo, sapaan, lonceng notifikasi + badge | `index.html`, `liquid.css` | |
| 5 | Bottom tab bar kaca, 4 tab: BERANDA · MENU · KERANJANG · PESANAN, **geser mengikuti jari** | `app.js` (DRAG_LOCK=8, FLICK_PX=20, FLICK_V=0.5, ANIM_MS=340, COMMIT 20%) | Bagian tersulit secara UI |
| 6 | Menu: pencarian, chip kategori (🔥 Best Seller, Semua Menu, kategori DB) | `app.js` | Chip Best Seller disembunyikan bila `bestSellerReady=false` |
| 7 | Kartu produk: nama, deskripsi, harga, rating ★, "N terjual", stiker BEST SELLER, status "Belum tersedia" | `app.js` | Format terjual: `>=1000` → `1RB+` (lantai /1000) |
| 8 | Detail produk: rata-rata, jumlah, daftar ulasan | `app.js`, `api/reviews.js` | Ulasan tanpa nama pelanggan |
| 9 | Sheet variasi: satu grup atau banyak grup, wajib pilih | `app.js`, `cart.js` | ID opsi multi-grup digabung `+` |
| 10 | Keranjang (tab) + skeleton ±0,75 dtk → Detail Pesanan | `app.js`, `cart.js` | Disimpan lokal |
| 11 | Checkout: Nama, Kelas (keyboard kustom), Ambil sendiri/Diantar, Catatan | `app.js`, `data.js` | 21 kelas resmi |
| 12 | Pembayaran: **QRIS** (gambar QR + unggah bukti) / **Cash** (Uang Pas / Uang Kembali + pecahan cepat) | `payment.js`, `PETUNJUK_PEMBAYARAN.md` | Bukti dikecilkan di klien |
| 13 | Kirim pesanan → simpan ke server → buka WhatsApp dengan struk | `app.js` | Urutan: server dulu, baru WA |
| 14 | Layar sukses + ringkasan pembayaran | `app.js` | |
| 15 | Tab Pesanan: stepper tahap, item, total, tombol "Beri Penilaian" | `live.js` | Riwayat lokal, maks 20 |
| 16 | Notifikasi dalam app (sheet, tandai dibaca, badge) | `live.js` | Maks 50, anti-duplikat `orderId:stage` |
| 17 | Rating & ulasan (bintang 1–5 wajib, komentar ≤500) | `live.js`, `api/reviews.js` | Kirim ulang = ubah ulasan |
| 18 | Status real-time (Realtime + polling 30 dtk + saat kembali ke app) | `live.js` | Realtime hanya "sinyal"; kebenaran dibaca via RPC |
| 19 | Refresh katalog tiap 30 dtk (saat terlihat) + saat app dibuka lagi | `app.js` | |

**Tidak dibawa ke native:** service worker, banner "Perbarui/Install PWA", `offline.html` (diganti state offline native), ikon splash iOS, `manifest.webmanifest`.
**Tidak bisa dimigrasi:** isi localStorage pelanggan lama (keranjang/riwayat pesanan). Pelanggan mulai bersih di app native — itu normal.

## Aturan bisnis yang WAJIB identik
1. **Night Lock**: tolak pesanan 01:00–05:59 WIB (server balas 403 + pesan siap tampil).
2. **Kelas** hanya boleh salah satu dari:
   `X-E1..X-E8`, `XI-F1..XI-F6`, `XII-F1..XII-F7` (21 kelas). Keyboard kustom: tombol `X I E F 1 2 3 4 5 6 7 8 ⌫ Selesai`; tanda hubung otomatis; tombol yang tidak mungkin membentuk kelas resmi dinonaktifkan. Pesan salah: *"Kelas tidak ditemukan. Silakan periksa kembali penulisan kelas Anda."*
3. **Batas**: maks 50 baris, qty 1–99 per baris, nama ≤60, kelas ≤6, catatan ≤200. Pickup hanya `Ambil sendiri` atau `Diantar`.
4. **Harga dihitung ulang server.** Klien kirim `subtotal`/`total` hanya sebagai pembanding; beda → 409 `PRICE_CHANGED`.
5. **Variasi & harga**:
   - 1 grup → harga = `option.price` bila ada, kalau tidak harga produk.
   - >1 grup → `product.price + Σ(option.extra)`; `option_id` = id tiap grup digabung `+`.
   - `asName=true` → label opsi dipakai sebagai nama item di keranjang.
   - Kunci keranjang = `(sku ?: id) + ":" + (optionId ?: "-")` → produk ber-`sku` sama digabung.
6. Produk `isSold` tidak bisa masuk keranjang, otomatis keluar dari keranjang bila jadi habis; server tolak (409 `MENU_UNAVAILABLE`).
7. **Keranjang lokal** hanya menyimpan `{key, productId, optionId, qty}`; nama & harga dibaca dari katalog terbaru. Item yang produknya hilang/habis/variasi tak valid dibuang saat dimuat.
8. **Pembayaran**
   - QRIS: bukti wajib; JPEG ≤ 1,5 MB, sisi terpanjang ≤ 1600 px, latar putih untuk PNG transparan; server terima s.d. 2 MB dan cek isi file (JPG/PNG/WebP). Status awal `Menunggu Verifikasi`.
   - Cash: `exact` (uang pas) atau `change` (uang kembali). Pecahan cepat: `[5000, 10000, 20000, 50000, 100000, 150000, 200000]`, hanya yang **> total**, maks 4. Maks 10.000.000; harus ≥ total. Status awal `Belum Dibayar`. Kembalian dihitung server.
   - Parsing nominal bebas: ambil digit saja, maks 9 digit.
9. **Tahap status** (`stageOf`, urutan cek penting):
   `selesai|complete|done`→COMPLETED; `proses|processing|disiapkan|dimasak`→PROCESSING; `^siap|ready`→READY; `^baru|pending|menunggu`→PENDING; lainnya → tanpa notifikasi (tampilkan teks status asli).
10. **Pesan notifikasi** per tahap (judul/isi persis di `live.js`; READY beda untuk Diantar vs Ambil sendiri). Satu notifikasi per (pesanan, tahap).
11. **Pesanan aktif** = tahap bukan COMPLETED **dan** umur < 2 hari. Hanya pesanan aktif yang dipantau.
12. **Ulasan**: hanya pesanan selesai; satu ulasan per (pesanan, produk); varian berbeda dari produk yang sama = satu ulasan.
13. **Best Seller** dihitung server (`bestSeller` = 1..3). Klien hanya menampilkan. Bila `bestSellerFill=true`, judul kategori "bulan ini & 30 hari terakhir". Kosong → "Belum ada best seller…".
14. Alur kirim: validasi form → `POST /api/orders` → (sukses) catat pesanan lokal → buka WhatsApp → kosongkan keranjang → layar sukses. Bila error kode `PRICE_CHANGED|MENU_CHANGED|MENU_UNAVAILABLE` → muat ulang katalog & kembali ke keranjang.

## Catatan temuan penting
- Alamat domain Vercel **tidak ada** di zip → perlu dari lu (lihat `08`).
- `PUSH_NOTIFICATION_DESIGN.md` menyatakan push saat web ditutup **belum aktif**. Di native, notifikasi saat app ditutup butuh FCM (di luar v1) atau polling WorkManager (ada di Fase 8).
- `sw.js` menjelaskan semua data selalu ke jaringan; native mengikuti: tidak ada cache katalog persisten (boleh cache memori untuk tampilan awal, selalu refresh).
