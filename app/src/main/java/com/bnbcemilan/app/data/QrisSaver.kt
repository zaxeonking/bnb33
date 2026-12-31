package com.bnbcemilan.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Simpan gambar QRIS ke galeri (setara tautan "Simpan gambar QRIS" di web).
 * Android 10+: lewat MediaStore tanpa izin. Android 9 ke bawah: butuh izin WRITE_EXTERNAL_STORAGE
 * (di manifest hanya sampai API 28) yang diminta oleh layar sebelum memanggil [save].
 */
object QrisSaver {
    private const val FILE_NAME = "QRIS-BnB-Cemilan.png"
    private const val FOLDER = "BnB Cemilan"

    fun needsLegacyPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    /** Simpan QRIS dinamis yang sedang tampil. [bitmap] tidak di-recycle karena masih dipakai layar. */
    suspend fun save(context: Context, bitmap: Bitmap, total: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            val fileName = "QRIS-BnB-$total.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveWithMediaStore(context, bitmap, fileName)
            else saveLegacy(context, bitmap, fileName)
        } catch (e: Exception) {
            false
        }
    }

    /** true bila berhasil tersimpan. */
    suspend fun save(context: Context, drawableRes: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val bitmap = BitmapFactory.decodeResource(context.resources, drawableRes) ?: return@withContext false
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveWithMediaStore(context, bitmap, FILE_NAME)
                else saveLegacy(context, bitmap, FILE_NAME)
            } finally {
                bitmap.recycle()
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun saveWithMediaStore(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + FOLDER)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            val stream = resolver.openOutputStream(uri) ?: throw IllegalStateException("Tidak bisa menulis")
            stream.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER)
        if (!dir.exists() && !dir.mkdirs()) return false
        val file = File(dir, fileName)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
        return true
    }
}
