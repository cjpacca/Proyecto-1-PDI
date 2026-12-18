package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.io.File
import javax.imageio.ImageIO

object PNG {

    fun leer(file: File): Imagen {
        val bi = ImageIO.read(file)
            ?: throw IllegalArgumentException("No se pudo decodificar el archivo PNG: ${file.name}")

        val ancho = bi.width
        val alto = bi.height
        val matriz = Array(alto) { fila ->
            IntArray(ancho).also { bi.getRGB(0, fila, ancho, 1, it, 0, ancho) }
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
}