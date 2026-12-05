package com.bnbcemilan.app.ui.home

/** Isi halaman Kebijakan & Privasi. Salinan webnya ada di legal/kebijakan-privasi/ (index.html, css/, js/) (untuk URL Play Console); ubah keduanya bersamaan. */
internal data class PolicySection(val title: String, val paragraphs: List<String> = emptyList(), val bullets: List<String> = emptyList())

internal const val POLICY_UPDATED = "5 Desember 2026"
internal const val POLICY_INTRO = "BnB Cemilan adalah aplikasi pemesanan jajanan untuk siswa dan warga SMAN 33 Jakarta. Halaman ini menjelaskan data apa yang kami pakai dan untuk apa."

internal val PolicySections = listOf(
    PolicySection(
        title = "Data yang kami kumpulkan",
        bullets = listOf(
            "Nama dan kelas yang kamu isi di Profil atau saat memesan.",
            "Isi pesanan: menu, variasi, jumlah, catatan, total, dan cara pengambilan (ambil sendiri atau diantar).",
            "Pembayaran: metode (QRIS atau Cash). Untuk QRIS, foto bukti bayar yang kamu unggah. Untuk Cash, nominal uang yang kamu berikan.",
            "Ulasan: bintang dan komentar yang kamu kirim untuk menu.",
            "Token notifikasi perangkat (FCM) beserta ID pesanan yang sedang berjalan, supaya status pesanan bisa dikirim ke HP kamu.",
            "Riwayat notifikasi: pengumuman dan status pesanan (tanpa nama) dicatat di server dan diambil aplikasi memakai ID pesananmu, supaya muncul di menu Notifikasi walau aplikasi sedang tertutup.",
        ),
    ),
    PolicySection(
        title = "Yang tidak kami kumpulkan",
        paragraphs = listOf("Kami tidak meminta akun atau kata sandi, lokasi, atau kontak, dan tidak menampilkan iklan. Foto bukti bayar hanya yang kamu pilih sendiri."),
    ),
    PolicySection(
        title = "Untuk apa data dipakai",
        bullets = listOf(
            "Memproses dan menyiapkan pesananmu.",
            "Memverifikasi pembayaran.",
            "Mengirim notifikasi perubahan status pesanan.",
            "Menampilkan ulasan menu kepada pengguna lain (tanpa nama).",
            "Menjaga keamanan dan kelancaran layanan.",
        ),
    ),
    PolicySection(
        title = "Data di perangkatmu",
        paragraphs = listOf("Nama, kelas, keranjang, riwayat pesanan (maksimal 20), dan notifikasi disimpan di HP kamu. Untuk menghapusnya: Pengaturan HP, Aplikasi, BnB Cemilan, Penyimpanan, Hapus data. Mencopot pemasangan aplikasi juga menghapusnya."),
    ),
    PolicySection(
        title = "Data di server",
        paragraphs = listOf("Data pesanan, bukti bayar, dan ulasan dikirim ke server BnB Cemilan lewat koneksi terenkripsi (HTTPS) dan disimpan untuk keperluan operasional kantin dan pencatatan penjualan. Data hanya dipakai oleh pengelola BnB Cemilan."),
    ),
    PolicySection(
        title = "Layanan pihak ketiga",
        bullets = listOf(
            "Firebase Cloud Messaging (Google): mengirim notifikasi ke perangkatmu.",
            "Supabase dan Vercel: menyimpan data pesanan dan menjalankan server aplikasi.",
            "WhatsApp: struk pesanan dibuka di WhatsApp dan dikirim oleh kamu sendiri. Pengelolaannya mengikuti kebijakan WhatsApp.",
        ),
    ),
    PolicySection(
        title = "Berbagi data",
        paragraphs = listOf("Kami tidak menjual atau menyewakan datamu. Data hanya dibagikan kepada penyedia layanan di atas sebatas yang diperlukan agar aplikasi berjalan, atau bila diwajibkan oleh hukum."),
    ),
    PolicySection(
        title = "Pengguna usia sekolah",
        paragraphs = listOf("Aplikasi ini dipakai oleh siswa dan warga sekolah. Kami hanya meminta data seperlunya (nama dan kelas). Orang tua atau wali yang ingin data anaknya dihapus bisa menghubungi admin."),
    ),
    PolicySection(
        title = "Hak dan penghapusan data",
        paragraphs = listOf("Kamu bisa meminta melihat, memperbaiki, atau menghapus data pesananmu (nama, kelas, bukti bayar, ulasan) dengan menghubungi admin. Sebutkan nama, kelas, dan waktu pesanan agar datanya mudah ditemukan."),
    ),
    PolicySection(
        title = "Perubahan kebijakan",
        paragraphs = listOf("Bila kebijakan ini berubah, versi terbaru akan tampil di halaman ini dengan tanggal pembaruan."),
    ),
)
