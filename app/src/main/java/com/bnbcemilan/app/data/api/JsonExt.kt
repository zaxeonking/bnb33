package com.bnbcemilan.app.data.api

import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/** Konfigurasi JSON. Parser LONGGAR: field tak dikenal diabaikan, angka boleh datang sebagai string. */
object ApiJson {
    val lenient: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    /** Untuk data lokal (DataStore). */
    val store: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }
}

internal fun JsonElement?.asStringOrNull(): String? {
    val p = this as? JsonPrimitive ?: return null
    return if (p is JsonNull) null else p.content
}

internal fun JsonElement?.asDoubleOrNull(): Double? {
    val d = asStringOrNull()?.trim()?.toDoubleOrNull() ?: return null
    return if (d.isNaN() || d.isInfinite()) null else d
}

internal fun JsonElement?.asLongOrNull(): Long? = asDoubleOrNull()?.let { Math.round(it) }

internal fun JsonElement?.asIntOrNull(): Int? = asLongOrNull()?.let {
    if (it > Int.MAX_VALUE || it < Int.MIN_VALUE) null else it.toInt()
}

/** true / "true" / 1 dianggap benar (server mengirim boolean, tapi jaga-jaga). */
internal fun JsonElement?.asBool(): Boolean =
    when (asStringOrNull()?.trim()?.lowercase(Locale.ROOT)) {
        "true", "1", "t", "yes" -> true
        else -> false
    }
