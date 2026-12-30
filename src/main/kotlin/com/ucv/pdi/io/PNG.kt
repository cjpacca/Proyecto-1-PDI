package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.awt.color.ColorSpace
import java.awt.image.BufferedImage
import java.awt.image.IndexColorModel
import java.io.File
import javax.imageio.ImageIO

object PNG {

    fun leer(file: File): Imagen {
        val bi = ImageIO.read(file)
            ?: throw IllegalArgumentException("No se pudo decodificar el archivo PNG: ${file.name}")

        val ancho = bi.width
        val alto = bi.height
        val cm = bi.colorModel
        val esGris8 = cm.colorSpace.type == ColorSpace.TYPE_GRAY && cm.pixelSize == 8 && !cm.hasAlpha() && bi.raster.numBands == 1
        val esGris8Alfa = cm.colorSpace.type == ColorSpace.TYPE_GRAY && cm.hasAlpha() && bi.raster.numBands == 2 && cm.getComponentSize(0) == 8
        val matriz = when {
            esGris8 -> {
                val raster = bi.raster
                Array(alto) { fila ->
                    IntArray(ancho) { col ->
                        val g = raster.getSample(col, fila, 0) and 0xFF
                        Imagen.argb(g, g, g)
                    }
                }
            }
            esGris8Alfa -> {
                val raster = bi.raster
                Array(alto) { fila ->
                    IntArray(ancho) { col ->
                        val g = raster.getSample(col, fila, 0) and 0xFF
                        val a = raster.getSample(col, fila, 1) and 0xFF
                        Imagen.argb(g, g, g, a)
                    }
                }
            }
            else -> {
                Array(alto) { fila ->
                    IntArray(ancho).also { bi.getRGB(0, fila, ancho, 1, it, 0, ancho) }
                }
            }
        }

        return Imagen(
            alto = alto,
            ancho = ancho,
            imgMatriz = matriz,
            bitsPixel = bi.colorModel.pixelSize,
            nombreArchivo = file.name,
            formatoOrigen = "PNG"
        )
    }

    /**
     * Escribe un PNG usando la profundidad mínima real (1, 4, 8, 24 o 32 bpp si tiene transparencia).
     * Retorna los bits por píxel escritos.
     */
    fun escribir(
        img: Imagen,
        file: File,
        analisis: AnalisisProfundidad = DepthAnalyzer.analizar(img)
    ): Int {
        val ancho = img.ancho
        val alto = img.alto
        val bpp = analisis.bppMinimoPng

        val bi: BufferedImage = when {
            bpp == 32 -> {
                BufferedImage(ancho, alto, BufferedImage.TYPE_4BYTE_ABGR).also { out ->
                    for (y in 0 until alto) {
                        out.setRGB(0, y, ancho, 1, img[y], 0, ancho)
                    }
                }
            }
            bpp == 1 && analisis.esBinaria -> {
                BufferedImage(ancho, alto, BufferedImage.TYPE_BYTE_BINARY).also { out ->
                    val raster = out.raster
                    for (y in 0 until alto) {
                        val fila = img[y]
                        for (x in 0 until ancho) {
                            raster.setSample(x, y, 0, if (Imagen.rojo(fila[x]) > 0) 1 else 0)
                        }
                    }
                }
            }
            bpp == 8 && analisis.esGris -> {
                // Escribir directo al raster evita la conversión sRGB->Linear de TYPE_BYTE_GRAY.setRGB
                BufferedImage(ancho, alto, BufferedImage.TYPE_BYTE_GRAY).also { out ->
                    val raster = out.raster
                    for (y in 0 until alto) {
                        val fila = img[y]
                        for (x in 0 until ancho) {
                            raster.setSample(x, y, 0, Imagen.rojo(fila[x]))
                        }
                    }
                }
            }
            bpp == 1 || bpp == 4 || bpp == 8 -> {
                val pal = analisis.paleta ?: IntArray(0)
                val indicePorColor = analisis.indicePorColor ?: emptyMap()
                val size = pal.size.coerceAtLeast(2)
                val rArr = ByteArray(size)
                val gArr = ByteArray(size)
                val bArr = ByteArray(size)
                for (i in pal.indices) {
                    val rgb = pal[i]
                    rArr[i] = ((rgb ushr 16) and 0xFF).toByte()
                    gArr[i] = ((rgb ushr 8) and 0xFF).toByte()
                    bArr[i] = (rgb and 0xFF).toByte()
                }
                val cm = IndexColorModel(bpp, size, rArr, gArr, bArr)
                val tipo = if (bpp == 8) BufferedImage.TYPE_BYTE_INDEXED else BufferedImage.TYPE_BYTE_BINARY
                BufferedImage(ancho, alto, tipo, cm).also { out ->
                    val raster = out.raster
                    for (y in 0 until alto) {
                        val fila = img[y]
                        for (x in 0 until ancho) {
                            val idx = indicePorColor[fila[x] and 0x00FFFFFF] ?: 0
                            raster.setSample(x, y, 0, idx)
                        }
                    }
                }
            }
            else -> { // 24 bpp (RGB sin alfa)
                BufferedImage(ancho, alto, BufferedImage.TYPE_3BYTE_BGR).also { out ->
                    for (y in 0 until alto) {
                        out.setRGB(0, y, ancho, 1, img[y], 0, ancho)
                    }
                }
            }
        }

        if (!ImageIO.write(bi, "png", file)) {
            throw IllegalStateException("No se pudo escribir el archivo PNG: ${file.name}")
        }
        return bpp
    }
}