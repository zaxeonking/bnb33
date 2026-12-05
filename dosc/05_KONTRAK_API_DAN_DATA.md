# 05 — Kontrak API & Data (dari kode web v16)

`BASE` = `API_BASE_URL` (domain Vercel). Semua respons `error` berisi pesan Indonesia siap tampil → tampilkan apa adanya.
Parser JSON harus **longgar**: abaikan field tak dikenal, field opsional nullable, angka bisa datang sebagai string.

## GET `BASE/api/products`
Respons 200:
```json
{
  "products": [{
    "id": "string", "name": "string", "category": "category-id", "desc": "string",
    "price": 16000, "cartName": "opsional", "sku": "opsional", "isSold": false,
    "sold": 125,                       // opsional (hanya bila fungsi SQL sales ada)
    "rating": {"avg": 4.9, "count": 24}, // opsional
    "bestSeller": 1,                   // opsional, 1..3
    "variantGroups": [{
      "title": "Pilih Bagian Ayam", "hint": "opsional", "asName": false,
      "options": [{"id": "paha", "label": "Paha", "price": 10000, "extra": 0, "icon": "🍗"}]
    }]
  }],
  "categories": [{"id": "serundeng", "name": "Serundeng", "emoji": "🍚", "color": "#556B2F", "sort_order": 1}],
  "bestSellerReady": true,
  "bestSellerFill": false
}
```
- `categories` kosong → pakai kategori cadangan (5 kategori di `data.js`).
- Produk urut `sort_order`. Header server `Cache-Control: no-store` → jangan cache HTTP.
- Opsi: `price` dipakai bila grup tunggal; `extra` dipakai bila banyak grup.

## POST `BASE/api/orders`
Request:
```json
{
  "customer_name": "≤60", "class_code": "X-E4", "pickup_method": "Ambil sendiri | Diantar",
  "note": "≤200 | null",
  "items": [{"product_id":"..","name":"..","variant":"..|null","option_id":"..|null","quantity":1,"unit_price":10000,"subtotal":10000}],
  "subtotal": 10000, "total": 10000,
  "order_id": "uuid (opsional, v20)",
  "payment": {"method":"QRIS","proof":{"data":"<base64 JPEG>"}}
          // atau {"method":"Cash","cash_mode":"exact"}
          // atau {"method":"Cash","cash_mode":"change","cash_received":50000}
}
```
`order_id` (v20, opsional): UUID dibuat di perangkat. Kirim ulang dengan id sama (koneksi putus, jawaban terlambat) dijawab `200` `{"success":true,"replayed":true,"order":{…}}` tanpa membuat pesanan kedua; bentuk `order` sama. Klien memakai id yang sama selama isi pesanan sama, dan membuangnya setelah sukses atau bila isi berubah. Tanpa `order_id` server tetap berjalan seperti sebelumnya.

Sukses `201`: `{"success":true,"order":{"id":"uuid","total":N,"payment_method":"QRIS|Cash","payment_status":"…","cash_received":N|null,"change_amount":N|null}}`

Kesalahan (`{"error":"…","code":"…"}`):
| HTTP | Arti | Tindakan klien |
|---|---|---|
| 400 | Data tidak valid / metode bayar / bukti wajib / nominal salah | Tampilkan pesan |
| 403 | **Night Lock** (01.00–05.59 WIB) | Pesan + tampilkan overlay tutup |
| 409 `PRICE_CHANGED` | Total beda dengan hitungan server | Pesan, **muat ulang katalog**, kembali ke keranjang |
| 409 `MENU_CHANGED` | Variasi berubah | idem |
| 409 `MENU_UNAVAILABLE` | Menu habis/hilang | idem |
| 429 `RATE_LIMITED` | Terlalu banyak pesanan (default 40 / 10 menit per IP, 6 / 10 menit per nama+kelas; header `Retry-After`) | Tampilkan pesan 6,5 dtk; jangan ulang otomatis |
| 413 | Bukti >2 MB | Pesan; kompres ulang lebih kecil |
| 502 | Bukti gagal disimpan | Pesan, boleh coba lagi |
| 503 | QRIS belum siap / status menu tak terperiksa | Pesan |
| 500 | Umum | Pesan umum |

## GET `BASE/api/reviews?product_id=…` → `{"reviews":[{"rating":5,"comment":"..|null","created_at":"ISO"}]}` (maks 30)
## GET `BASE/api/reviews?order_id=<uuid>` → `{"reviews":[{"product_id":"..","rating":5,"comment":".."}]}`
## POST `BASE/api/reviews` `{"order_id","product_id","rating":1..5,"comment":"≤500|null"}` → `{"success":true,"review":{…}}`
Error: 400 rating/komentar, 403 `belum selesai` / `produk tidak ada di pesanan`, 404 pesanan tak ditemukan, 503.

## GET `BASE/api/notifications[?orders=<uuid>,<uuid>,…]` (web v25) → `{"items":[…],"orders":[…]}`
- `items`: pengumuman umum 30 hari terakhir, maks 30 (publik): `{"id":"uuid","kind":"broadcast"|"info","title":"≤80","body":"≤300","created_at":"ISO"}`.
- `orders`: notifikasi status pesanan milik id yang diminta (maks 20 id): `{"order_id","stage":"PROCESSING|READY|COMPLETED","title","body","created_at"}`.
- Tabel belum dibuat (`10_NOTIFICATION_INBOX.sql`) -> `200 {"items":[],"orders":[],"unavailable":true}`. Id lokal: pengumuman `bc:<uuid>`, status `<orderId>:<TAHAP>` (sama dengan yang dibuat app, jadi tidak dobel).
- Push `api/push-broadcast`: pesan FCM bertipe *notification* (judul/isi) + data `type=broadcast`, `kind`, `notification_id` (bila tersimpan).

## GET `BASE/api/realtime-config` → `{"url":"https://xxx.supabase.co","anonKey":"…"}`
Server menolak (500) bila yang terisi kunci rahasia. Klien **wajib menolak** juga bila `anonKey` berawalan `sb_secret_`.

## Supabase REST (langsung, pakai anon key dari atas)
`POST {url}/rest/v1/rpc/get_orders_status` — header `apikey: <anon>`; bila kunci berawalan `eyJ` tambah `Authorization: Bearer <anon>`; body `{"p_ids":["uuid",…]}` (maks 20) → `[{"id":"uuid","status":"Diproses","pickup_method":"Diantar"}]`.

## Supabase Realtime (Fase 8)
- Kanal **publik** (bukan private) `order:<uuid>`, event broadcast `status`. Muatan sinyal: `{id, status}` — **hanya dipakai sebagai pemicu**; status resmi dibaca lewat RPC di atas.
- Detail protokol WebSocket (versi, format join) diverifikasi ke dokumentasi Supabase saat Fase 8; tidak ditulis dari ingatan di sini.

## Data lokal (bentuk setara localStorage web)
- Keranjang: `[{key, productId, optionId|null, qty}]`
- Pesanan: `[{id, name, pickup, total, items:[{productId,name,variant|null,qty}], createdAt, status, stage}]` maks 20, terbaru di depan
- Notifikasi: `[{id:"<orderId>:<stage>", orderId, stage, title, body, name, ts, read}]` maks 50, terbaru di depan
- Pref: `introSeen` (per proses, bukan permanen), izin notifikasi sudah ditanya, dsb.

## Struk WhatsApp (`Receipt.kt`) — format persis web
```
*PESANAN BnB CEMILAN*

Nama Pemesan: {nama}
Kelas: {kelas}
Pengambilan: {Diantar|Ambil sendiri}
Catatan: {catatan atau -}

*DAFTAR PESANAN*

{n}. {baseName}
   Variasi: {variantText atau -}
   Jumlah: {qty}
   Harga: Rp{unit}
   Subtotal: Rp{sub}

Total Pembayaran: Rp{total}
{baris pembayaran}

Terima kasih telah memesan di BnB Cemilan!
```
Baris pembayaran: QRIS → `Pembayaran: QRIS (bukti sudah diunggah, menunggu verifikasi)`;
Cash pas → `Pembayaran: Cash — Uang pas`;
Cash kembali → `Pembayaran: Cash — Uang diberikan Rp{x}, kembalian Rp{y}`.
URL: `https://wa.me/6287722011556?text=<URL-encode>`.

## Pesan notifikasi per tahap
| Tahap | Judul | Isi |
|---|---|---|
| PENDING | Menunggu Konfirmasi | Pesananmu sedang menunggu konfirmasi. |
| PROCESSING | Pesanan Diproses | Pesananmu sedang disiapkan oleh tim BnB Cemilan. |
| READY (Ambil sendiri) | Pesanan Siap Diambil! | Pesananmu sudah selesai disiapkan.↵Silakan datang untuk mengambil pesananmu. |
| READY (Diantar) | Pesanan Siap Diantar! | Pesananmu sudah selesai disiapkan dan siap diantar↵ke alamat tujuan. |
| COMPLETED | Pesanan Selesai! | Terima kasih sudah memesan di BnB Cemilan.↵Semoga kamu menikmati pesananmu! |

Status pembayaran (info): QRIS `Menunggu Verifikasi | Terverifikasi | Ditolak`; Cash `Belum Dibayar | Sudah Dibayar`.
