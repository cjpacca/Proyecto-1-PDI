package com.ucv.pdi.processing

import com.ucv.pdi.model.Imagen
import com.ucv.pdi.model.TonalCurveSeries
import javafx.scene.paint.Color
import kotlin.math.floor
import kotlin.math.roundToInt

object GeometryTransform {

    fun RotarGrados(img: Imagen, tipo: String): Imagen{
        return when(tipo){
            "90° horario" -> {
                var matriz : Array<IntArray> = Array(img.ancho) { IntArray(img.alto) }
                    for (i in 0 until img.alto) {
                        for (j in 0 until img.ancho) {
                            matriz[j][img.alto-1-i] = img[i][j]
                        }
                    }
                Imagen(img.ancho, img.alto, matriz, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
                }
            "90° antihorario" -> {
                var matriz : Array<IntArray> = Array(img.ancho) { IntArray(img.alto) }
                    for (i in 0 until img.alto) {
                        for (j in 0 until img.ancho) {
                            matriz[img.ancho-1-j][i] = img[i][j]
                        }
                    }
                Imagen(img.ancho, img.alto, matriz, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
                }
            "180°" -> {
                var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }
                    for (i in 0 until img.alto) {
                        for (j in 0 until img.ancho) {
                            matriz[i][j] = img[img.alto - 1 - i][img.ancho - 1 - j]
                        }
                    }
                Imagen(img.alto, img.ancho, matriz, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
                }
            else -> img.copy()
        }
    }

    fun Rotar(img: Imagen, tipo: String): Imagen{
        var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }
        when(tipo){
            "Vertical" ->
                for(i in 0 until img.alto){
                    for(j in 0 until img.ancho){
                        matriz[i][j] = img[img.alto-1-i][j]
                    }
                }
            "Horizontal" ->
                for(i in 0 until img.alto){
                    for(j in 0 until img.ancho){
                        matriz[i][j] = img[i][img.ancho-1-j]
                    }
                }
        }
        return Imagen(img.alto, img.ancho, matriz, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
    }

    fun pixelOrigen(factor : Double, dst : Int) : Double{
        return (dst+0.5)/factor - 0.5
    }

    private fun interpolarCanal(c00: Int, c01: Int, c10: Int, c11: Int, dx: Double, dy: Double): Int {
        val arriba = (1.0 - dx) * c00 + dx * c01
        val abajo = (1.0 - dx) * c10 + dx * c11
        return Imagen.clampByte(((1.0 - dy) * arriba + dy * abajo).roundToInt())
    }

    fun Zoom(img: Imagen, tipo: String, factor: Double): Imagen {
        val nuevoAlto = (img.alto * factor).roundToInt().coerceAtLeast(1)
        val nuevoAncho = (img.ancho * factor).roundToInt().coerceAtLeast(1)
        val matriz = Array(nuevoAlto) { IntArray(nuevoAncho) }

        when (tipo) {
            "Vecino Más Próximo" -> {
                for (i in 0 until nuevoAlto) {
                    for (j in 0 until nuevoAncho) {
                        val y = pixelOrigen(factor, i).roundToInt().coerceIn(0, img.alto - 1)
                        val x = pixelOrigen(factor, j).roundToInt().coerceIn(0, img.ancho - 1)
                        matriz[i][j] = img[y][x]
                    }
                }
            }
            "Interpolación Bilineal" -> {
                for (i in 0 until nuevoAlto) {
                    val py = pixelOrigen(factor, i).coerceIn(0.0, (img.alto - 1).toDouble())
                    val arr = floor(py).toInt()
                    val aba = (arr + 1).coerceAtMost(img.alto - 1)
                    val dy = py - arr

                    for (j in 0 until nuevoAncho) {
                        val px = pixelOrigen(factor, j).coerceIn(0.0, (img.ancho - 1).toDouble())
                        val izq = floor(px).toInt()
                        val der = (izq + 1).coerceAtMost(img.ancho - 1)
                        val dx = px - izq

                        val p00 = img[arr][izq]
                        val p01 = img[arr][der]
                        val p10 = img[aba][izq]
                        val p11 = img[aba][der]

                        val r = interpolarCanal(Imagen.rojo(p00), Imagen.rojo(p01), Imagen.rojo(p10), Imagen.rojo(p11), dx, dy)
                        val g = interpolarCanal(Imagen.verde(p00), Imagen.verde(p01), Imagen.verde(p10), Imagen.verde(p11), dx, dy)
                        val b = interpolarCanal(Imagen.azul(p00), Imagen.azul(p01), Imagen.azul(p10), Imagen.azul(p11), dx, dy)
                        val a = interpolarCanal(Imagen.alfa(p00), Imagen.alfa(p01), Imagen.alfa(p10), Imagen.alfa(p11), dx, dy)

                        matriz[i][j] = Imagen.argb(r, g, b, a)
                    }
                }
            }
        }

        val bppSalida = if (tipo == "Interpolación Bilineal" && img.bitsPixel == 1) 8 else img.bitsPixel
        return Imagen(nuevoAlto, nuevoAncho, matriz, bppSalida, img.nombreArchivo, img.formatoOrigen)
    }
}