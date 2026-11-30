package com.bnbcemilan.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/** Salin teks ke papan klip lewat layanan sistem. false bila gagal. */
object Clipboard {
    fun copy(context: Context, label: String, text: String): Boolean = try {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (manager == null) {
            false
        } else {
            manager.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }
    } catch (e: Exception) {
        false
    }
}

/** Buka struk di WhatsApp. Tanpa WhatsApp, tautan wa.me dibuka di browser; tanpa browser, struk disalin. */
object WhatsApp {
    enum class Outcome { OPENED, COPIED, FAILED }

    fun open(context: Context, url: String, receipt: String): Outcome {
        if (Links.open(context, url)) return Outcome.OPENED
        return if (Clipboard.copy(context, "Struk pesanan", receipt)) Outcome.COPIED else Outcome.FAILED
    }
}
