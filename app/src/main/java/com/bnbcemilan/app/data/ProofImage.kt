package com.bnbcemilan.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.bnbcemilan.app.domain.Payment
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Menyiapkan foto bukti pembayaran QRIS (port `prepareProof` di js/payment.js):
 * decode hemat memori (inSampleSize), koreksi rotasi EXIF, latar putih, sisi terpanjang <= 1600 px,
 * JPEG <= 1,5 MB dengan loop kualitas/skala, lalu base64 tanpa pemisah baris.
 * Seluruh kerja berjalan di dispatcher IO. Pesan kesalahan siap tampil.
 */
object ProofImage {

    class ProofException(message: String) : Exception(message)

    /** [preview] = gambar kecil dari JPEG yang akan dikirim (bukan foto asli). */
    class Result(val base64: String, val bytes: Int, val preview: Bitmap)

    const val ERR_NOT_IMAGE = "File harus berupa gambar (JPG atau PNG)."
    const val ERR_PICK_TOO_BIG = "Ukuran foto terlalu besar (maksimal 20 MB)."
    const val ERR_UNREADABLE = "Foto tidak bisa dibaca. Gunakan screenshot atau foto berformat JPG/PNG."
    const val ERR_TOO_BIG = "Foto terlalu besar. Coba screenshot bukti pembayaran saja."

    private const val PREVIEW_SIDE = 480

    suspend fun prepare(
        context: Context,
        uri: Uri,
        maxBytes: Long = Payment.MAX_PROOF_BYTES,
    ): Result = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = try { resolver.getType(uri) } catch (e: Exception) { null }
        if (mime != null && !mime.startsWith("image/")) throw ProofException(ERR_NOT_IMAGE)

        val temp = File.createTempFile("proof_", ".tmp", context.cacheDir)
        try {
            copyLimited(context, uri, temp)
            process(temp, maxBytes)
        } catch (e: OutOfMemoryError) {
            throw ProofException(ERR_TOO_BIG)
        } finally {
            temp.delete()
        }
    }

    /** Salin ke berkas sementara (dibutuhkan agar EXIF bisa dibaca di semua versi Android) dengan batas 20 MB. */
    private fun copyLimited(context: Context, uri: Uri, target: File) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw ProofException(ERR_UNREADABLE)
            input.use { ins ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val n = ins.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > Payment.MAX_PICK_BYTES) throw ProofException(ERR_PICK_TOO_BIG)
                        out.write(buffer, 0, n)
                    }
                }
            }
        } catch (e: ProofException) {
            throw e
        } catch (e: IOException) {
            throw ProofException(ERR_UNREADABLE)
        } catch (e: SecurityException) {
            throw ProofException(ERR_UNREADABLE)
        }
    }

    private fun process(file: File, maxBytes: Long): Result {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val w0 = bounds.outWidth
        val h0 = bounds.outHeight
        if (w0 <= 0 || h0 <= 0) throw ProofException(ERR_UNREADABLE)

        val orientation = try {
            ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        // Decode sedikit lebih besar dari 1600 px (kelipatan 2) lalu skala turun di loop kompresi.
        var sample = 1
        while (maxOf(w0, h0) / (sample * 2) >= Payment.MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded: Bitmap = BitmapFactory.decodeFile(file.path, options) ?: throw ProofException(ERR_UNREADABLE)

        val matrix = matrixFor(orientation)
        val oriented: Bitmap = if (matrix == null) {
            decoded
        } else {
            val rotated = try {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } catch (e: OutOfMemoryError) {
                decoded.recycle()
                throw ProofException(ERR_TOO_BIG)
            }
            if (rotated !== decoded) decoded.recycle()
            rotated
        }

        try {
            val jpeg = compress(oriented, maxBytes)
            return Result(
                base64 = Base64.encodeToString(jpeg, Base64.NO_WRAP),
                bytes = jpeg.size,
                preview = previewOf(jpeg),
            )
        } finally {
            oriented.recycle()
        }
    }

    /** Skala + kualitas turun bertahap sampai ukuran <= [maxBytes] (maks 5 percobaan, seperti web). */
    private fun compress(source: Bitmap, maxBytes: Long): ByteArray {
        val dw = source.width
        val dh = source.height
        var scale = minOf(1f, Payment.MAX_SIDE.toFloat() / maxOf(dw, dh).toFloat())
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        var best: ByteArray? = null
        for (attempt in 0 until 5) {
            val tw = maxOf(1, Math.round(dw * scale))
            val th = maxOf(1, Math.round(dh * scale))
            val canvasBitmap = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888)
            val data: ByteArray = try {
                val canvas = Canvas(canvasBitmap)
                canvas.drawColor(Color.WHITE) // PNG transparan -> latar putih
                canvas.drawBitmap(source, Rect(0, 0, dw, dh), Rect(0, 0, tw, th), paint)
                val out = ByteArrayOutputStream()
                canvasBitmap.compress(Bitmap.CompressFormat.JPEG, if (attempt == 0) 85 else 72, out)
                out.toByteArray()
            } finally {
                canvasBitmap.recycle()
            }
            best = data
            if (data.size <= maxBytes) return data
            scale *= 0.75f
        }
        if (best == null || best.size > maxBytes) throw ProofException(ERR_TOO_BIG)
        return best
    }

    private fun previewOf(jpeg: ByteArray): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PREVIEW_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options) ?: throw ProofException(ERR_UNREADABLE)
    }

    /** Pemetaan orientasi EXIF -> matriks koreksi (sama dengan yang dipakai Glide). Null bila normal. */
    private fun matrixFor(orientation: Int): Matrix? {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> { m.postRotate(180f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(-90f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(-90f)
            else -> return null
        }
        return m
    }
}
