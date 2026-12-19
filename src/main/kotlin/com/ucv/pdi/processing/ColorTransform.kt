package com.ucv.pdi.processing

import com.ucv.pdi.model.Imagen
import com.ucv.pdi.model.TonalCurveSeries
import javafx.scene.paint.Color
import kotlin.math.roundToInt

object ColorTransform {

    fun EscalaGrises(Tipo: String, img: Imagen) : Imagen{
        var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }

        when(Tipo){
            "Luminancia" ->
                for(i in 0 until img.alto){
                    for(j in 0 until img.ancho){
                        val pixel = img[i][j]
                        var gris = Imagen.luminancia(pixel)
                        matriz[i][j] = Imagen.argb(gris, gris, gris, Imagen.alfa(pixel))
                    }
                }
            "Promedio" ->
                for(i in 0 until img.alto){
                    for(j in 0 until img.ancho){
                        val pixel = img[i][j]
                        var gris = (Imagen.rojo(pixel) + Imagen.azul(pixel) + Imagen.verde(pixel)) / 3
                        matriz[i][j] = Imagen.argb(gris, gris, gris, Imagen.alfa(pixel))
                    }
                }
        }
        return Imagen(img.alto, img.ancho, matriz, 8, img.nombreArchivo, img.formatoOrigen)
    }

    fun EscalaColor(img: Imagen, color: Color): Imagen{
        var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }

        for(i in 0 until img.alto){
            for(j in 0 until img.ancho){
                val pixel = img[i][j]
                var gris = Imagen.luminancia(pixel)
                var red = Imagen.clampByte(gris * color.red)
                var green = Imagen.clampByte(gris * color.green)
                var blue = Imagen.clampByte(gris * color.blue)
                matriz[i][j] = Imagen.argb(red, green, blue, Imagen.alfa(pixel))
            }
        }
        return Imagen(img.alto, img.ancho, matriz, 24, img.nombreArchivo, img.formatoOrigen)
    }

    fun Negativo(img: Imagen): Imagen{
        var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }
        for(i in 0 until img.alto){
            for(j in 0 until img.ancho){
                val pixel = img[i][j]
                val red = 255 - Imagen.rojo(pixel)
                val green = 255 - Imagen.verde(pixel)
                val blue = 255 - Imagen.azul(pixel)
                matriz[i][j] = Imagen.argb(red, green, blue, Imagen.alfa(pixel))
            }
        }
        return Imagen(img.alto, img.ancho, matriz, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
    }

    fun UmbralSencillo(img: Imagen, umbral: Int): Imagen{
        var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }
        for(i in 0 until img.alto){
            for(j in 0 until img.ancho){
                val pixel = img[i][j]
                var gris = Imagen.luminancia(pixel)
                if(gris >= umbral){
                    matriz[i][j] = Imagen.argb(255, 255, 255, Imagen.alfa(pixel))
                }else{
                    matriz[i][j] = Imagen.argb(0, 0, 0, Imagen.alfa(pixel))
                }
            }
        }
        return Imagen(img.alto, img.ancho, matriz, 1, img.nombreArchivo, img.formatoOrigen)
    }

    fun nivelUmbral(gris: Int, Umbrales: List<Int>): Int{
        var x=0
        for(i in 0 until Umbrales.size){
            if(gris>=Umbrales[i]) x++
        }
        return Imagen.clampByte((x * (255.0 / Umbrales.size)).roundToInt())
    }

    fun UmbralMultiple(img: Imagen, umbral: List<Int>): Imagen{
        if(umbral.isEmpty()){
            return img
        }
        var matriz : Array<IntArray> = Array(img.alto) { IntArray(img.ancho) }
        for(i in 0 until img.alto) {
            for (j in 0 until img.ancho) {
                val pixel = img[i][j]
                var gris = Imagen.luminancia(pixel)
                val aux = nivelUmbral(gris, umbral)
                matriz[i][j] = Imagen.argb(aux, aux, aux, Imagen.alfa(pixel))
            }
        }
        return Imagen(img.alto, img.ancho, matriz, if (umbral.size == 1) 1 else 8, img.nombreArchivo, img.formatoOrigen)
    }

    fun crearCurvaBrilloContraste(brillo: Int, contraste: Double): TonalCurveSeries {
        val f = (259.0 * (contraste + 255.0)) / (255.0 * (259.0 - contraste))
        return imgAnalysis.CrearTonal("Brillo $brillo / Contraste ${contraste.toInt()}") { r ->
            (f * (r - 128) + 128 + brillo).roundToInt()
        }
    }

    fun BrilloContraste(img: Imagen, curva: TonalCurveSeries): Imagen {
        val lut = curva.lut
        val matriz = Array(img.alto) { IntArray(img.ancho) }

        for (i in 0 until img.alto) {
            for (j in 0 until img.ancho) {
                val p = img[i][j]
                val r = lut[Imagen.rojo(p)]
                val g = lut[Imagen.verde(p)]
                val b = lut[Imagen.azul(p)]
                matriz[i][j] = Imagen.argb(r, g, b, Imagen.alfa(p))
            }
        }
        return Imagen(img.alto, img.ancho, matriz, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
    }


}