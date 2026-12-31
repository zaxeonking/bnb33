package com.bnbcemilan.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.domain.QrCode

/** Gambar QR dinamis + nama toko + nominal (sama dengan drawQris di web). */
object QrisImage {
    private const val SCALE = 10
    private const val QUIET = 4 * SCALE
    private const val CAPTION = 90

    fun draw(qris: String, total: Long): Bitmap {
        val matrix = QrCode.make(qris)
        val side = matrix.size * SCALE + QUIET * 2
        val bitmap = Bitmap.createBitmap(side, side + CAPTION, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val black = Paint().apply { color = Color.BLACK }
        matrix.forEachIndexed { y, row ->
            row.forEachIndexed { x, dark ->
                if (dark) {
                    val left = (QUIET + x * SCALE).toFloat()
                    val top = (QUIET + y * SCALE).toFloat()
                    canvas.drawRect(left, top, left + SCALE, top + SCALE, black)
                }
            }
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        text.textSize = 30f
        canvas.drawText("B&B CemiLan", side / 2f, side + 24f, text)
        text.textSize = 36f
        canvas.drawText(Money.formatRp(total), side / 2f, side + 68f, text)
        return bitmap
    }
}
