package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.io.File

enum class FormatoGuardado {
    PNG,
    BMP,
    NETPBM_ASCII
}

data class ResultadoGuardado(
    val archivo: File,
    val formatoDescripcion: String,
    val bitsPixel: Int
)

object SaveImage {

    fun guardar(
        img: Imagen,
        archivoDestino: File,
        formatoForzado: FormatoGuardado? = null
    ): ResultadoGuardado {
        val analisis = DepthAnalyzer.analizar(img)
        val formato = formatoForzado ?: inferirFormato(archivoDestino)
        val archivoFinal = normalizarExtension(archivoDestino, formato, analisis)

        return when (formato) {
            FormatoGuardado.PNG -> {
                val bpp = PNG.escribir(img, archivoFinal, analisis)
                ResultadoGuardado(archivoFinal, "PNG", bpp)
            }
            FormatoGuardado.BMP -> {
                val bpp = BMP.escribir(img, archivoFinal, analisis)
                ResultadoGuardado(archivoFinal, "BMP", bpp)
            }
            FormatoGuardado.NETPBM_ASCII -> {
                val bpp = NetPBM.escribirAscii(img, archivoFinal, analisis)
                val desc = "${analisis.extensionNetpbm.uppercase()} ASCII (${analisis.magicNetpbm})"
                ResultadoGuardado(archivoFinal, desc, bpp)
            }
        }
    }

    private fun inferirFormato(file: File): FormatoGuardado =
        when (file.extension.lowercase()) {
            "png" -> FormatoGuardado.PNG
            "bmp" -> FormatoGuardado.BMP
            "pbm", "pgm", "ppm", "pnm" -> FormatoGuardado.NETPBM_ASCII
            else -> FormatoGuardado.PNG
        }

    /**
     * Garantiza que la extensión coincida con el formato elegido (y en Netpbm, con el
     * subformato óptimo real: .pbm para binario, .pgm para gris, .ppm para color).
     */
    private fun normalizarExtension(
        file: File,
        formato: FormatoGuardado,
        analisis: AnalisisProfundidad
    ): File {
        val extEsperada = when (formato) {
            FormatoGuardado.PNG -> "png"
            FormatoGuardado.BMP -> "bmp"
            FormatoGuardado.NETPBM_ASCII -> analisis.extensionNetpbm
        }

        if (file.extension.equals(extEsperada, ignoreCase = true)) {
            return file
        }

        val nombre = file.name
        val base = if (file.extension.lowercase() in setOf("png", "bmp", "pbm", "pgm", "ppm", "pnm")) {
            nombre.substringBeforeLast('.')
        } else {
            nombre
        }
        return File(file.parentFile, "$base.$extEsperada")
    }
}
