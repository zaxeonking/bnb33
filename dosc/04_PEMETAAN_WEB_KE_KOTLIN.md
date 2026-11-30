# 04 — Pemetaan File Web → Kotlin

| Web | Peran | Pengganti native | Fase |
|---|---|---|---|
| `js/data.js` (`STORE`, `KELAS_RESMI`, `CATEGORIES` cadangan, `VARIANT_GROUPS`) | Konfigurasi | `core/StoreConfig.kt`, `domain/Kelas.kt`, kategori cadangan di `CatalogRepo` | 2 |
| `js/cart.js` (`Catalog`, `Cart`, `formatRp`) | Logika harga & keranjang | `domain/Catalog.kt`, `domain/CartRules.kt`, `data/store/CartStore.kt`, `core/Money.kt` | 2–3 |
| `js/payment.js` | Hitung cash, parsing nominal, kompres bukti | `domain/Payment.kt` + `data/ProofImage.kt` (decode, rotasi EXIF, JPEG ≤1,5 MB, ≤1600 px, base64) | 2, 6 |
| `js/live.js` (stage, notifikasi, pesanan, ulasan, realtime) | Status & notif | `domain/Stage.kt`, `data/store/OrderStore+NotifStore`, `data/repo/StatusSync.kt`, `ui/orders/*`, `data/realtime/*` | 2, 7, 8 |
| `js/app.js` — intro/night lock | Overlay | `ui/intro/IntroOverlay.kt`, `NightLockOverlay.kt`, `domain/NightLock.kt` | 4, 9 |
| `js/app.js` — beranda/hub/carousel | Beranda | `ui/home/*` | 4 |
| `js/app.js` — katalog, chip, kartu, detail, variasi | Menu | `ui/menu/*`, `data/repo/CatalogRepo.kt` | 5 |
| `js/app.js` — keranjang/checkout/keyboard kelas/pembayaran/sukses/WA | Checkout | `ui/cart/*`, `domain/Receipt.kt`, `domain/Kelas.kt` | 6 |
| `js/app.js` — tab bar & swipe | Navigasi | `ui/nav/TabBar.kt` | 4 (statis), 9 (swipe penuh) |
| `js/pwa.js`, `sw.js`, `offline.html`, `manifest`, `PETUNJUK_PWA.md` | PWA | Dibuang. Diganti state offline di tiap layar | — |
| `css/style.css`, `home.css`, `liquid.css`, `payment.css`, `pwa.css` | Tampilan | `ui/theme/*` + komposable | 4–9 |
| `api/products.js` | GET katalog | `BnbApi.getProducts()` | 3 |
| `api/orders.js` | POST pesanan | `BnbApi.postOrder()` | 3, 6 |
| `api/reviews.js` | Ulasan | `BnbApi.getReviews/postReview()` | 3, 7 |
| `api/realtime-config.js` | URL + anon key | `BnbApi.realtimeConfig()` | 3 |
| `assets/logo.png`, `icons/logo-512-v2.webp` | Logo | `drawable-nodpi/logo.webp` + ikon peluncur adaptif | 1 |
| `assets/cara-pesan/1..4-*.webp` | Carousel | `drawable-nodpi/cara_pesan_1..4.webp` | 4 |
| `qris.png` (root zip, 734 KB) | Gambar QRIS | `drawable-nodpi/qris.png` (atau webp) | 6 |
| `*.sql` | Database | **Tidak disentuh** (harus sudah dijalankan di Supabase) | — |
