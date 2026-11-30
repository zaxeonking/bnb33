package com.bnbcemilan.app.data.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/** Menjalankan panggilan OkHttp di dispatcher IO, bisa dibatalkan, dan menerjemahkan semua kegagalan ke [ApiException]. */
internal class HttpCaller(
    private val client: OkHttpClient,
    private val json: Json = ApiJson.lenient,
) {
    private suspend fun execute(request: Request, using: OkHttpClient): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val call = using.newCall(request)
            val job = currentCoroutineContext()[Job]
            val handle = job?.invokeOnCompletion { cause -> if (cause != null) call.cancel() }
            try {
                call.execute().use { r -> r.code to (r.body?.string() ?: "") }
            } finally {
                handle?.dispose()
            }
        }

    /** Status 2xx -> [parse]; selain itu [ApiException] dengan pesan dari server. */
    suspend fun <T> send(request: Request, using: OkHttpClient = client, parse: (String) -> T): T {
        val (status, body) = try {
            execute(request, using)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw ApiErrors.fromThrowable(e)
        }
        if (status !in 200..299) throw ApiErrors.fromResponse(status, body, json)
        return try {
            parse(body)
        } catch (e: ApiException) {
            throw e
        } catch (e: Throwable) {
            throw ApiException(ApiErrors.MSG_PARSE, status, null, ApiException.Kind.PARSE, e)
        }
    }
}
