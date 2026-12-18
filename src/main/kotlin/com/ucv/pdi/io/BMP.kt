package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.ImageIO

object BMP {

    fun leer(file: File): Imagen {
        val bppReal = leerBppCabeceraBmp(file)
        val bi = ImageIO.read(file)
            ?: throw IllegalArgumentException("No se pudo decodificar el archivo BMP: ${file.name}")

        val ancho = bi.width
        val alto = bi.height
        val matriz = Array(alto) { fila ->
            IntArray(ancho).also { bi.getRGB(0, fila, ancho, 1, it, 0, ancho) }
        }

        return Imagen(
            alto = alto,
            ancho = ancho,
            imgMatriz = matriz,
            bitsPixel = bppReal ?: bi.colorModel.pixelSize,
            nombreArchivo = file.name,
            formatoOrigen = "BMP"
        )
    }

    /**
     * Lee los 2 bytes en el offset 28 de la cabecera BITMAPINFOHEADER (biBitCount, Little-Endian).
     */
    private fun leerBppCabeceraBmp(file: File): Int? {
        if (file.length() < 30) return null
        val header = ByteArray(30)
        file.inputStream().use { it.read(header) }
        if (header[0] != 'B'.code.toByte() || header[1] != 'M'.code.toByte()) return null
        return ByteBuffer.wrap(header)
            .order(ByteOrder.LITTLE_ENDIAN)
            .getShort(28)
            .toInt() and 0xFFFF
    }
}