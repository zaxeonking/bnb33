package com.bnbcemilan.app.data.store

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bnbcemilan.app.domain.CartRules
import com.bnbcemilan.app.domain.Catalog
import com.bnbcemilan.app.domain.model.CartEntry
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** Keranjang lokal. Nama & harga tidak disimpan: dibaca dari katalog terbaru. */
class CartStore(dataStore: DataStore<Preferences>, json: Json) {
    private val store = JsonListStore(dataStore, "bnbcemilan_cart_v1", StoredCartEntry.serializer(), json)

    val entries: Flow<List<CartEntry>> = store.flow.map { list -> list.map { it.toDomain() } }

    suspend fun update(transform: (List<CartEntry>) -> List<CartEntry>) {
        store.update { stored -> transform(stored.map { it.toDomain() }).map { it.toStored() } }
    }

    /** true bila berhasil ditambahkan (variasi wajib valid, produk tidak habis, batas baris/qty). */
    suspend fun add(catalog: Catalog, productId: String, optionId: String?): Boolean {
        var ok = false
        update { cur ->
            val next = CartRules.add(catalog, cur, productId, optionId)
            if (next != null) ok = true
            next ?: cur
        }
        return ok
    }

    suspend fun inc(key: String) = update { CartRules.inc(it, key) }
    suspend fun dec(key: String) = update { CartRules.dec(it, key) }
    suspend fun remove(key: String) = update { CartRules.remove(it, key) }
    suspend fun clear() = update { emptyList() }

    /**
     * Buang item yang produknya hilang/habis atau variasinya tak valid (dipanggil setelah katalog dimuat).
     * Mengembalikan jumlah baris yang dibuang (0 = tidak ada), untuk pemberitahuan sekali.
     */
    suspend fun sanitize(catalog: Catalog): Int {
        var dropped = 0
        update { cur ->
            val next = CartRules.sanitize(catalog, cur)
            dropped = cur.size - next.size
            next
        }
        return dropped
    }
}

/** Riwayat pesanan lokal (maks 20). */
class OrderStore(dataStore: DataStore<Preferences>, json: Json) {
    private val store = JsonListStore(dataStore, "bnbcemilan_orders_v1", StoredOrder.serializer(), json)

    val orders: Flow<List<StoredOrder>> = store.flow

    /** Isi saat ini (sekali baca), untuk sinkron status. */
    suspend fun snapshot(): List<StoredOrder> = orders.first()

    suspend fun add(order: StoredOrder) = store.update { OrderRules.add(it, order) }
    suspend fun update(transform: (List<StoredOrder>) -> List<StoredOrder>) = store.update(transform)

    /** Hapus seluruh riwayat pesanan di perangkat ini (data di server tidak berubah). */
    suspend fun clear() = store.update { emptyList() }
}

/** Notifikasi dalam app (maks 100, anti-duplikat per id; status pesanan + pengumuman dari server). */
class NotifStore(private val dataStore: DataStore<Preferences>, json: Json) {
    private val store = JsonListStore(dataStore, "bnbcemilan_notifs_v1", StoredNotif.serializer(), json)

    val notifs: Flow<List<StoredNotif>> = store.flow
    val unreadCount: Flow<Int> = store.flow.map { NotifRules.unreadCount(it) }

    suspend fun snapshot(): List<StoredNotif> = notifs.first()

    suspend fun push(notif: StoredNotif) = store.update { NotifRules.push(it, notif) }

    /** true bila notifikasi baru benar-benar ditambahkan (id belum ada); false bila duplikat. */
    suspend fun pushIfNew(notif: StoredNotif): Boolean {
        var added = false
        store.update { cur ->
            if (cur.any { it.id == notif.id }) {
                cur
            } else {
                added = true
                NotifRules.push(cur, notif)
            }
        }
        return added
    }
    suspend fun markRead(id: String) = store.update { NotifRules.markRead(it, id) }
    suspend fun markAllRead() = store.update { NotifRules.markAllRead(it) }
    /**
     * Hapus satu notifikasi (geser kiri/kanan). Id dicatat sebagai "sudah dihapus" supaya sinkron kotak masuk
     * server (v25) tidak memunculkannya lagi.
     */
    suspend fun remove(id: String) {
        store.update { cur -> cur.filterNot { it.id == id } }
        dataStore.edit { prefs ->
            val ids = (prefs[dismissedKey] ?: "").split('\n').filter { it.isNotBlank() && it != id } + id
            prefs[dismissedKey] = ids.takeLast(MAX_DISMISSED).joinToString("\n")
        }
    }

    /** Gabungkan notifikasi dari server (lihat [NotifRules.mergeInbox]); mengembalikan ringkasannya. */
    suspend fun mergeInbox(incoming: List<StoredNotif>): InboxMerge {
        val since = sinceTs()
        val dismissed = dismissedIds()
        var result = InboxMerge(emptyList(), 0, 0, "")
        store.update { cur ->
            result = NotifRules.mergeInbox(cur, incoming, since, dismissed)
            result.list
        }
        return result
    }

    private val dismissedKey = stringPreferencesKey("notif_dismissed_ids")
    private val sinceKey = longPreferencesKey("notif_inbox_since")

    private suspend fun dismissedIds(): Set<String> =
        dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { (it[dismissedKey] ?: "").split('\n').filter { s -> s.isNotBlank() }.toSet() }
            .first()

    /** Waktu app pertama kali menyinkronkan kotak masuk di perangkat ini (diisi sekali). Yang lebih lama = riwayat. */
    private suspend fun sinceTs(): Long {
        val existing = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it[sinceKey] ?: 0L }
            .first()
        if (existing > 0L) return existing
        val now = System.currentTimeMillis()
        dataStore.edit { if ((it[sinceKey] ?: 0L) == 0L) it[sinceKey] = now }
        return now
    }

    private companion object {
        const val MAX_DISMISSED = 300
    }
}

/** Preferensi kecil. Flag intro "sudah tampil" sengaja TIDAK disimpan (per proses, seperti web). */
class PrefStore(private val dataStore: DataStore<Preferences>) {
    private val askedKey = booleanPreferencesKey("notif_permission_asked")

    val notifPermissionAsked: Flow<Boolean> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[askedKey] ?: false }

    suspend fun setNotifPermissionAsked() {
        dataStore.edit { it[askedKey] = true }
    }

    private val pushSigKey = stringPreferencesKey("push_registered_sig")

    /** Tanda pendaftaran FCM terakhir yang berhasil (token + id pesanan aktif); kosong = belum pernah. */
    suspend fun pushSignature(): String =
        dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it[pushSigKey] ?: "" }
            .first()

    suspend fun setPushSignature(value: String) {
        dataStore.edit { it[pushSigKey] = value }
    }
}

/** Data diri bawaan (nama & kelas), disimpan hanya di perangkat. Mengisi form checkout otomatis. */
data class UserProfile(val name: String = "", val kelas: String = "")

class ProfileStore(private val dataStore: DataStore<Preferences>) {
    private val nameKey = stringPreferencesKey("profile_name")
    private val kelasKey = stringPreferencesKey("profile_kelas")

    val profile: Flow<UserProfile> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { UserProfile(name = it[nameKey] ?: "", kelas = it[kelasKey] ?: "") }

    suspend fun save(name: String, kelas: String) {
        dataStore.edit {
            it[nameKey] = name
            it[kelasKey] = kelas
        }
    }
}
