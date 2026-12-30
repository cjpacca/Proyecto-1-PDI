package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import kotlin.math.roundToInt

object NetPBM {

    fun leer(file: File): Imagen {
        BufferedInputStream(file.inputStream()).use { input ->
            val magic = leerToken(input)
                ?: throw IllegalArgumentException("Archivo Netpbm vacío o inválido.")

            val ancho = leerToken(input)?.toIntOrNull()
                ?: throw IllegalArgumentException("Ancho inválido en cabecera Netpbm.")
            val alto = leerToken(input)?.toIntOrNull()
                ?: throw IllegalArgumentException("Alto inválido en cabecera Netpbm.")

            require(ancho > 0 && alto > 0) { "Dimensiones inválidas: ${ancho}x$alto" }

            return when (magic) {
                "P1" -> leerP1Ascii(input, ancho, alto, file.name)
                "P2" -> leerP2Ascii(input, ancho, alto, leerMaxVal(input), file.name)
                "P3" -> leerP3Ascii(input, ancho, alto, leerMaxVal(input), file.name)
                "P4" -> leerP4Binario(input, ancho, alto, file.name)
                "P5" -> leerP5Binario(input, ancho, alto, leerMaxVal(input), file.name)
                "P6" -> leerP6Binario(input, ancho, alto, leerMaxVal(input), file.name)
                else -> throw IllegalArgumentException("Magic Netpbm no soportado: $magic")
            }
        }
    }

    // --- Lectores por formato ---

    // P1: PBM ASCII (0 = blanco, 1 = negro). Pueden venir pegados sin espacios.
    private fun leerP1Ascii(input: BufferedInputStream, ancho: Int, alto: Int, nombre: String): Imagen {
        val matriz = Array(alto) { IntArray(ancho) }
        for (f in 0 until alto) {
            for (c in 0 until ancho) {
                val bit = leerBitAscii(input)
                val gris = if (bit == 1) 0 else 255
                matriz[f][c] = Imagen.argb(gris, gris, gris)
            }
        }
        return Imagen(alto = alto, ancho = ancho, imgMatriz = matriz, bitsPixel = 1, nombreArchivo = nombre, formatoOrigen = "PBM")
    }

    // P2: PGM ASCII (escala de grises)
    private fun leerP2Ascii(input: BufferedInputStream, ancho: Int, alto: Int, maxVal: Int, nombre: String): Imagen {
        val matriz = Array(alto) { IntArray(ancho) }
        for (f in 0 until alto) {
            for (c in 0 until ancho) {
                val raw = leerToken(input)?.toIntOrNull()
                    ?: throw IllegalArgumentException("Fin inesperado en P2 en ($f, $c).")
                val gris = escalar(raw, maxVal)
                matriz[f][c] = Imagen.argb(gris, gris, gris)
            }
        }
        return Imagen(alto = alto, ancho = ancho, imgMatriz = matriz, bitsPixel = 8, nombreArchivo = nombre, formatoOrigen = "PGM")
    }

    // P3: PPM ASCII (color RGB)
    private fun leerP3Ascii(input: BufferedInputStream, ancho: Int, alto: Int, maxVal: Int, nombre: String): Imagen {
        val matriz = Array(alto) { IntArray(ancho) }
        for (f in 0 until alto) {
            for (c in 0 until ancho) {
                val r = escalar(leerToken(input)?.toInt() ?: 0, maxVal)
                val g = escalar(leerToken(input)?.toInt() ?: 0, maxVal)
                val b = escalar(leerToken(input)?.toInt() ?: 0, maxVal)
                matriz[f][c] = Imagen.argb(r, g, b)
            }
        }
        return Imagen(alto = alto, ancho = ancho, imgMatriz = matriz, bitsPixel = 24, nombreArchivo = nombre, formatoOrigen = "PPM")
    }

    // P4: PBM Binario (8 píxeles empaquetados por byte, MSB primero, fila alineada a byte)
    private fun leerP4Binario(input: BufferedInputStream, ancho: Int, alto: Int, nombre: String): Imagen {
        val matriz = Array(alto) { IntArray(ancho) }
        val bytesPorFila = (ancho + 7) / 8
        val filaBytes = ByteArray(bytesPorFila)

        for (f in 0 until alto) {
            leerBytesExactos(input, filaBytes)
            for (c in 0 until ancho) {
                val byteActual = filaBytes[c / 8].toInt() and 0xFF
                val bit = (byteActual ushr (7 - (c % 8))) and 1
                val gris = if (bit == 1) 0 else 255
                matriz[f][c] = Imagen.argb(gris, gris, gris)
            }
        }
        return Imagen(alto = alto, ancho = ancho, imgMatriz = matriz, bitsPixel = 1, nombreArchivo = nombre, formatoOrigen = "PBM")
    }

    // P5: PGM Binario (1 byte si maxVal <= 255, o 2 bytes Big-Endian si maxVal > 255)
    private fun leerP5Binario(input: BufferedInputStream, ancho: Int, alto: Int, maxVal: Int, nombre: String): Imagen {
        val matriz = Array(alto) { IntArray(ancho) }
        for (f in 0 until alto) {
            for (c in 0 until ancho) {
                val raw = leerMuestraBinaria(input, maxVal)
                val gris = escalar(raw, maxVal)
                matriz[f][c] = Imagen.argb(gris, gris, gris)
            }
        }
        return Imagen(alto = alto, ancho = ancho, imgMatriz = matriz, bitsPixel = 8, nombreArchivo = nombre, formatoOrigen = "PGM")
    }

    // P6: PPM Binario (3 muestras R, G, B por píxel)
    private fun leerP6Binario(input: BufferedInputStream, ancho: Int, alto: Int, maxVal: Int, nombre: String): Imagen {
        val matriz = Array(alto) { IntArray(ancho) }
        for (f in 0 until alto) {
            for (c in 0 until ancho) {
                val r = escalar(leerMuestraBinaria(input, maxVal), maxVal)
                val g = escalar(leerMuestraBinaria(input, maxVal), maxVal)
                val b = escalar(leerMuestraBinaria(input, maxVal), maxVal)
                matriz[f][c] = Imagen.argb(r, g, b)
            }
        }
        return Imagen(alto = alto, ancho = ancho, imgMatriz = matriz, bitsPixel = 24, nombreArchivo = nombre, formatoOrigen = "PPM")
    }

    // --- Helpers de lectura ---

    private fun leerMaxVal(input: BufferedInputStream): Int {
        val maxVal = leerToken(input)?.toIntOrNull()
            ?: throw IllegalArgumentException("maxVal inválido en cabecera Netpbm.")
        require(maxVal in 1..65535) { "maxVal fuera de rango: $maxVal" }
        return maxVal
    }

    /* Lee el siguiente token ASCII saltando espacios y comentarios '# ... \n'.
     Se detiene en el primer byte de espacio después del token */

    private fun leerToken(input: BufferedInputStream): String? {
        var b = input.read()
        while (b != -1) {
            when {
                b == '#'.code -> {
                    // Saltar hasta fin de línea
                    while (b != -1 && b != '\n'.code) b = input.read()
                    b = input.read()
                }
                b.toChar().isWhitespace() -> b = input.read()
                else -> break
            }
        }
        if (b == -1) return null

        val sb = StringBuilder()
        while (b != -1 && !b.toChar().isWhitespace()) {
            if (b == '#'.code) {
                while (b != -1 && b != '\n'.code) b = input.read()
                break
            }
            sb.append(b.toChar())
            b = input.read()
        }
        return sb.toString()
    }

    private fun leerBitAscii(input: BufferedInputStream): Int {
        while (true) {
            var b = input.read()
            if (b == -1) throw IllegalArgumentException("Fin inesperado en archivo P1.")
            if (b == '#'.code) {
                while (b != -1 && b != '\n'.code) b = input.read()
                continue
            }
            when (b.toChar()) {
                '0' -> return 0
                '1' -> return 1
                else -> if (!b.toChar().isWhitespace()) {
                    throw IllegalArgumentException("Carácter inválido en P1: '${b.toChar()}'")
                }
            }
        }
    }

    private fun leerMuestraBinaria(input: BufferedInputStream, maxVal: Int): Int {
        val b1 = input.read()
        if (b1 == -1) throw IllegalArgumentException("Fin inesperado leyendo datos binarios Netpbm.")
        return if (maxVal <= 255) {
            b1
        } else {
            val b2 = input.read()
            if (b2 == -1) throw IllegalArgumentException("Fin inesperado leyendo muestra de 16 bits.")
            (b1 shl 8) or b2
        }
    }

    private fun leerBytesExactos(input: BufferedInputStream, destino: ByteArray) {
        var leidos = 0
        while (leidos < destino.size) {
            val n = input.read(destino, leidos, destino.size - leidos)
            if (n == -1) throw IllegalArgumentException("Fin inesperado en archivo P4.")
            leidos += n
        }
    }

    private fun escalar(valor: Int, maxVal: Int): Int {
        if (maxVal == 255) return Imagen.clampByte(valor)
        return Imagen.clampByte(((valor * 255.0) / maxVal).roundToInt())
    }

    /**
     * Escribe en formato Netpbm ASCII óptimo:
     * - P1 (.pbm) si la imagen es binaria {0, 255} (1 bpp: 0=blanco, 1=negro)
     * - P2 (.pgm) si la imagen es escala de grises (8 bpp)
     * - P3 (.ppm) si la imagen es a color (24 bpp)
     */
    fun escribirAscii(
        img: Imagen,
        file: File,
        analisis: AnalisisProfundidad = DepthAnalyzer.analizar(img)
    ): Int {
        BufferedWriter(OutputStreamWriter(FileOutputStream(file), StandardCharsets.US_ASCII)).use { writer ->
            when {
                analisis.esBinaria -> {
                    writer.write("P1\n${img.ancho} ${img.alto}\n")
                    for (y in 0 until img.alto) {
                        val fila = img[y]
                        for (x in 0 until img.ancho) {
                            if (x > 0) writer.write(if (x % 35 == 0) "\n" else " ")
                            // Convención PBM: 0 = blanco (255), 1 = negro (0)
                            writer.write(if (Imagen.rojo(fila[x]) == 0) "1" else "0")
                        }
                        writer.write("\n")
                    }
                    return 1
                }
                analisis.esGris -> {
                    writer.write("P2\n${img.ancho} ${img.alto}\n255\n")
                    for (y in 0 until img.alto) {
                        val fila = img[y]
                        for (x in 0 until img.ancho) {
                            if (x > 0) writer.write(if (x % 16 == 0) "\n" else " ")
                            writer.write(Imagen.rojo(fila[x]).toString())
                        }
                        writer.write("\n")
                    }
                    return 8
                }
                else -> {
                    writer.write("P3\n${img.ancho} ${img.alto}\n255\n")
                    for (y in 0 until img.alto) {
                        val fila = img[y]
                        for (x in 0 until img.ancho) {
                            if (x > 0) writer.write(if (x % 5 == 0) "\n" else " ")
                            val p = fila[x]
                            writer.write("${Imagen.rojo(p)} ${Imagen.verde(p)} ${Imagen.azul(p)}")
                        }
                        writer.write("\n")
                    }
                    return 24
                }
            }
        }
    }
}