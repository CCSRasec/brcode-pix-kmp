package dev.ccsrasec.brcode.android.ui

import com.google.zxing.BinaryBitmap
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlin.test.Test
import kotlin.test.assertEquals

class QrMatrixTest {
    @Test
    fun `qr matrix decodes back to the same payload`() {
        val payload =
            "00020126580014br.gov.bcb.pix0136123e4567-e89b-42d3-a456-4266141740005204000053039865802BR" +
                "5913LOJA FICTICIA6008CURITIBA62070503***63043FDF"
        val matrix = qrMatrix(payload)
        val scale = 4
        val pixels =
            IntArray(matrix.width * scale * matrix.height * scale) { index ->
                val x = (index % (matrix.width * scale)) / scale
                val y = (index / (matrix.width * scale)) / scale
                if (matrix.get(x, y)) 0 else 255
            }
        val source = GrayLuminanceSource(matrix.width * scale, matrix.height * scale, pixels)
        val decoded = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)))
        assertEquals(payload, decoded.text)
    }

    private class GrayLuminanceSource(
        width: Int,
        height: Int,
        private val gray: IntArray,
    ) : com.google.zxing.LuminanceSource(width, height) {
        override fun getRow(
            y: Int,
            row: ByteArray?,
        ): ByteArray {
            val out = row?.takeIf { it.size >= width } ?: ByteArray(width)
            for (x in 0 until width) out[x] = gray[y * width + x].toByte()
            return out
        }

        override fun getMatrix(): ByteArray = ByteArray(width * height) { gray[it].toByte() }
    }
}
