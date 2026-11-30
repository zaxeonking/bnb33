package com.bnbcemilan.app.data.api

import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Kesalahan panggilan API. [userMessage] siap ditampilkan apa adanya ke pelanggan.
 * [code] = field `code` dari server (mis. PRICE_CHANGED, MENU_CHANGED, MENU_UNAVAILABLE).
 */
class ApiException(
    val userMessage: String,
    val httpStatus: Int = 0,
    val code: String? = null,
    val kind: Kind = Kind.SERVER,
    cause: Throwable? = null,
) : Exception(userMessage, cause) {
    enum class Kind { NETWORK, TIMEOUT, SERVER, PARSE }
}

object ApiErrors {
    const val MSG_NETWORK = "Periksa koneksi internet Anda lalu coba lagi."
    const val MSG_TIMEOUT = "Koneksi terlalu lama. Silakan coba lagi."
    const val MSG_PARSE = "Data dari server tidak bisa dibaca. Silakan coba lagi."
    const val MSG_UNKNOWN = "Terjadi kesalahan. Silakan coba lagi."

    /** Ambil `error` + `code` dari body JSON; bila tak ada, pesan umum menurut status HTTP. */
    fun fromResponse(status: Int, body: String, json: Json = ApiJson.lenient): ApiException {
        var message: String? = null
        var code: String? = null
        try {
            val obj = json.parseToJsonElement(body) as? JsonObject
            message = obj?.get("error").asStringOrNull()?.takeIf { it.isNotBlank() }
            code = obj?.get("code").asStringOrNull()?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            // body bukan JSON -> pakai pesan umum
        }
        val text = message ?: if (status >= 500) {
            "Server sedang bermasalah (kode $status). Silakan coba lagi."
        } else {
            "Permintaan gagal (kode $status)."
        }
        return ApiException(text, status, code, ApiException.Kind.SERVER)
    }

    fun fromThrowable(t: Throwable): ApiException = when (t) {
        is ApiException -> t
        is InterruptedIOException -> ApiException(MSG_TIMEOUT, 0, null, ApiException.Kind.TIMEOUT, t)
        is IOException -> ApiException(MSG_NETWORK, 0, null, ApiException.Kind.NETWORK, t)
        is SerializationException, is IllegalArgumentException, is IllegalStateException ->
            ApiException(MSG_PARSE, 0, null, ApiException.Kind.PARSE, t)
        else -> ApiException(MSG_UNKNOWN, 0, null, ApiException.Kind.SERVER, t)
    }
}
