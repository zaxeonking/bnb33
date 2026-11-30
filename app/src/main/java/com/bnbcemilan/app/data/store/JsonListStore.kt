package com.bnbcemilan.app.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.bnbDataStoreDelegate: DataStore<Preferences> by preferencesDataStore(name = "bnb_store")

/** Satu DataStore untuk seluruh app (data kecil: keranjang, pesanan, notifikasi, preferensi). */
fun bnbDataStore(context: Context): DataStore<Preferences> = context.applicationContext.bnbDataStoreDelegate

/** Menyimpan satu daftar objek sebagai JSON di satu key. Data rusak -> daftar kosong (tidak crash). */
class JsonListStore<T>(
    private val dataStore: DataStore<Preferences>,
    name: String,
    serializer: KSerializer<T>,
    private val json: Json,
) {
    private val key = stringPreferencesKey(name)
    private val listSerializer = ListSerializer(serializer)

    val flow: Flow<List<T>> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { decode(it[key]) }

    suspend fun update(transform: (List<T>) -> List<T>) {
        dataStore.edit { prefs ->
            val next = transform(decode(prefs[key]))
            prefs[key] = json.encodeToString(listSerializer, next)
        }
    }

    private fun decode(text: String?): List<T> {
        if (text.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(listSerializer, text)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
