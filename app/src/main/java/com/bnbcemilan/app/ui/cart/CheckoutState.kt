package com.bnbcemilan.app.ui.cart

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.graphics.Bitmap
import com.bnbcemilan.app.data.ProofImage
import com.bnbcemilan.app.data.QrisImage
import com.bnbcemilan.app.data.api.OrderItemRequest
import com.bnbcemilan.app.domain.DynamicQris
import com.bnbcemilan.app.data.api.ApiErrors
import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.api.BnbApi
import com.bnbcemilan.app.data.repo.CatalogRepo
import com.bnbcemilan.app.data.store.CartStore
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.data.store.ProfileStore
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.Checkout
import com.bnbcemilan.app.domain.Kelas
import com.bnbcemilan.app.domain.PayMethod
import com.bnbcemilan.app.domain.PaySummary
import com.bnbcemilan.app.domain.PendingOrder
import com.bnbcemilan.app.domain.Payment
import com.bnbcemilan.app.domain.PickupMethod
import com.bnbcemilan.app.domain.Receipt
import com.bnbcemilan.app.domain.model.CartLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Langkah di tab Keranjang (setara `view` di web: cart | skeleton | checkout | success). */
enum class CartStep { CART, SKELETON, CHECKOUT, SUCCESS }

/** Kolom yang digulir/difokuskan saat validasi gagal. */
enum class ScrollTarget { NAME, KELAS, PAYMENT, CASH, PROOF }

data class ScrollRequest(val target: ScrollTarget, val serial: Long)

/** QRIS dinamis untuk satu isi keranjang ([key]). */
data class QrisUi(val key: String, val status: QrisStatus)

sealed interface QrisStatus {
    data object Loading : QrisStatus
    class Ready(val bitmap: Bitmap) : QrisStatus
    data class Blocked(val message: String) : QrisStatus
    data object Failed : QrisStatus
}

/** Isi layar sukses. [receipt]/[waUrl] dipakai ulang oleh tombol "Buka WhatsApp Lagi" & "Salin Struk". */
data class SuccessInfo(
    val name: String,
    val pay: PaySummary,
    val receipt: String,
    val waUrl: String,
)

/** Kejadian sekali-jalan yang ditangani AppRoot (selalu tampil di komposisi, tab apa pun yang aktif). */
sealed interface CheckoutEvent {
    data class Toast(val text: String, val ms: Long = 1800L) : CheckoutEvent
    data class OpenWhatsApp(val url: String, val receipt: String) : CheckoutEvent
    data object ServerLocked : CheckoutEvent
}

/**
 * State form checkout. Hidup di [com.bnbcemilan.app.AppContainer] (bukan di komposisi) supaya data form,
 * foto bukti, dan pengiriman yang sedang berjalan selamat dari pindah tab & rotasi layar.
 * Pengiriman memakai [scope] milik aplikasi: pindah tab tidak membatalkan permintaan yang sudah dikirim
 * (mencegah pesanan tersimpan di server tapi hasilnya hilang di aplikasi).
 */
@Stable
class CheckoutState(
    private val api: BnbApi,
    private val cartStore: CartStore,
    private val orderStore: OrderStore,
    private val profileStore: ProfileStore,
    private val catalogRepo: CatalogRepo,
    private val scope: CoroutineScope,
    private val appContext: Context,
    /** Dipanggil (di scope aplikasi) setelah pesanan tercatat: notifikasi awal, izin notifikasi, sinkron status. */
    private val onOrderPlaced: suspend (StoredOrder) -> Unit = {},
) {
    var step by mutableStateOf(CartStep.CART)
        private set

    // ---- isi form
    var name by mutableStateOf("")
    var kelas by mutableStateOf("")
        private set
    var pickup by mutableStateOf(PickupMethod.SELF)
    var note by mutableStateOf("")

    // Nama & kelas bawaan dari Profil: mengisi form selama belum diubah pelanggan di form ini.
    // Bila pelanggan sudah mengganti isinya, perubahan profil berikutnya tidak menimpanya.
    private var autoName = ""
    private var autoKelas = ""

    init {
        scope.launch {
            profileStore.profile.collect { p ->
                if (name == autoName) name = p.name
                if (kelas == autoKelas && (p.kelas.isEmpty() || Kelas.isValid(p.kelas))) kelas = p.kelas
                autoName = p.name
                autoKelas = p.kelas
            }
        }
    }

    // ---- pembayaran
    var payMethod by mutableStateOf<PayMethod?>(null)
        private set
    var cashMode by mutableStateOf<Payment.CashMode?>(null)
        private set
    var cashChoice by mutableStateOf<Long?>(null)
        private set
    var cashCustomMode by mutableStateOf(false)
        private set
    var cashCustom by mutableStateOf("")
        private set
    var proof by mutableStateOf<ProofImage.Result?>(null)
        private set
    var proofBusy by mutableStateOf(false)
        private set
    private var proofUri: Uri? = null
    private var proofShrunk = false

    var qris by mutableStateOf<QrisUi?>(null)
        private set
    private var qrisJob: Job? = null

    // Id pesanan yang sedang dicoba kirim (v20). Dipakai lagi saat dicoba ulang dengan isi yang sama,
    // dibuang setelah berhasil atau bila isi pesanan berubah (lihat Checkout.pendingFor).
    @Volatile
    private var pending: PendingOrder? = null

    // ---- keadaan layar
    var keypadOpen by mutableStateOf(false)
    var submitting by mutableStateOf(false)
        private set
    var success by mutableStateOf<SuccessInfo?>(null)
        private set

    // ---- galat per kolom
    var nameError by mutableStateOf(false)
        private set
    var kelasError by mutableStateOf<String?>(null)
        private set
    var methodError by mutableStateOf(false)
        private set
    var cashError by mutableStateOf<String?>(null)
        private set
    var proofError by mutableStateOf(false)
        private set

    var scrollRequest by mutableStateOf<ScrollRequest?>(null)
        private set
    private var scrollSerial = 0L

    private val eventChannel = Channel<CheckoutEvent>(Channel.BUFFERED)
    val events: Flow<CheckoutEvent> = eventChannel.receiveAsFlow()

    private fun emit(event: CheckoutEvent) {
        eventChannel.trySend(event)
    }

    private fun toast(text: String, ms: Long = 1800L) = emit(CheckoutEvent.Toast(text, ms))

    /** Untuk layar: tampilkan toast lewat jalur yang sama dengan kejadian checkout lain. */
    fun showMessage(text: String, ms: Long = 1800L) = toast(text, ms)

    // ------------------------------------------------------------------ navigasi

    fun showCart() {
        step = CartStep.CART
        keypadOpen = false
    }

    /** "Lanjut Pesan": tampilkan kerangka dulu (UI memanggil [finishSkeleton] setelah ±0,75 dtk). */
    fun goCheckout() {
        nameError = false
        kelasError = null
        methodError = false
        cashError = null
        proofError = false
        keypadOpen = false
        step = CartStep.SKELETON
        // Buka ulang Detail Pesanan = coba buat QRIS lagi bila sebelumnya gagal/ditahan.
        if (qris?.status !is QrisStatus.Ready) resetQris()
    }

    fun finishSkeleton() {
        if (step == CartStep.SKELETON) step = CartStep.CHECKOUT
    }

    /** Dipanggil saat layar Keranjang meninggalkan komposisi (pindah tab): seperti menutup panel di web. */
    fun onLeave() {
        keypadOpen = false
        if (!submitting && step != CartStep.CART) step = CartStep.CART
    }

    // ------------------------------------------------------------------ keyboard kelas

    fun openKeypad() {
        if (step == CartStep.CHECKOUT && !keypadOpen) keypadOpen = true
    }

    fun closeKeypad() {
        keypadOpen = false
    }

    fun kelasPress(key: String) {
        kelas = Kelas.press(kelas, key)
        kelasError = null
    }

    fun kelasDelete() {
        kelas = Kelas.delete(kelas)
        kelasError = null
    }

    /** "Selesai": tutup keypad; kelas yang belum lengkap/tidak ada langsung diberi tahu. */
    fun kelasDone() {
        keypadOpen = false
        if (kelas.isNotEmpty()) kelasError = Kelas.errorFor(kelas)
    }

    // ------------------------------------------------------------------ pembayaran

    fun selectMethod(method: PayMethod) {
        payMethod = method
        methodError = false
    }

    fun selectCashMode(mode: Payment.CashMode) {
        cashMode = mode
        cashError = null
    }

    fun selectCashAmount(amount: Long) {
        cashCustomMode = false
        cashChoice = amount
        cashError = null
    }

    fun selectCashCustom() {
        cashCustomMode = true
        cashChoice = null
        cashError = null
    }

    fun updateCashCustom(text: String) {
        cashCustom = text.filter { it in '0'..'9' || it == '.' || it == ',' || it == ' ' }
        cashError = null
    }

    /** Nominal uang yang dipilih/diketik; null bila belum ada. */
    fun cashReceived(): Long? = if (cashCustomMode) Payment.parseMoney(cashCustom) else cashChoice

    /** Total berubah (katalog diperbarui): pilihan pecahan lama tidak berlaku lagi. */
    fun syncCashChoice(total: Long) {
        val normalized = Checkout.normalizeCashChoice(cashChoice, cashCustomMode, total)
        if (normalized != cashChoice) cashChoice = normalized
    }

    fun pickProof(uri: Uri) {
        if (proofBusy) return
        proofBusy = true
        scope.launch {
            try {
                val result = ProofImage.prepare(appContext, uri)
                proof = result
                proofUri = uri
                proofShrunk = false
                proofError = false
            } catch (e: ProofImage.ProofException) {
                toast(e.message ?: ProofImage.ERR_UNREADABLE, 4000L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                toast(ProofImage.ERR_UNREADABLE, 4000L)
            } finally {
                proofBusy = false
            }
        }
    }

    /** Penanda isi keranjang: QRIS dibuat ulang hanya bila isi atau totalnya berubah. */
    fun qrisKey(lines: List<CartLine>): String =
        lines.joinToString("|") { "${it.product.id}:${it.option?.id}:${it.qty}" } + "=" + lines.sumOf { it.subtotal }

    /** Minta QRIS bernominal ke server untuk isi keranjang ini (sekali per isi). */
    fun ensureQris(lines: List<CartLine>) {
        if (lines.isEmpty()) return
        val key = qrisKey(lines)
        if (qris?.key == key) return
        val total = lines.sumOf { it.subtotal }
        val items = lines.map {
            OrderItemRequest(it.product.id, it.baseName, it.variantText.ifEmpty { null }, it.option?.id, it.qty, it.unitPrice, it.subtotal)
        }
        qrisJob?.cancel()
        qris = QrisUi(key, QrisStatus.Loading)
        qrisJob = scope.launch {
            var reload = false
            val status = try {
                val outcome = try {
                    val r = api.postQris(items)
                    reload = r.total != total
                    DynamicQris.fromResponse(total, r.total, r.qris)
                } catch (e: ApiException) {
                    reload = e.httpStatus == 409
                    DynamicQris.fromError(e.httpStatus, e.userMessage)
                }
                when (outcome) {
                    is DynamicQris.Outcome.Ready -> QrisStatus.Ready(QrisImage.draw(outcome.text, total))
                    is DynamicQris.Outcome.Blocked -> QrisStatus.Blocked(outcome.message)
                    DynamicQris.Outcome.Failed -> QrisStatus.Failed
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                QrisStatus.Failed
            }
            ensureActive() // keranjang sudah berubah: buang hasil lama
            qris = QrisUi(key, status)
            if (reload) catalogRepo.refresh()
        }
    }

    private fun resetQris() {
        qrisJob?.cancel()
        qrisJob = null
        qris = null
    }

    fun clearProof() {
        proof = null
        proofUri = null
        proofShrunk = false
    }

    private fun resetPayment() {
        resetQris()
        proof = null
        proofUri = null
        proofShrunk = false
        proofBusy = false
        payMethod = null
        cashMode = null
        cashChoice = null
        cashCustomMode = false
        cashCustom = ""
        methodError = false
        cashError = null
        proofError = false
    }

    // ------------------------------------------------------------------ kirim

    /** Dipanggil UI setelah permintaan gulir ditangani, supaya tidak terulang saat form tampil lagi. */
    fun consumeScrollRequest() {
        scrollRequest = null
    }

    private fun requestScroll(target: ScrollTarget) {
        scrollSerial++
        scrollRequest = ScrollRequest(target, scrollSerial)
    }

    /** true bila semua kolom benar. Menandai kolom yang salah dan meminta UI menggulir ke yang pertama. */
    private fun validate(total: Long): Boolean {
        val errors = Checkout.validate(name, kelas, payMethod, cashMode, cashReceived(), total, proof != null)
        nameError = errors.name
        kelasError = errors.kelas
        methodError = errors.method
        cashError = errors.cash
        proofError = errors.proof
        if (payMethod == PayMethod.QRIS && proofBusy) {
            toast("Foto bukti sedang diproses, tunggu sebentar.")
            requestScroll(ScrollTarget.PROOF)
            return false
        }
        when {
            errors.name -> requestScroll(ScrollTarget.NAME)
            errors.kelas != null -> requestScroll(ScrollTarget.KELAS)
            errors.method -> requestScroll(ScrollTarget.PAYMENT)
            errors.cash != null -> requestScroll(ScrollTarget.CASH)
            errors.proof -> requestScroll(ScrollTarget.PROOF)
        }
        return !errors.any
    }

    /** Periksa isi form tanpa mengirim (dipakai geser-untuk-memesan sebelum konfirmasi). Kolom salah ditandai. */
    fun validateForm(lines: List<CartLine>): Boolean {
        if (submitting || lines.isEmpty() || step != CartStep.CHECKOUT) return false
        keypadOpen = false
        return validate(lines.sumOf { it.subtotal })
    }

    /** "PESAN SEKARANG". [lines] = isi keranjang saat ini (sama dengan yang ditampilkan di layar). */
    fun submit(lines: List<CartLine>) {
        if (submitting || lines.isEmpty() || step != CartStep.CHECKOUT) return
        val total = lines.sumOf { it.subtotal }
        keypadOpen = false
        if (!validate(total)) return

        val method = payMethod ?: return
        val mode = cashMode
        val received = cashReceived()
        val payment = Checkout.paymentRequest(method, mode, received, proof?.base64) ?: return
        val nameValue = name.trim()
        val kelasValue = kelas.trim()
        val noteValue = note.trim()
        val pickupValue = pickup
        val request = Checkout.buildRequest(nameValue, kelasValue, pickupValue, noteValue, lines, total, payment)

        // Id pesanan dari perangkat: kirim ulang dengan isi yang sama tidak membuat pesanan kedua.
        val attempt = Checkout.pendingFor(pending, request)
        pending = attempt
        val outgoing = request.copy(orderId = attempt.id)

        submitting = true
        scope.launch {
            try {
                val result = api.postOrder(outgoing)
                pending = null
                onSuccess(result, method, mode, received, nameValue, kelasValue, noteValue, pickupValue, lines, total)
            } catch (e: CancellationException) {
                submitting = false
                throw e
            } catch (e: Throwable) {
                submitting = false
                onFailure(ApiErrors.fromThrowable(e))
            }
        }
    }

    private suspend fun onSuccess(
        result: com.bnbcemilan.app.data.api.OrderResult,
        method: PayMethod,
        mode: Payment.CashMode?,
        received: Long?,
        nameValue: String,
        kelasValue: String,
        noteValue: String,
        pickupValue: PickupMethod,
        lines: List<CartLine>,
        total: Long,
    ) {
        val summary = Checkout.summarize(method, mode, total, received, result)

        // 1) Catat pesanan di perangkat (tab Pesanan memantau statusnya lewat StatusSync).
        val stored = Checkout.storedOrder(result, nameValue, pickupValue, total, lines, System.currentTimeMillis(), method)
        try {
            orderStore.add(stored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Pesanan sudah tersimpan di server; gagal mencatat lokal tidak boleh menghentikan alur.
        }

        // 1b) Notifikasi awal + sinkron status; tidak menunda layar sukses dan tidak boleh menggagalkan alur.
        scope.launch {
            try {
                onOrderPlaced(stored)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // abaikan: sinkron berkala akan menyusul
            }
        }

        // 2) Struk WhatsApp (dibangun sebelum keranjang dikosongkan).
        val receipt = Receipt.build(
            name = nameValue,
            kelas = kelasValue,
            pickup = pickupValue.label,
            note = noteValue,
            lines = lines,
            total = total,
            payment = Checkout.receiptPayment(summary),
        )
        val url = Receipt.whatsappUrl(receipt)
        emit(CheckoutEvent.OpenWhatsApp(url, receipt))

        // 3) Layar sukses lebih dulu, baru keranjang dikosongkan (agar penjaga "keranjang kosong" tidak menimpa).
        success = SuccessInfo(nameValue, summary, receipt, url)
        step = CartStep.SUCCESS
        note = ""
        resetPayment()
        submitting = false
        try {
            cartStore.clear()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keranjang tersisa akan dibersihkan pengguna; pesanan sudah masuk.
        }
    }

    private fun onFailure(e: ApiException) {
        when {
            // 413: bukti terlalu besar -> kompres ulang lebih kecil dari foto yang sama (sekali).
            e.httpStatus == 413 && proofUri != null && !proofShrunk -> shrinkProof(e.userMessage)
            // Koneksi putus -> pesan khusus (pesanan mungkin sudah tersimpan; id sama dipakai saat diulang).
            // 429 -> toast lebih lama supaya sempat dibaca.
            else -> toast(Checkout.failureMessage(e), Checkout.failureToastMs(e))
        }
        if (e.httpStatus == 403) emit(CheckoutEvent.ServerLocked) // pada endpoint ini 403 = Night Lock
        if (Checkout.isCatalogChanged(e.code)) {
            // Harga/menu berubah di server: muat katalog terbaru lalu kembali ke keranjang agar total benar.
            scope.launch {
                catalogRepo.refresh()
                if (step == CartStep.CHECKOUT || step == CartStep.SKELETON) showCart()
            }
        }
    }

    private fun shrinkProof(serverMessage: String) {
        val uri = proofUri ?: return toast(serverMessage, 4500L)
        proofShrunk = true
        proofBusy = true
        scope.launch {
            try {
                proof = ProofImage.prepare(appContext, uri, Checkout.SHRUNK_PROOF_BYTES)
                toast("Bukti dikecilkan. Tekan Pesan Sekarang sekali lagi.", 4500L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                toast(serverMessage, 4500L)
            } finally {
                proofBusy = false
            }
        }
    }
}
