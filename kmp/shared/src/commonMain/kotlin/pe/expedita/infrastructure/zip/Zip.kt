package pe.expedita.infrastructure.zip

import pe.expedita.application.ErrorDeNegocio

/**
 * Zip mínimo y multiplataforma (sin dependencias): escribe con entradas STORED y lee STORED y DEFLATE.
 * Es lo único que hace falta para generar .docx y leer .xlsx.
 */
object Zip {
    private val TABLA_CRC = IntArray(256) { n ->
        var c = n
        repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
        c
    }

    fun crc32(datos: ByteArray): Int {
        var c = -1
        for (b in datos) c = TABLA_CRC[(c xor b.toInt()) and 0xFF] xor (c ushr 8)
        return c.inv()
    }

    private class Salida {
        var buf = ByteArray(1024)
        var n = 0
        private fun asegurar(extra: Int) {
            if (n + extra > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, n + extra))
        }

        fun u16(v: Int) {
            asegurar(2)
            buf[n++] = v.toByte()
            buf[n++] = (v ushr 8).toByte()
        }

        fun u32(v: Int) {
            u16(v and 0xFFFF)
            u16(v ushr 16)
        }

        fun bytes(b: ByteArray) {
            asegurar(b.size)
            b.copyInto(buf, n)
            n += b.size
        }

        fun resultado(): ByteArray = buf.copyOf(n)
    }

    /** Arma un zip con las entradas dadas (en orden), sin comprimir. */
    fun escribir(entradas: List<Pair<String, ByteArray>>): ByteArray {
        val o = Salida()
        val central = Salida()
        for ((nombre, datos) in entradas) {
            val nom = nombre.encodeToByteArray()
            val crc = crc32(datos)
            val desplazamiento = o.n
            o.u32(0x04034b50); o.u16(20); o.u16(0x0800); o.u16(0); o.u16(0); o.u16(0x21)
            o.u32(crc); o.u32(datos.size); o.u32(datos.size); o.u16(nom.size); o.u16(0)
            o.bytes(nom); o.bytes(datos)
            central.u32(0x02014b50); central.u16(20); central.u16(20); central.u16(0x0800); central.u16(0); central.u16(0); central.u16(0x21)
            central.u32(crc); central.u32(datos.size); central.u32(datos.size); central.u16(nom.size)
            central.u16(0); central.u16(0); central.u16(0); central.u16(0); central.u32(0); central.u32(desplazamiento)
            central.bytes(nom)
        }
        val inicioCentral = o.n
        o.bytes(central.resultado())
        o.u32(0x06054b50); o.u16(0); o.u16(0); o.u16(entradas.size); o.u16(entradas.size)
        o.u32(central.n); o.u32(inicioCentral); o.u16(0)
        return o.resultado()
    }

    private fun u16(b: ByteArray, p: Int) = (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8)
    private fun u32(b: ByteArray, p: Int) = u16(b, p) or (u16(b, p + 2) shl 16)

    private class Entrada(val nombre: String, val metodo: Int, val tamComprimido: Int, val tamReal: Int, val desplazamiento: Int)

    private fun directorio(z: ByteArray): List<Entrada> {
        var p = z.size - 22
        while (p >= 0 && u32(z, p) != 0x06054b50) p--
        if (p < 0) throw ErrorDeNegocio("El archivo no es un zip válido.")
        val total = u16(z, p + 10)
        var c = u32(z, p + 16)
        val out = ArrayList<Entrada>(total)
        repeat(total) {
            if (u32(z, c) != 0x02014b50) throw ErrorDeNegocio("El archivo no es un zip válido.")
            val metodo = u16(z, c + 10)
            val comp = u32(z, c + 20)
            val real = u32(z, c + 24)
            val nl = u16(z, c + 28)
            val el = u16(z, c + 30)
            val cl = u16(z, c + 32)
            val des = u32(z, c + 42)
            out.add(Entrada(z.decodeToString(c + 46, c + 46 + nl), metodo, comp, real, des))
            c += 46 + nl + el + cl
        }
        return out
    }

    /** Nombres de las entradas. */
    fun nombres(z: ByteArray): List<String> = directorio(z).map { it.nombre }

    /** Contenido descomprimido de las entradas cuyo nombre cumple [filtro] (las demás ni se tocan). */
    fun leer(z: ByteArray, filtro: (String) -> Boolean = { true }): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        for (e in directorio(z)) {
            if (!filtro(e.nombre)) continue
            val inicio = e.desplazamiento + 30 + u16(z, e.desplazamiento + 26) + u16(z, e.desplazamiento + 28)
            out[e.nombre] = when (e.metodo) {
                0 -> z.copyOfRange(inicio, inicio + e.tamComprimido)
                8 -> Inflate.inflar(z, inicio, e.tamReal)
                else -> throw ErrorDeNegocio("El zip usa una compresión no admitida.")
            }
        }
        return out
    }
}
