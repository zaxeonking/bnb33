package com.bnbcemilan.app.data.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/** Versi baru yang tersedia: nomor build (versionCode), nama versi, dan tautan unduh APK. */
data class AppUpdate(val versionCode: Int, val versionName: String, val downloadUrl: String)

/**
 * Mengecek apakah ada APK yang lebih baru di GitHub Releases repo ini (tempat workflow `android-build.yml`
 * mengunggah APK). Nomor build dibaca dari catatan release ("versionCode: N" atau "(run #N)"), yang sama dengan
 * `BuildConfig.VERSION_CODE` APK itu. Semua kegagalan (offline, repo privat, format tak dikenal) = tidak ada
 * pembaruan: pelanggan tidak pernah melihat error dari pengecekan ini.
 */
class UpdateChecker(
    private val client: OkHttpClient,
    /** "pemilik/repo"; kosong = pengecekan nonaktif. */
    private val repo: String,
    private val currentVersionCode: Int,
) {
    suspend fun check(): AppUpdate? {
        if (repo.isBlank() || '/' !in repo) return null
        return try {
            withContext(Dispatchers.IO) {
                val request = Request.Builder()
                    .url("https://api.github.com/repos/$repo/releases?per_page=5")
                    .header("Accept", "application/vnd.github+json")
                    .build()
                val body = client.newCall(request).execute().use { r ->
                    if (!r.isSuccessful) return@withContext null
                    r.body?.string()
                } ?: return@withContext null
                parseNewest(body, currentVersionCode)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        }
    }

    companion object {
        private val CODE_PATTERNS = listOf(
            Regex("""versionCode\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE),
            Regex("""run\s*#(\d+)""", RegexOption.IGNORE_CASE),
        )

        /** Nomor build dari catatan release, atau null bila tidak ada. */
        fun codeFromNotes(notes: String): Int? {
            for (p in CODE_PATTERNS) {
                val n = p.find(notes)?.groupValues?.get(1)?.toIntOrNull()
                if (n != null) return n
            }
            return null
        }

        /** Dari daftar release (JSON GitHub): release terbaru yang punya APK dan nomor build lebih besar dari [current]. */
        fun parseNewest(json: String, current: Int): AppUpdate? {
            val list: JsonArray = Json.parseToJsonElement(json).jsonArray
            var best: AppUpdate? = null
            for (el in list) {
                val rel: JsonObject = el.jsonObject
                if (rel["draft"]?.jsonPrimitive?.contentOrNull == "true") continue
                val code = codeFromNotes(rel["body"]?.jsonPrimitive?.contentOrNull ?: "") ?: continue
                if (code <= current || code <= (best?.versionCode ?: 0)) continue
                val apk = rel["assets"]?.jsonArray
                    ?.map { it.jsonObject }
                    ?.firstOrNull { (it["name"]?.jsonPrimitive?.contentOrNull ?: "").endsWith(".apk", ignoreCase = true) }
                    ?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                val url = apk ?: rel["html_url"]?.jsonPrimitive?.contentOrNull ?: continue
                val name = (rel["tag_name"]?.jsonPrimitive?.contentOrNull ?: "").removePrefix("v")
                best = AppUpdate(code, name, url)
            }
            return best
        }
    }
}
