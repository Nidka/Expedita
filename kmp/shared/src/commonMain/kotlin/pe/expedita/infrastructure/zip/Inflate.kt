package pe.expedita.infrastructure.zip

import pe.expedita.application.ErrorDeNegocio

/** Descompresor DEFLATE (RFC 1951) en Kotlin puro, al estilo de `puff.c`. */
internal object Inflate {
    private val LONG_BASE = intArrayOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258)
    private val LONG_EXTRA = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0)
    private val DIST_BASE = intArrayOf(1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577)
    private val DIST_EXTRA = intArrayOf(0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13)
    private val ORDEN_CL = intArrayOf(16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15)

    private class Huffman(longitudes: IntArray, n: Int) {
        val cuenta = IntArray(16)
        val simbolo = IntArray(n)

        init {
            for (i in 0 until n) cuenta[longitudes[i]]++
            val desp = IntArray(16)
            for (l in 1 until 15) desp[l + 1] = desp[l] + cuenta[l]
            for (i in 0 until n) if (longitudes[i] != 0) simbolo[desp[longitudes[i]]++] = i
        }
    }

    private class Estado(val src: ByteArray, var pos: Int) {
        var bitBuf = 0
        var bitCnt = 0
        var out = ByteArray(1 shl 14)
        var n = 0

        fun bits(need: Int): Int {
            var v = bitBuf
            while (bitCnt < need) {
                if (pos >= src.size) throw ErrorDeNegocio("Datos comprimidos incompletos.")
                v = v or ((src[pos++].toInt() and 0xFF) shl bitCnt)
                bitCnt += 8
            }
            bitBuf = v ushr need
            bitCnt -= need
            return v and ((1 shl need) - 1)
        }

        fun poner(b: Int) {
            if (n == out.size) out = out.copyOf(out.size * 2)
            out[n++] = b.toByte()
        }

        fun decodificar(h: Huffman): Int {
            var code = 0
            var first = 0
            var index = 0
            for (len in 1..15) {
                code = code or bits(1)
                val count = h.cuenta[len]
                if (code - count < first) return h.simbolo[index + (code - first)]
                index += count
                first += count
                first = first shl 1
                code = code shl 1
            }
            throw ErrorDeNegocio("Datos comprimidos inválidos.")
        }
    }

    private val fijoLit: Huffman by lazy {
        val l = IntArray(288) { if (it < 144) 8 else if (it < 256) 9 else if (it < 280) 7 else 8 }
        Huffman(l, 288)
    }
    private val fijoDist: Huffman by lazy { Huffman(IntArray(30) { 5 }, 30) }

    fun inflar(src: ByteArray, desde: Int, tamEsperado: Int = 0): ByteArray {
        val s = Estado(src, desde)
        if (tamEsperado > 0) s.out = ByteArray(tamEsperado.coerceAtLeast(16))
        do {
            val ultimo = s.bits(1)
            when (s.bits(2)) {
                0 -> almacenado(s)
                1 -> codigos(s, fijoLit, fijoDist)
                2 -> dinamico(s)
                else -> throw ErrorDeNegocio("Datos comprimidos inválidos.")
            }
        } while (ultimo == 0)
        return s.out.copyOf(s.n)
    }

    private fun almacenado(s: Estado) {
        s.bitBuf = 0
        s.bitCnt = 0
        if (s.pos + 4 > s.src.size) throw ErrorDeNegocio("Datos comprimidos incompletos.")
        val len = (s.src[s.pos].toInt() and 0xFF) or ((s.src[s.pos + 1].toInt() and 0xFF) shl 8)
        s.pos += 4
        if (s.pos + len > s.src.size) throw ErrorDeNegocio("Datos comprimidos incompletos.")
        repeat(len) { s.poner(s.src[s.pos++].toInt()) }
    }

    private fun dinamico(s: Estado) {
        val nlen = s.bits(5) + 257
        val ndist = s.bits(5) + 1
        val ncode = s.bits(4) + 4
        val lengths = IntArray(320)
        for (i in 0 until ncode) lengths[ORDEN_CL[i]] = s.bits(3)
        val cl = Huffman(lengths.copyOf(19), 19)
        val todas = IntArray(nlen + ndist)
        var i = 0
        while (i < nlen + ndist) {
            val sym = s.decodificar(cl)
            if (sym < 16) {
                todas[i++] = sym
            } else {
                var prev = 0
                val rep: Int
                when (sym) {
                    16 -> {
                        if (i == 0) throw ErrorDeNegocio("Datos comprimidos inválidos.")
                        prev = todas[i - 1]
                        rep = 3 + s.bits(2)
                    }
                    17 -> rep = 3 + s.bits(3)
                    else -> rep = 11 + s.bits(7)
                }
                if (i + rep > nlen + ndist) throw ErrorDeNegocio("Datos comprimidos inválidos.")
                repeat(rep) { todas[i++] = prev }
            }
        }
        codigos(s, Huffman(todas.copyOfRange(0, nlen), nlen), Huffman(todas.copyOfRange(nlen, nlen + ndist), ndist))
    }

    private fun codigos(s: Estado, lit: Huffman, dist: Huffman) {
        while (true) {
            var sym = s.decodificar(lit)
            if (sym < 256) {
                s.poner(sym)
            } else if (sym == 256) {
                return
            } else {
                sym -= 257
                if (sym >= 29) throw ErrorDeNegocio("Datos comprimidos inválidos.")
                val len = LONG_BASE[sym] + s.bits(LONG_EXTRA[sym])
                val ds = s.decodificar(dist)
                if (ds >= 30) throw ErrorDeNegocio("Datos comprimidos inválidos.")
                val d = DIST_BASE[ds] + s.bits(DIST_EXTRA[ds])
                if (d > s.n) throw ErrorDeNegocio("Datos comprimidos inválidos.")
                repeat(len) { s.poner(s.out[s.n - d].toInt()) }
            }
        }
    }
}
