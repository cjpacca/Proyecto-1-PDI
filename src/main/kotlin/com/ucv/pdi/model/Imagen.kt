package com.ucv.pdi.model
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import kotlin.math.roundToInt

class Imagen (
    val alto: Int,
    val ancho: Int,
    val imgMatriz: Array<IntArray> = Array(alto) { IntArray(ancho) },
    val bitsPixel: Int = 24,
    val nombreArchivo: String = "Sin título",
    val formatoOrigen: String = "Desconocido"){

    operator fun get(fila: Int): IntArray = imgMatriz[fila]

    // Copia fila por fila
    fun copy(
        bitsPerPixel: Int = this.bitsPixel,
        nombreArchivo: String = this.nombreArchivo,
        formatoOrigen: String = this.formatoOrigen
    ): Imagen {
        val nuevaMatriz = Array(alto) { fila -> imgMatriz[fila].copyOf() }
        return Imagen(alto, ancho, nuevaMatriz, bitsPerPixel, nombreArchivo, formatoOrigen)
    }

    // hacia javaFX, copia fila completa en bloque
    fun toFxImage(): WritableImage {
        val fx = WritableImage(ancho, alto)
        val writer = fx.pixelWriter
        val format = PixelFormat.getIntArgbInstance()
        for (fila in 0 until alto) {
            writer.setPixels(0, fila, ancho, 1, format, imgMatriz[fila], 0, ancho)
        }
        return fx
    }

    companion object {
        // vacío completamente transparente (útil para Req. 17: "+ Vacía")
        fun vacia(ancho: Int, alto: Int, nombre: String = "Vacía"): Imagen =
            Imagen(
                alto = alto,
                ancho = ancho,
                imgMatriz = Array(alto) { IntArray(ancho) { 0x00000000 } },
                bitsPixel = 32,
                nombreArchivo = nombre,
                formatoOrigen = "Vacía"
            )
        inline fun argb(r: Int, g: Int, b: Int, a: Int = 255): Int =
            ((a and 0xFF) shl 24) or
                    ((r and 0xFF) shl 16) or
                    ((g and 0xFF) shl 8) or
                    (b and 0xFF)
        inline fun alfa(p: Int): Int = (p ushr 24) and 0xFF
        inline fun rojo(p: Int): Int = (p ushr 16) and 0xFF
        inline fun verde(p: Int): Int = (p ushr 8) and 0xFF
        inline fun azul(p: Int): Int = p and 0xFF
        inline fun clampByte(v: Int): Int = v.coerceIn(0, 255)
        inline fun clampByte(v: Double): Int =
            if (v.isNaN()) 0 else v.coerceIn(0.0, 255.0).roundToInt()
        inline fun luminancia(p: Int): Int =
            clampByte(0.299 * rojo(p) + 0.587 * verde(p) + 0.114 * azul(p))
    }
}

