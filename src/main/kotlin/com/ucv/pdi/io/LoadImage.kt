package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.io.File

object LoadImage {

    fun cargar(file: File): Imagen {
        return when (file.extension.lowercase()) {
            "pbm", "pgm", "ppm", "pnm" -> NetPBM.leer(file)
            "bmp" -> BMP.leer(file)
            "png" -> PNG.leer(file)
            else -> throw IllegalArgumentException("Formato no soportado: .${file.extension}")
        }
    }
}