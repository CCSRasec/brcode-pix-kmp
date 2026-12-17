package dev.ccsrasec.brcode.domain.emv

/**
 * CRC-16/CCITT-FALSE (polinômio 0x1021, valor inicial 0xFFFF, sem reflexão e sem XOR final),
 * o algoritmo exigido no campo 63 do BR Code.
 */
object Crc16Ccitt {
    private const val POLYNOMIAL = 0x1021
    private const val INITIAL = 0xFFFF

    fun compute(bytes: ByteArray): Int {
        var crc = INITIAL
        for (byte in bytes) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc =
                    if (crc and 0x8000 != 0) {
                        (crc shl 1) xor POLYNOMIAL
                    } else {
                        crc shl 1
                    }
                crc = crc and 0xFFFF
            }
        }
        return crc
    }

    fun hex(text: String): String =
        compute(text.encodeToByteArray())
            .toString(16)
            .uppercase()
            .padStart(4, '0')
}
