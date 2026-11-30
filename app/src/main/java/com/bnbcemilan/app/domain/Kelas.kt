package com.bnbcemilan.app.domain

/**
 * Daftar kelas resmi SMA Negeri 33 Jakarta + mesin keyboard kelas (port js/app.js).
 * Keyboard tidak memakai TextField: tombol yang tak mungkin membentuk kelas resmi dinonaktifkan.
 */
object Kelas {
    val RESMI: List<String> = listOf(
        "X-E1", "X-E2", "X-E3", "X-E4", "X-E5", "X-E6", "X-E7", "X-E8",
        "XI-F1", "XI-F2", "XI-F3", "XI-F4", "XI-F5", "XI-F6",
        "XII-F1", "XII-F2", "XII-F3", "XII-F4", "XII-F5", "XII-F6", "XII-F7",
    )

    /** Tombol huruf/angka pada keypad (selain Hapus dan Selesai). */
    val KEYS: List<String> = listOf("X", "I", "E", "F", "1", "2", "3", "4", "5", "6", "7", "8")

    const val MAX_LENGTH = 6
    const val ERR_EMPTY = "Kelas wajib diisi."
    const val ERR_NOT_FOUND = "Kelas tidak ditemukan. Silakan periksa kembali penulisan kelas Anda."

    private val RAW: List<String> = RESMI.map { it.replace("-", "") }
    private val HYPHEN = Regex("^(XI{0,2})(?=[EF])")

    /** "X-E4" -> "XE4" */
    fun raw(value: String): String = value.replace("-", "")

    /** Sisipkan tanda hubung otomatis: "XE4" -> "X-E4", "XIIF7" -> "XII-F7". "X" tetap "X". */
    fun format(raw: String): String = HYPHEN.replace(raw, "\$1-")

    /** Apakah [key] masih mungkin membentuk kelas resmi bila ditambahkan ke [raw]. */
    fun canAdd(raw: String, key: String): Boolean = RAW.any { it.startsWith(raw + key) }

    fun isValid(value: String): Boolean = value in RESMI

    /** Tombol huruf/angka aktif? */
    fun isKeyEnabled(current: String, key: String): Boolean = canAdd(raw(current), key)

    /** Tombol Hapus aktif bila sudah ada isi. */
    fun isDeleteEnabled(current: String): Boolean = raw(current).isNotEmpty()

    /** Tekan tombol huruf/angka. Mengembalikan nilai baru (terformat); tak berubah bila tombol tak diizinkan. */
    fun press(current: String, key: String): String {
        val r = raw(current)
        return if (canAdd(r, key)) format(r + key) else current
    }

    /** Tekan Hapus. */
    fun delete(current: String): String = format(raw(current).dropLast(1))

    /** Pesan error untuk nilai kelas, atau null bila valid. */
    fun errorFor(value: String): String? = when {
        isValid(value) -> null
        value.trim().isEmpty() -> ERR_EMPTY
        else -> ERR_NOT_FOUND
    }
}
