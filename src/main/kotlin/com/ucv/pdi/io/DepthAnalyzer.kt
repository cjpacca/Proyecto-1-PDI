package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen

/**
 * Resultado del análisis real de contenido píxel a píxel para guardar sin desperdicio (Req. 16).
 */
class AnalisisProfundidad(
    val esBinaria: Boolean,
    val esGris: Boolean,
    val tieneTransparencia: Boolean,
    val paleta: IntArray?,
    val indicePorColor: Map<Int, Int>?
) {
    /** Profundidad mínima en bits para formatos opacos con soporte de paleta (BMP / PNG sin alfa). */
    val bppMinimoOpaco: Int
        get() = when {
            esBinaria -> 1
            paleta != null && paleta.size <= 2 -> 1
            paleta != null && paleta.size <= 16 -> 4
            esGris -> 8
            paleta != null && paleta.size <= 256 -> 8
            else -> 24
        }

    /** Profundidad mínima para PNG (preserva el canal alfa solo si existe transparencia real). */
    val bppMinimoPng: Int
        get() = if (tieneTransparencia) 32 else bppMinimoOpaco

    /** Profundidad mínima para Netpbm ASCII (P1=1 bpp, P2=8 bpp, P3=24 bpp). */
    val bppMinimoNetpbm: Int
        get() = when {
            esBinaria -> 1
            esGris -> 8
            else -> 24
        }

    val extensionNetpbm: String
        get() = when {
            esBinaria -> "pbm"
            esGris -> "pgm"
            else -> "ppm"
        }

    val magicNetpbm: String
        get() = when {
            esBinaria -> "P1"
            esGris -> "P2"
            else -> "P3"
        }
}

object DepthAnalyzer {

    fun analizar(img: Imagen): AnalisisProfundidad {
        var esBinaria = true
        var esGris = true
        var tieneTransparencia = false

        val colores = LinkedHashMap<Int, Int>(256)
        var excedioPaleta = false

        for (y in 0 until img.alto) {
            val fila = img[y]
            for (x in 0 until img.ancho) {
                val p = fila[x]
                if (!tieneTransparencia && Imagen.alfa(p) < 255) {
                    tieneTransparencia = true
                }

                val r = Imagen.rojo(p)
                val g = Imagen.verde(p)
                val b = Imagen.azul(p)

                if (esGris && (r != g || g != b)) {
                    esGris = false
                    esBinaria = false
                } else if (esBinaria && r != 0 && r != 255) {
                    esBinaria = false
                }

                if (!excedioPaleta) {
                    val rgb = p and 0x00FFFFFF
                    if (!colores.containsKey(rgb)) {
                        if (colores.size < 256) {
                            colores[rgb] = colores.size
                        } else {
                            excedioPaleta = true
                            colores.clear()
                        }
                    }
                }
            }
        }

        val paleta = if (!excedioPaleta) {
            IntArray(colores.size).also { arr ->
                for ((rgb, idx) in colores) arr[idx] = rgb
            }
        } else {
            null
        }

        return AnalisisProfundidad(
            esBinaria = esBinaria,
            esGris = esGris,
            tieneTransparencia = tieneTransparencia,
            paleta = paleta,
            indicePorColor = if (!excedioPaleta) colores else null
        )
    }
}
