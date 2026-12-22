package com.ucv.pdi.processing

import com.ucv.pdi.model.HistogramSeries
import com.ucv.pdi.model.ImageMetadata
import com.ucv.pdi.model.Imagen
import com.ucv.pdi.model.LineProfileSeries
import com.ucv.pdi.model.ProfileLineSelection
import com.ucv.pdi.model.ProfileMode
import com.ucv.pdi.model.TonalCurveSeries
import java.util.BitSet
import kotlin.math.abs

object imgAnalysis {

    fun GeneralInfo(img : Imagen): ImageMetadata {
        return ImageMetadata(
            fileName = img.nombreArchivo,
            dimensions = "${img.ancho} × ${img.alto}",
            bitsPerPixel = "${img.bitsPixel} bpp",
            uniqueColors = "${Colors(img)}"
        )
    }

    fun Colors(img: Imagen) : Int {
        var Colores = BitSet(1 shl 24)
        for(i in 0 until img.alto){
            for(j in 0 until img.ancho){
                val p = img[i][j]
                if (Imagen.alfa(p) == 0) continue
                val Actual = p and 0x00FFFFFF
                Colores.set(Actual)
            }
        }
        return Colores.cardinality()
    }

    fun Histograma(img: Imagen): HistogramSeries {
        var red = IntArray(256)
        var green = IntArray(256)
        var blue = IntArray(256)
        var lum = IntArray(256)

        for(i in 0 until img.alto){
            for(j in 0 until img.ancho){
                val p = img[i][j]
                if (Imagen.alfa(p) == 0) continue
                var r= Imagen.rojo(p)
                var g= Imagen.verde(p)
                var b= Imagen.azul(p)
                var l= Imagen.luminancia(p)
                red[r]++
                green[g]++
                blue[b]++
                lum[l]++
            }
        }
        return HistogramSeries(red, green, blue, lum)
    }

    fun CrearTonal(s: String, F: (Int)-> Int) : TonalCurveSeries {
        var lut = IntArray(256)

        for(i in 0..255){
            lut[i]= Imagen.clampByte(F(i))
        }
        return TonalCurveSeries(lut, s)
    }

    fun perfilDeLinea(img: Imagen, sel: ProfileLineSelection): LineProfileSeries {
        return when (sel.mode) {
            ProfileMode.HORIZONTAL -> perfilHorizontal(img, sel.y0)
            ProfileMode.VERTICAL -> perfilVertical(img, sel.x0)
            ProfileMode.SEGMENT -> perfilSegmento(img, sel.x0, sel.y0, sel.x1, sel.y1)
        }
    }

    private fun perfilHorizontal(img: Imagen, filaY: Int): LineProfileSeries {
        val y = filaY.coerceIn(0, img.alto - 1)
        val red = IntArray(img.ancho)
        val green = IntArray(img.ancho)
        val blue = IntArray(img.ancho)
        val lum = IntArray(img.ancho)

        for (x in 0 until img.ancho) {
            val p = img[y][x]
            red[x] = Imagen.rojo(p)
            green[x] = Imagen.verde(p)
            blue[x] = Imagen.azul(p)
            lum[x] = Imagen.luminancia(p)
        }
        return LineProfileSeries("Fila $y", red, green, blue, lum)
    }

    private fun perfilVertical(img: Imagen, colX: Int): LineProfileSeries {
        val y = colX.coerceIn(0, img.ancho - 1)
        val red = IntArray(img.alto)
        val green = IntArray(img.alto)
        val blue = IntArray(img.alto)
        val gray = IntArray(img.alto)

        for (x in 0 until img.alto) {
            val p = img[x][y]
            red[x] = Imagen.rojo(p)
            green[x] = Imagen.verde(p)
            blue[x] = Imagen.azul(p)
            gray[x] = Imagen.luminancia(p)
        }
        return LineProfileSeries("Columna $y", red, green, blue, gray)
    }

    private fun perfilSegmento(img: Imagen, x0: Int, y0: Int, x1: Int, y1: Int): LineProfileSeries {
        var x = x0.coerceIn(0, img.ancho - 1)
        var y = y0.coerceIn(0, img.alto - 1)
        val endX = x1.coerceIn(0, img.ancho - 1)
        val endY = y1.coerceIn(0, img.alto - 1)

        val dx = abs(endX - x)
        val dy = abs(endY - y)
        val sx = if (x < endX) 1 else -1
        val sy = if (y < endY) 1 else -1
        var err = dx - dy

        val red = mutableListOf<Int>()
        val green = mutableListOf<Int>()
        val blue = mutableListOf<Int>()
        val gray = mutableListOf<Int>()

        while (true) {
            val p = img[y][x]
            red.add(Imagen.rojo(p))
            green.add(Imagen.verde(p))
            blue.add(Imagen.azul(p))
            gray.add(Imagen.luminancia(p))

            if (x == endX && y == endY) break

            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                x += sx
            }
            if (e2 < dx) {
                err += dx
                y += sy
            }
        }

        return LineProfileSeries(
            label = "($x0,$y0)->($x1,$y1)",
            red = red.toIntArray(),
            green = green.toIntArray(),
            blue = blue.toIntArray(),
            gray = gray.toIntArray()
        )
    }
}