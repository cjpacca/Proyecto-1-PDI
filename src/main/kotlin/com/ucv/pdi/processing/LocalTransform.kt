package com.ucv.pdi.processing

import com.ucv.pdi.model.Imagen
import com.ucv.pdi.model.KernelInput
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

object LocalTransform {

    fun convolucionar(
        img: Imagen,
        rows: Int,
        cols: Int,
        weights: DoubleArray,
        divisor: Double = 1.0,
        offset: Double = 0.0,
        absResult: Boolean = false
    ): Imagen {
        val safeDiv = if (divisor == 0.0) 1.0 else divisor
        val anchorR = rows / 2
        val anchorC = cols / 2
        val out = Array(img.alto) { IntArray(img.ancho) }

        for (y in 0 until img.alto) {
            for (x in 0 until img.ancho) {
                var sumR = 0.0
                var sumG = 0.0
                var sumB = 0.0

                for (kr in 0 until rows) {
                    val sy = (y + kr - anchorR).coerceIn(0, img.alto - 1)
                    val rowBase = kr * cols
                    for (kc in 0 until cols) {
                        val w = weights[rowBase + kc]
                        if (w == 0.0) continue
                        val sx = (x + kc - anchorC).coerceIn(0, img.ancho - 1)
                        val p = img[sy][sx]
                        sumR += Imagen.rojo(p) * w
                        sumG += Imagen.verde(p) * w
                        sumB += Imagen.azul(p) * w
                    }
                }

                fun finalizar(sum: Double): Int {
                    val v = sum / safeDiv
                    val adjusted = (if (absResult) abs(v) else v) + offset
                    return Imagen.clampByte(adjusted.roundToInt())
                }

                out[y][x] = Imagen.argb(
                    finalizar(sumR),
                    finalizar(sumG),
                    finalizar(sumB),
                    Imagen.alfa(img[y][x])
                )
            }
        }

        val bppSalida = if (img.bitsPixel == 1) 8 else img.bitsPixel
        return Imagen(img.alto, img.ancho, out, bppSalida, img.nombreArchivo, img.formatoOrigen)
    }

    fun convolucionarGradiente(
        img: Imagen,
        rows: Int,
        cols: Int,
        kx: DoubleArray,
        ky: DoubleArray
    ): Imagen {
        val anchorR = rows / 2
        val anchorC = cols / 2
        val out = Array(img.alto) { IntArray(img.ancho) }

        for (y in 0 until img.alto) {
            for (x in 0 until img.ancho) {
                var gxR = 0.0; var gyR = 0.0
                var gxG = 0.0; var gyG = 0.0
                var gxB = 0.0; var gyB = 0.0

                for (kr in 0 until rows) {
                    val sy = (y + kr - anchorR).coerceIn(0, img.alto - 1)
                    val rowBase = kr * cols
                    for (kc in 0 until cols) {
                        val sx = (x + kc - anchorC).coerceIn(0, img.ancho - 1)
                        val p = img[sy][sx]
                        val r = Imagen.rojo(p)
                        val g = Imagen.verde(p)
                        val b = Imagen.azul(p)

                        val wx = kx[rowBase + kc]
                        val wy = ky[rowBase + kc]

                        gxR += r * wx; gyR += r * wy
                        gxG += g * wx; gyG += g * wy
                        gxB += b * wx; gyB += b * wy
                    }
                }

                val magR = Imagen.clampByte(hypot(gxR, gyR).roundToInt())
                val magG = Imagen.clampByte(hypot(gxG, gyG).roundToInt())
                val magB = Imagen.clampByte(hypot(gxB, gyB).roundToInt())

                out[y][x] = Imagen.argb(magR, magG, magB, Imagen.alfa(img[y][x]))
            }
        }

        val bppSalida = if (img.bitsPixel == 1) 8 else img.bitsPixel
        return Imagen(img.alto, img.ancho, out, bppSalida, img.nombreArchivo, img.formatoOrigen)
    }

    fun Mediana(img: Imagen, rows: Int, cols: Int): Imagen {
        val anchorR = rows / 2
        val anchorC = cols / 2
        val total = rows * cols
        val out = Array(img.alto) { IntArray(img.ancho) }

        val rVals = IntArray(total)
        val gVals = IntArray(total)
        val bVals = IntArray(total)

        for (y in 0 until img.alto) {
            for (x in 0 until img.ancho) {
                var idx = 0

                for (kr in 0 until rows) {
                    val sy = (y + kr - anchorR).coerceIn(0, img.alto - 1)
                    for (kc in 0 until cols) {
                        val sx = (x + kc - anchorC).coerceIn(0, img.ancho - 1)
                        val p = img[sy][sx]
                        rVals[idx] = Imagen.rojo(p)
                        gVals[idx] = Imagen.verde(p)
                        bVals[idx] = Imagen.azul(p)
                        idx++
                    }
                }

                rVals.sort()
                gVals.sort()
                bVals.sort()

                val mid = total / 2
                val r = if (total % 2 == 1) rVals[mid] else (rVals[mid - 1] + rVals[mid]) / 2
                val g = if (total % 2 == 1) gVals[mid] else (gVals[mid - 1] + gVals[mid]) / 2
                val b = if (total % 2 == 1) bVals[mid] else (bVals[mid - 1] + bVals[mid]) / 2

                out[y][x] = Imagen.argb(r, g, b, Imagen.alfa(img[y][x]))
            }
        }

        return Imagen(img.alto, img.ancho, out, img.bitsPixel, img.nombreArchivo, img.formatoOrigen)
    }

    fun Promedio(img: Imagen, rows: Int, cols: Int): Imagen {
        val weights = DoubleArray(rows * cols) { 1.0 }
        return convolucionar(img, rows, cols, weights, divisor = (rows * cols).toDouble())
    }

    fun Gaussiano(img: Imagen, rows: Int, cols: Int, sigma: Double): Imagen {
        val sigmaSeg = sigma.coerceAtLeast(1e-6)
        val weights = DoubleArray(rows * cols)
        val anchorR = rows / 2
        val anchorC = cols / 2
        val sigmaSq = sigmaSeg * sigmaSeg
        var sum = 0.0

        for (kr in 0 until rows) {
            val dr = kr - anchorR
            for (kc in 0 until cols) {
                val dc = kc - anchorC
                val g = exp(-(dr * dr + dc * dc) / sigmaSq)
                weights[kr * cols + kc] = g
                sum += g
            }
        }

        return convolucionar(img, rows, cols, weights, divisor = sum)
    }

    private fun aplicarBordes(
        img: Imagen,
        rows: Int,
        cols: Int,
        kx: DoubleArray,
        ky: DoubleArray,
        direccion: String,
        relieve: Boolean
    ): Imagen {
        val offset = if (relieve) 128.0 else 0.0
        val usarAbs = !relieve
        return when (direccion) {
            "X" -> convolucionar(img, rows, cols, kx, offset = offset, absResult = usarAbs)
            "Y" -> convolucionar(img, rows, cols, ky, offset = offset, absResult = usarAbs)
            else -> convolucionarGradiente(img, rows, cols, kx, ky)
        }
    }

    fun Sobel(
        img: Imagen,
        rows: Int,
        cols: Int,
        sigma: Double = 1.0,
        direccion: String = "Ambos",
        relieve: Boolean = false
    ): Imagen {
        val sigmaSeg = sigma.coerceAtLeast(1e-6)
        val kx = DoubleArray(rows * cols)
        val ky = DoubleArray(rows * cols)
        val anchorR = (rows - 1) / 2.0
        val anchorC = (cols - 1) / 2.0
        val sigmaSq = sigmaSeg * sigmaSeg

        for (kr in 0 until rows) {
            val dr = kr - anchorR
            for (kc in 0 until cols) {
                val dc = kc - anchorC
                val gauss = exp(-(dr * dr + dc * dc) / sigmaSq)
                val gx = dc * gauss
                val gy = dr * gauss
                kx[kr * cols + kc] = gx
                ky[kr * cols + kc] = gy
            }
        }

        return aplicarBordes(img, rows, cols, kx, ky, direccion, relieve)
    }

    fun Prewitt(
        img: Imagen,
        rows: Int,
        cols: Int,
        direccion: String = "Ambos",
        relieve: Boolean = false
    ): Imagen {
        val kx = DoubleArray(rows * cols)
        val ky = DoubleArray(rows * cols)
        val anchorR = (rows - 1) / 2.0
        val anchorC = (cols - 1) / 2.0
        var sumPosX = 0.0
        var sumPosY = 0.0

        for (kr in 0 until rows) {
            val dr = kr - anchorR
            for (kc in 0 until cols) {
                val dc = kc - anchorC
                val idx = kr * cols + kc
                kx[idx] = dc
                ky[idx] = dr
                if (dc > 0.0) sumPosX += dc
                if (dr > 0.0) sumPosY += dr
            }
        }

        if (sumPosX > 0.0) {
            val escalaX = sumPosX / 3.0
            for (i in kx.indices) kx[i] /= escalaX
        }
        if (sumPosY > 0.0) {
            val escalaY = sumPosY / 3.0
            for (i in ky.indices) ky[i] /= escalaY
        }

        return aplicarBordes(img, rows, cols, kx, ky, direccion, relieve)
    }

    fun Roberts(
        img: Imagen,
        rows: Int,
        cols: Int,
        direccion: String = "Ambos",
        relieve: Boolean = false
    ): Imagen {
        val k1 = DoubleArray(rows * cols)
        val k2 = DoubleArray(rows * cols)
        val anchorR = (rows - 1) / 2.0
        val anchorC = (cols - 1) / 2.0
        var sumPos1 = 0.0
        var sumPos2 = 0.0

        for (kr in 0 until rows) {
            val dr = kr - anchorR
            for (kc in 0 until cols) {
                val dc = kc - anchorC
                val idx = kr * cols + kc
                val v1 = dc + dr
                val v2 = dc - dr
                k1[idx] = v1
                k2[idx] = v2
                if (v1 > 0.0) sumPos1 += v1
                if (v2 > 0.0) sumPos2 += v2
            }
        }

        if (sumPos1 > 0.0) {
            for (i in k1.indices) k1[i] /= sumPos1
        }
        if (sumPos2 > 0.0) {
            for (i in k2.indices) k2[i] /= sumPos2
        }

        return aplicarBordes(img, rows, cols, k1, k2, direccion, relieve)
    }

    fun Gradiente(
        img: Imagen,
        rows: Int,
        cols: Int,
        direccion: String = "Ambos",
        relieve: Boolean = false
    ): Imagen {
        val kx = DoubleArray(rows * cols)
        val ky = DoubleArray(rows * cols)
        val midR = rows / 2
        val midC = cols / 2

        if (cols >= 2) {
            val centerC = (cols - 1) / 2.0
            var sumPosX = 0.0
            for (kc in 0 until cols) {
                val dc = kc - centerC
                kx[midR * cols + kc] = dc
                if (dc > 0.0) sumPosX += dc
            }
            if (sumPosX > 0.0) {
                for (kc in 0 until cols) {
                    kx[midR * cols + kc] /= sumPosX
                }
            }
        }

        if (rows >= 2) {
            val centerR = (rows - 1) / 2.0
            var sumPosY = 0.0
            for (kr in 0 until rows) {
                val dr = kr - centerR
                ky[kr * cols + midC] = dr
                if (dr > 0.0) sumPosY += dr
            }
            if (sumPosY > 0.0) {
                for (kr in 0 until rows) {
                    ky[kr * cols + midC] /= sumPosY
                }
            }
        }

        return aplicarBordes(img, rows, cols, kx, ky, direccion, relieve)
    }

    fun Perfilado(
        img: Imagen,
        rows: Int,
        cols: Int,
        fuerza: Double
    ): Imagen {
        val vecinos = rows * cols - 1
        if (vecinos <= 0) return img.copy()

        val w = DoubleArray(rows * cols)
        val anchorR = rows / 2
        val anchorC = cols / 2
        val apply = -fuerza / vecinos

        for (kr in 0 until rows) {
            for (kc in 0 until cols) {
                val idx = kr * cols + kc
                if (kr == anchorR && kc == anchorC) {
                    w[idx] = 1.0 + fuerza
                } else {
                    w[idx] = apply
                }
            }
        }

        return convolucionar(img, rows, cols, w)
    }

    fun KernelPersonalizado(img: Imagen, kernel: KernelInput): Imagen =
        convolucionar(
            img = img,
            rows = kernel.rows,
            cols = kernel.cols,
            weights = kernel.weights,
            divisor = kernel.divisor,
            offset = kernel.offset,
            absResult = (kernel.goal == "Detección de bordes")
        )

    fun Suavizado(Tipo: String, img: Imagen): Imagen {
        return img
    }
}