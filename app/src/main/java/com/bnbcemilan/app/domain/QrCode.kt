package com.bnbcemilan.app.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pembuat QR minimal (port js/qr.js): mode byte, koreksi galat M, versi 1-10 (s.d. 213 byte, cukup untuk QRIS).
 * [make] mengembalikan matriks [baris][kolom]; true = kotak hitam.
 */
object QrCode {
    private val ECC = intArrayOf(10, 16, 26, 18, 24, 16, 18, 22, 22, 26)
    private val BLOCKS = intArrayOf(1, 1, 1, 2, 2, 4, 4, 4, 5, 5)
    private val FINDER_LIKE = Regex("(?=10111010000|00001011101)")
    private val LONG_RUN = Regex("0{5,}|1{5,}")

    private val MASKS: List<(Int, Int) -> Int> = listOf(
        { x, y -> (x + y) % 2 },
        { _, y -> y % 2 },
        { x, _ -> x % 3 },
        { x, y -> (x + y) % 3 },
        { x, y -> (x / 3 + y / 2) % 2 },
        { x, y -> (x * y) % 2 + (x * y) % 3 },
        { x, y -> ((x * y) % 2 + (x * y) % 3) % 2 },
        { x, y -> ((x + y) % 2 + (x * y) % 3) % 2 },
    )

    private fun mul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11d)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun reedSolomon(data: IntArray, degree: Int): IntArray {
        val div = IntArray(degree)
        div[degree - 1] = 1
        var r = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                div[j] = mul(div[j], r)
                if (j + 1 < degree) div[j] = div[j] xor div[j + 1]
            }
            r = mul(r, 2)
        }
        val rem = IntArray(degree)
        for (b in data) {
            val f = b xor rem[0]
            rem.copyInto(rem, 0, 1, degree)
            rem[degree - 1] = 0
            for (i in 0 until degree) rem[i] = rem[i] xor mul(div[i], f)
        }
        return rem
    }

    /** Jumlah modul yang tersedia untuk data + ECC pada suatu versi. */
    private fun rawModules(v: Int): Int {
        var n = (16 * v + 128) * v + 64
        if (v >= 2) {
            val a = v / 7 + 2
            n -= (25 * a - 10) * a - 55
            if (v >= 7) n -= 36
        }
        return n
    }

    fun make(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        var v = 1
        var cap = 0
        while (v <= 10) {
            cap = rawModules(v) / 8 - ECC[v - 1] * BLOCKS[v - 1]
            if (4 + (if (v < 10) 8 else 16) + bytes.size * 8 <= cap * 8) break
            v++
        }
        require(v <= 10) { "Data QR terlalu panjang" }

        val bits = ArrayList<Int>(cap * 8)
        fun push(value: Int, len: Int) {
            for (i in len - 1 downTo 0) bits.add((value ushr i) and 1)
        }
        push(4, 4)
        push(bytes.size, if (v < 10) 8 else 16)
        bytes.forEach { push(it.toInt() and 0xff, 8) }
        push(0, min(4, cap * 8 - bits.size))
        push(0, (8 - bits.size % 8) % 8)
        var pad = 0xec
        while (bits.size < cap * 8) {
            push(pad, 8)
            pad = pad xor (0xec xor 0x11)
        }
        val data = IntArray(bits.size / 8) { i -> (0 until 8).fold(0) { acc, j -> (acc shl 1) or bits[i * 8 + j] } }

        // Bagi ke blok, tambah ECC, lalu selang-seling.
        val nb = BLOCKS[v - 1]
        val ne = ECC[v - 1]
        val raw = rawModules(v) / 8
        val shortCount = nb - raw % nb
        val shortData = raw / nb - ne
        var k = 0
        val blocks = (0 until nb).map { i ->
            val len = shortData + if (i < shortCount) 0 else 1
            data.copyOfRange(k, k + len).also { k += len }
        }
        val eccs = blocks.map { reedSolomon(it, ne) }
        val all = ArrayList<Int>(raw)
        for (i in 0..shortData) blocks.forEach { if (i < it.size) all.add(it[i]) }
        for (i in 0 until ne) eccs.forEach { all.add(it[i]) }

        val size = v * 4 + 17
        val m = Array(size) { BooleanArray(size) }
        val fixed = Array(size) { BooleanArray(size) }
        fun set(x: Int, y: Int, dark: Boolean) {
            m[y][x] = dark
            fixed[y][x] = true
        }

        for (i in 0 until size) {
            set(6, i, i % 2 == 0)
            set(i, 6, i % 2 == 0)
        }
        for ((cx, cy) in listOf(3 to 3, size - 4 to 3, 3 to size - 4)) {
            for (dy in -4..4) for (dx in -4..4) {
                val d = max(abs(dx), abs(dy))
                val x = cx + dx
                val y = cy + dy
                if (x in 0 until size && y in 0 until size) set(x, y, d != 2 && d != 4)
            }
        }
        if (v >= 2) {
            val n = v / 7 + 2
            val step = (v * 4 + 4 + (n * 2 - 2) - 1) / (n * 2 - 2) * 2
            val pos = mutableListOf(6)
            var p = size - 7
            while (pos.size < n) {
                pos.add(1, p)
                p -= step
            }
            for (i in pos.indices) for (j in pos.indices) {
                if ((i == 0 && j == 0) || (i == 0 && j == n - 1) || (i == n - 1 && j == 0)) continue
                for (dy in -2..2) for (dx in -2..2) set(pos[j] + dx, pos[i] + dy, max(abs(dx), abs(dy)) != 1)
            }
        }
        if (v >= 7) {
            var rem = v
            for (i in 0 until 12) rem = (rem shl 1) xor ((rem ushr 11) * 0x1f25)
            val info = (v shl 12) or rem
            for (i in 0 until 18) {
                val bit = (info ushr i) and 1 == 1
                val a = size - 11 + i % 3
                val b = i / 3
                set(a, b, bit)
                set(b, a, bit)
            }
        }
        fun format(mask: Int) {
            var rem = mask // level M = 00
            for (i in 0 until 10) rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
            val info = ((mask shl 10) or rem) xor 0x5412
            fun bit(i: Int) = (info ushr i) and 1 == 1
            for (i in 0..5) set(8, i, bit(i))
            set(8, 7, bit(6))
            set(8, 8, bit(7))
            set(7, 8, bit(8))
            for (i in 9 until 15) set(14 - i, 8, bit(i))
            for (i in 0 until 8) set(size - 1 - i, 8, bit(i))
            for (i in 8 until 15) set(8, size - 15 + i, bit(i))
            set(8, size - 8, true)
        }
        format(0) // pesan tempat dulu

        var n = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (i in 0 until size) for (j in 0 until 2) {
                val x = right - j
                val y = if (((right + 1) and 2) == 0) size - 1 - i else i
                if (!fixed[y][x] && n < all.size * 8) {
                    m[y][x] = (all[n ushr 3] ushr (7 - (n and 7))) and 1 == 1
                    n++
                }
            }
            right -= 2
        }

        // Coba 8 pola mask, pilih yang paling mudah dipindai (skor penalti terendah).
        fun flip(mask: Int) {
            for (y in 0 until size) for (x in 0 until size) {
                if (!fixed[y][x] && MASKS[mask](x, y) == 0) m[y][x] = !m[y][x]
            }
        }
        fun penalty(): Int {
            var score = 0
            var dark = 0
            val lines = (0 until size).map { y -> String(CharArray(size) { x -> if (m[y][x]) '1' else '0' }) } +
                (0 until size).map { x -> String(CharArray(size) { y -> if (m[y][x]) '1' else '0' }) }
            for (s in lines) {
                for (run in LONG_RUN.findAll(s)) score += run.value.length - 2
                score += 40 * FINDER_LIKE.findAll(s).count()
            }
            for (y in 0 until size) for (x in 0 until size) {
                if (m[y][x]) dark++
                if (x > 0 && y > 0 && m[y][x] == m[y][x - 1] && m[y][x] == m[y - 1][x] && m[y][x] == m[y - 1][x - 1]) score += 3
            }
            return score + 10 * (abs(dark * 20 - size * size * 10) / (size * size))
        }
        var best = 0
        var low = Int.MAX_VALUE
        for (mask in 0 until 8) {
            flip(mask)
            format(mask)
            val p = penalty()
            if (p < low) {
                low = p
                best = mask
            }
            flip(mask) // kembalikan
        }
        flip(best)
        format(best)
        return m
    }
}
