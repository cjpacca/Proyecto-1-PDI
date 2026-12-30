package com.ucv.pdi.io

import com.ucv.pdi.model.Imagen
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class SaveImageTest {

    @TempDir
    lateinit var tempDir: Path

    private fun assertPixelesIguales(esperada: Imagen, real: Imagen, compararAlfa: Boolean = false) {
        assertEquals(esperada.ancho, real.ancho, "Ancho distinto")
        assertEquals(esperada.alto, real.alto, "Alto distinto")
        for (y in 0 until esperada.alto) {
            for (x in 0 until esperada.ancho) {
                val p1 = esperada[y][x]
                val p2 = real[y][x]
                if (compararAlfa) {
                    assertEquals(p1, p2, "ARGB distinto en ($x, $y)")
                } else {
                    assertEquals(p1 and 0x00FFFFFF, p2 and 0x00FFFFFF, "RGB distinto en ($x, $y)")
                }
            }
        }
    }

    @Test
    fun `imagen binaria se guarda en 1 bpp en BMP, PNG y PBM P1`() {
        val ancho = 13
        val alto = 7
        val matriz = Array(alto) { y ->
            IntArray(ancho) { x ->
                val v = if ((x + y) % 2 == 0) 0 else 255
                Imagen.argb(v, v, v)
            }
        }
        val img = Imagen(alto, ancho, matriz, bitsPixel = 24, nombreArchivo = "binaria.png")

        val resBmp = SaveImage.guardar(img, File(tempDir.toFile(), "out.bmp"), FormatoGuardado.BMP)
        assertEquals(1, resBmp.bitsPixel)
        val cargadaBmp = LoadImage.cargar(resBmp.archivo)
        assertEquals(1, cargadaBmp.bitsPixel)
        assertPixelesIguales(img, cargadaBmp)

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "out.png"), FormatoGuardado.PNG)
        assertEquals(1, resPng.bitsPixel)
        val cargadaPng = LoadImage.cargar(resPng.archivo)
        assertEquals(1, cargadaPng.bitsPixel)
        assertPixelesIguales(img, cargadaPng)

        // Incluso si pasan .ppm, Netpbm debe ajustar a .pbm (P1)
        val resPbm = SaveImage.guardar(img, File(tempDir.toFile(), "out.ppm"), FormatoGuardado.NETPBM_ASCII)
        assertEquals("pbm", resPbm.archivo.extension)
        assertEquals(1, resPbm.bitsPixel)
        assertTrue(resPbm.archivo.readText().startsWith("P1\n"))
        val cargadaPbm = LoadImage.cargar(resPbm.archivo)
        assertEquals(1, cargadaPbm.bitsPixel)
        assertPixelesIguales(img, cargadaPbm)
    }

    @Test
    fun `imagen en escala de grises se guarda en 8 bpp en BMP, PNG y PGM P2 sin alterar niveles`() {
        val ancho = 17
        val alto = 16
        val matriz = Array(alto) { y ->
            IntArray(ancho) { x ->
                val v = (y * ancho + x) % 256
                Imagen.argb(v, v, v)
            }
        }
        val img = Imagen(alto, ancho, matriz, bitsPixel = 24, nombreArchivo = "gris.bmp")

        val resBmp = SaveImage.guardar(img, File(tempDir.toFile(), "gris.bmp"), FormatoGuardado.BMP)
        assertEquals(8, resBmp.bitsPixel)
        val cargadaBmp = LoadImage.cargar(resBmp.archivo)
        assertEquals(8, cargadaBmp.bitsPixel)
        assertPixelesIguales(img, cargadaBmp)

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "gris.png"), FormatoGuardado.PNG)
        assertEquals(8, resPng.bitsPixel)
        val cargadaPng = LoadImage.cargar(resPng.archivo)
        assertEquals(8, cargadaPng.bitsPixel)
        assertPixelesIguales(img, cargadaPng)

        val resPgm = SaveImage.guardar(img, File(tempDir.toFile(), "gris.ppm"), FormatoGuardado.NETPBM_ASCII)
        assertEquals("pgm", resPgm.archivo.extension)
        assertEquals(8, resPgm.bitsPixel)
        assertTrue(resPgm.archivo.readText().startsWith("P2\n"))
        val cargadaPgm = LoadImage.cargar(resPgm.archivo)
        assertEquals(8, cargadaPgm.bitsPixel)
        assertPixelesIguales(img, cargadaPgm)
    }

    @Test
    fun `imagen con pocos colores hasta 16 se guarda en 4 bpp en BMP y PNG`() {
        val paleta = intArrayOf(
            Imagen.argb(0, 0, 0),
            Imagen.argb(255, 0, 0),
            Imagen.argb(0, 255, 0),
            Imagen.argb(0, 0, 255),
            Imagen.argb(255, 255, 0)
        )
        val ancho = 9
        val alto = 5
        val matriz = Array(alto) { y ->
            IntArray(ancho) { x -> paleta[(x + y) % paleta.size] }
        }
        val img = Imagen(alto, ancho, matriz, bitsPixel = 24, nombreArchivo = "pocos.png")

        val resBmp = SaveImage.guardar(img, File(tempDir.toFile(), "pocos.bmp"), FormatoGuardado.BMP)
        assertEquals(4, resBmp.bitsPixel)
        val cargadaBmp = LoadImage.cargar(resBmp.archivo)
        assertEquals(4, cargadaBmp.bitsPixel)
        assertPixelesIguales(img, cargadaBmp)

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "pocos.png"), FormatoGuardado.PNG)
        assertEquals(4, resPng.bitsPixel)
        val cargadaPng = LoadImage.cargar(resPng.archivo)
        assertEquals(4, cargadaPng.bitsPixel)
        assertPixelesIguales(img, cargadaPng)
    }

    @Test
    fun `imagen en escala de color hasta 256 colores se guarda en 8 bpp indexado en BMP y PNG y P3 en Netpbm`() {
        val ancho = 15
        val alto = 10
        val matriz = Array(alto) { y ->
            IntArray(ancho) { x ->
                val nivel = ((y * ancho + x) * 255) / (ancho * alto - 1)
                Imagen.argb(nivel / 4, nivel / 2, nivel)
            }
        }
        val img = Imagen(alto, ancho, matriz, bitsPixel = 24, nombreArchivo = "escala_color.png")

        val resBmp = SaveImage.guardar(img, File(tempDir.toFile(), "ec.bmp"), FormatoGuardado.BMP)
        assertEquals(8, resBmp.bitsPixel)
        val cargadaBmp = LoadImage.cargar(resBmp.archivo)
        assertEquals(8, cargadaBmp.bitsPixel)
        assertPixelesIguales(img, cargadaBmp)

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "ec.png"), FormatoGuardado.PNG)
        assertEquals(8, resPng.bitsPixel)
        val cargadaPng = LoadImage.cargar(resPng.archivo)
        assertEquals(8, cargadaPng.bitsPixel)
        assertPixelesIguales(img, cargadaPng)

        val resPpm = SaveImage.guardar(img, File(tempDir.toFile(), "ec"), FormatoGuardado.NETPBM_ASCII)
        assertEquals("ppm", resPpm.archivo.extension)
        assertEquals(24, resPpm.bitsPixel)
        assertTrue(resPpm.archivo.readText().startsWith("P3\n"))
        val cargadaPpm = LoadImage.cargar(resPpm.archivo)
        assertPixelesIguales(img, cargadaPpm)
    }

    @Test
    fun `imagen a color verdadero mayor a 256 colores se guarda en 24 bpp en BMP, PNG y PPM P3`() {
        val ancho = 21
        val alto = 20
        val matriz = Array(alto) { y ->
            IntArray(ancho) { x ->
                Imagen.argb((x * 12) % 256, (y * 12) % 256, ((x + y) * 7) % 256)
            }
        }
        val img = Imagen(alto, ancho, matriz, bitsPixel = 24, nombreArchivo = "color.png")

        val resBmp = SaveImage.guardar(img, File(tempDir.toFile(), "color.bmp"), FormatoGuardado.BMP)
        assertEquals(24, resBmp.bitsPixel)
        val cargadaBmp = LoadImage.cargar(resBmp.archivo)
        assertEquals(24, cargadaBmp.bitsPixel)
        assertPixelesIguales(img, cargadaBmp)

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "color.png"), FormatoGuardado.PNG)
        assertEquals(24, resPng.bitsPixel)
        val cargadaPng = LoadImage.cargar(resPng.archivo)
        assertEquals(24, cargadaPng.bitsPixel)
        assertPixelesIguales(img, cargadaPng)

        val resPpm = SaveImage.guardar(img, File(tempDir.toFile(), "color.pbm"), FormatoGuardado.NETPBM_ASCII)
        assertEquals("ppm", resPpm.archivo.extension)
        assertEquals(24, resPpm.bitsPixel)
        val cargadaPpm = LoadImage.cargar(resPpm.archivo)
        assertPixelesIguales(img, cargadaPpm)
    }

    @Test
    fun `png con transparencia real conserva canal alfa en 32 bpp`() {
        val matriz = arrayOf(
            intArrayOf(Imagen.argb(255, 0, 0, 128), Imagen.argb(0, 255, 0, 255)),
            intArrayOf(Imagen.argb(0, 0, 255, 0), Imagen.argb(200, 100, 50, 200))
        )
        val img = Imagen(2, 2, matriz, bitsPixel = 32, nombreArchivo = "alpha.png")

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "alpha.png"), FormatoGuardado.PNG)
        assertEquals(32, resPng.bitsPixel)
        val cargadaPng = LoadImage.cargar(resPng.archivo)
        assertEquals(32, cargadaPng.bitsPixel)
        assertPixelesIguales(img, cargadaPng, compararAlfa = true)
    }

    @Test
    fun `imagen de un solo color se guarda sin error en 1 bpp`() {
        val matriz = Array(4) { IntArray(5) { Imagen.argb(255, 255, 255) } }
        val img = Imagen(4, 5, matriz, bitsPixel = 24, nombreArchivo = "blanca.png")

        val resBmp = SaveImage.guardar(img, File(tempDir.toFile(), "blanca.bmp"), FormatoGuardado.BMP)
        assertEquals(1, resBmp.bitsPixel)
        assertPixelesIguales(img, LoadImage.cargar(resBmp.archivo))

        val resPng = SaveImage.guardar(img, File(tempDir.toFile(), "blanca.png"), FormatoGuardado.PNG)
        assertEquals(1, resPng.bitsPixel)
        assertPixelesIguales(img, LoadImage.cargar(resPng.archivo))

        val resPbm = SaveImage.guardar(img, File(tempDir.toFile(), "blanca"), FormatoGuardado.NETPBM_ASCII)
        assertEquals("pbm", resPbm.archivo.extension)
        assertPixelesIguales(img, LoadImage.cargar(resPbm.archivo))
    }
}
