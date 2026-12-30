package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.awt.color.ColorSpace
import java.io.BufferedOutputStream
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
        val cm = bi.colorModel
        val esGris8 = cm.colorSpace.type == ColorSpace.TYPE_GRAY &&
            cm.pixelSize == 8 &&
            !cm.hasAlpha() &&
            bi.raster.numBands == 1
        val matriz = if (esGris8) {
            val raster = bi.raster
            Array(alto) { fila ->
                IntArray(ancho) { col ->
                    val g = raster.getSample(col, fila, 0) and 0xFF
                    Imagen.argb(g, g, g)
                }
            }
        } else {
            Array(alto) { fila ->
                IntArray(ancho).also { bi.getRGB(0, fila, ancho, 1, it, 0, ancho) }
            }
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
     * Escribe un BMP estándar (BITMAPINFOHEADER) con la menor profundidad posible (1, 4, 8 o 24 bpp).
     * Retorna los bits por píxel escritos.
     */
    fun escribir(
        img: Imagen,
        file: File,
        analisis: AnalisisProfundidad = DepthAnalyzer.analizar(img)
    ): Int {
        val ancho = img.ancho
        val alto = img.alto
        val bpp = analisis.bppMinimoOpaco

        // Tabla de colores completa (2^bpp entradas BGRA) para formatos indexados (1, 4, 8 bpp)
        val numEntradasPaleta = if (bpp < 24) (1 shl bpp) else 0
        val bytesPaleta = numEntradasPaleta * 4
        val rowStride = ((ancho * bpp + 31) / 32) * 4
        val pixelDataBytes = rowStride * alto
        val offBits = 14 + 40 + bytesPaleta
        val fileSize = offBits + pixelDataBytes

        val header = ByteBuffer.allocate(54).order(ByteOrder.LITTLE_ENDIAN).apply {
            // BITMAPFILEHEADER (14 bytes)
            put('B'.code.toByte())
            put('M'.code.toByte())
            putInt(fileSize)
            putShort(0)
            putShort(0)
            putInt(offBits)

            // BITMAPINFOHEADER (40 bytes)
            putInt(40)
            putInt(ancho)
            putInt(alto)
            putShort(1)
            putShort(bpp.toShort())
            putInt(0) // BI_RGB (sin compresión)
            putInt(pixelDataBytes)
            putInt(2835) // ~72 DPI
            putInt(2835)
            putInt(0) // usar todos los colores de 2^bpp
            putInt(0)
        }.array()

        val usarGrisDirecto = (bpp == 8 && analisis.esGris)
        val usarBinariaEst = (bpp == 1 && analisis.esBinaria)
        val indicePorColor = analisis.indicePorColor

        BufferedOutputStream(file.outputStream()).use { out ->
            out.write(header)

            // Escribir paleta (B, G, R, 0) cuando bpp < 24
            if (bpp < 24) {
                val paletaBytes = ByteArray(bytesPaleta)
                when {
                    usarBinariaEst -> {
                        // Índice 0 = negro, índice 1 = blanco
                        paletaBytes[4] = 0xFF.toByte()
                        paletaBytes[5] = 0xFF.toByte()
                        paletaBytes[6] = 0xFF.toByte()
                    }
                    usarGrisDirecto -> {
                        for (i in 0 until 256) {
                            val base = i * 4
                            val v = i.toByte()
                            paletaBytes[base] = v
                            paletaBytes[base + 1] = v
                            paletaBytes[base + 2] = v
                        }
                    }
                    else -> {
                        val pal = analisis.paleta ?: IntArray(0)
                        for (i in pal.indices) {
                            val rgb = pal[i]
                            val base = i * 4
                            paletaBytes[base] = (rgb and 0xFF).toByte()          // B
                            paletaBytes[base + 1] = ((rgb ushr 8) and 0xFF).toByte() // G
                            paletaBytes[base + 2] = ((rgb ushr 16) and 0xFF).toByte() // R
                        }
                    }
                }
                out.write(paletaBytes)
            }

            // Datos de píxeles en orden bottom-up con padding a 4 bytes
            val rowBuf = ByteArray(rowStride)
            for (y in alto - 1 downTo 0) {
                rowBuf.fill(0)
                val fila = img[y]
                when (bpp) {
                    1 -> {
                        for (x in 0 until ancho) {
                            val p = fila[x]
                            val idx = if (usarBinariaEst) {
                                if (Imagen.rojo(p) > 0) 1 else 0
                            } else {
                                indicePorColor?.get(p and 0x00FFFFFF) ?: 0
                            }
                            if (idx != 0) {
                                val byteIdx = x ushr 3
                                rowBuf[byteIdx] = (rowBuf[byteIdx].toInt() or (1 shl (7 - (x and 7)))).toByte()
                            }
                        }
                    }
                    4 -> {
                        for (x in 0 until ancho) {
                            val idx = (indicePorColor?.get(fila[x] and 0x00FFFFFF) ?: 0) and 0x0F
                            val byteIdx = x ushr 1
                            if ((x and 1) == 0) {
                                rowBuf[byteIdx] = (idx shl 4).toByte()
                            } else {
                                rowBuf[byteIdx] = (rowBuf[byteIdx].toInt() or idx).toByte()
                            }
                        }
                    }
                    8 -> {
                        if (usarGrisDirecto) {
                            for (x in 0 until ancho) {
                                rowBuf[x] = Imagen.rojo(fila[x]).toByte()
                            }
                        } else {
                            for (x in 0 until ancho) {
                                rowBuf[x] = (indicePorColor?.get(fila[x] and 0x00FFFFFF) ?: 0).toByte()
                            }
                        }
                    }
                    else -> { // 24 bpp (BGR)
                        for (x in 0 until ancho) {
                            val p = fila[x]
                            val base = x * 3
                            rowBuf[base] = Imagen.azul(p).toByte()
                            rowBuf[base + 1] = Imagen.verde(p).toByte()
                            rowBuf[base + 2] = Imagen.rojo(p).toByte()
                        }
                    }
                }
                out.write(rowBuf)
            }
        }

        return bpp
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