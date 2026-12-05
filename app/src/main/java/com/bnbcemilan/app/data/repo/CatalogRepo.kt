package com.bnbcemilan.app.data.repo

import com.bnbcemilan.app.data.api.ApiErrors
import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.api.BnbApi
import com.bnbcemilan.app.data.api.toCatalogData
import com.bnbcemilan.app.data.store.CartStore
import com.bnbcemilan.app.domain.Catalog
import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.domain.model.Product
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class CatalogStatus { LOADING, READY, ERROR }

data class CatalogState(
    val status: CatalogStatus = CatalogStatus.LOADING,
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val bestSellerReady: Boolean = false,
    val bestSellerFill: Boolean = false,
    /** Pesan siap tampil bila muat terakhir gagal (data lama tetap dipertahankan bila ada). */
    val error: String? = null,
    val refreshing: Boolean = false,
    val loadedAt: Long = 0L,
) {
    val catalog: Catalog get() = Catalog(products)
}

/**
 * Katalog: cache di memori saja (server mengirim no-store, web juga tidak menyimpan katalog).
 * [refresh] selalu ke jaringan; panggilan bersamaan diantrekan.
 */
class CatalogRepo(
    private val api: BnbApi,
    private val cartStore: CartStore,
) {
    private val _state = MutableStateFlow(CatalogState())
    val state: StateFlow<CatalogState> = _state.asStateFlow()
    private val mutex = Mutex()

    /**
     * Sinyal "ada item keranjang yang habis/tidak tersedia lalu dibuang". Item sudah dibuang & disimpan,
     * jadi sinyal ini muncul sekali per kejadian (CONFLATED: beberapa kejadian beruntun jadi satu toast).
     */
    private val droppedChannel = Channel<Unit>(Channel.CONFLATED)
    val cartDropped: Flow<Unit> = droppedChannel.receiveAsFlow()

    suspend fun refresh() {
        mutex.withLock {
            _state.update { it.copy(refreshing = true) }
            try {
                val data = api.getProducts().toCatalogData()
                _state.value = CatalogState(
                    status = CatalogStatus.READY,
                    products = data.products,
                    categories = data.categories,
                    bestSellerReady = data.bestSellerReady,
                    bestSellerFill = data.bestSellerFill,
                    error = null,
                    refreshing = false,
                    loadedAt = System.currentTimeMillis(),
                )
                if (cartStore.sanitize(Catalog(data.products)) > 0) droppedChannel.trySend(Unit)
            } catch (e: CancellationException) {
                _state.update { it.copy(refreshing = false) }
                throw e
            } catch (e: Exception) {
                val message = (e as? ApiException)?.userMessage ?: ApiErrors.MSG_NETWORK
                _state.update {
                    it.copy(
                        status = if (it.status == CatalogStatus.READY) CatalogStatus.READY else CatalogStatus.ERROR,
                        error = message,
                        refreshing = false,
                    )
                }
            }
        }
    }
}
