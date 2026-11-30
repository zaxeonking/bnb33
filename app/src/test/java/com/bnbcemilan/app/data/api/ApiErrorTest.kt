package com.bnbcemilan.app.data.api

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class ApiErrorTest {
    @Test
    fun errorDanCodeDiambilDariBody() {
        val e = ApiErrors.fromResponse(409, """{"error":"Harga berubah. Silakan periksa keranjang.","code":"PRICE_CHANGED"}""")
        assertEquals("Harga berubah. Silakan periksa keranjang.", e.userMessage)
        assertEquals("PRICE_CHANGED", e.code)
        assertEquals(409, e.httpStatus)
    }

    @Test
    fun bodyTanpaCode() {
        val e = ApiErrors.fromResponse(403, """{"error":"Pemesanan tutup."}""")
        assertEquals("Pemesanan tutup.", e.userMessage)
        assertNull(e.code)
    }

    @Test
    fun bodyBukanJson_pesanUmum() {
        assertEquals("Permintaan gagal (kode 404).", ApiErrors.fromResponse(404, "<html>nope</html>").userMessage)
        assertEquals("Server sedang bermasalah (kode 502). Silakan coba lagi.", ApiErrors.fromResponse(502, "").userMessage)
    }

    @Test
    fun errorKosong_pesanUmum() {
        assertEquals("Permintaan gagal (kode 400).", ApiErrors.fromResponse(400, """{"error":"  "}""").userMessage)
    }

    @Test
    fun throwable_dipetakanKeJenisYangTepat() {
        assertEquals(ApiException.Kind.TIMEOUT, ApiErrors.fromThrowable(SocketTimeoutException()).kind)
        assertEquals(ApiErrors.MSG_TIMEOUT, ApiErrors.fromThrowable(SocketTimeoutException()).userMessage)
        assertEquals(ApiException.Kind.NETWORK, ApiErrors.fromThrowable(UnknownHostException()).kind)
        assertEquals(ApiException.Kind.NETWORK, ApiErrors.fromThrowable(IOException("x")).kind)
        assertEquals(ApiErrors.MSG_NETWORK, ApiErrors.fromThrowable(IOException("x")).userMessage)
        assertEquals(ApiException.Kind.PARSE, ApiErrors.fromThrowable(SerializationException("x")).kind)
        assertEquals(ApiException.Kind.SERVER, ApiErrors.fromThrowable(RuntimeException("x")).kind)
    }

    @Test
    fun apiException_tidakDibungkusLagi() {
        val original = ApiException("pesan", 500)
        assertSame(original, ApiErrors.fromThrowable(original))
    }
}
