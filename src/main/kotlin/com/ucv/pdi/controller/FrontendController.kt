package com.ucv.pdi.controller

import com.ucv.pdi.model.DocumentoCapas
import com.ucv.pdi.model.HistogramSeries
import com.ucv.pdi.model.Historial
import com.ucv.pdi.model.ImageMetadata
import com.ucv.pdi.model.KernelInput
import com.ucv.pdi.model.LayerViewItem
import com.ucv.pdi.model.LineProfileSeries
import com.ucv.pdi.model.ProfileLineSelection
import com.ucv.pdi.model.ProfileMode
import com.ucv.pdi.model.TonalCurveSeries
import com.ucv.pdi.model.UiState
import javafx.scene.image.Image
import javafx.scene.paint.Color
import com.ucv.pdi.model.Imagen
import javafx.stage.Window
import java.util.UUID
import com.ucv.pdi.io.DepthAnalyzer
import com.ucv.pdi.io.FormatoGuardado
import com.ucv.pdi.io.LoadImage
import com.ucv.pdi.io.SaveImage
import com.ucv.pdi.model.Capa
import com.ucv.pdi.processing.ColorTransform
import com.ucv.pdi.processing.GeometryTransform
import com.ucv.pdi.processing.LocalTransform
import com.ucv.pdi.processing.imgAnalysis
import javafx.stage.FileChooser
import java.io.File

/**
 * Controlador del frontend (MVC).
 *
 * - Usa los métodos de la sección 1 para actualizar lo que se ve en pantalla desde tu lógica.
 * - Conecta tu propia implementación en los eventos de la sección 2.
 */

class FrontendController(val state: UiState = UiState()) {

    private val documento = DocumentoCapas()
    private val historial = Historial()

    // Helper 1: actualiza la pantalla a partir del documento actual
    private fun sincronizarUi() {
        setLayers(documento.toViewItems(), documento.activeLayerId)
        setHistoryFlags(historial.canUndo, historial.canRedo)

        // En Módulos 1 y 2 mostramos la capa activa (en Módulo 3 aquí llamarás LayerCompositor.compose(documento))
        val imagenVisible = documento.capaActiva?.imagen
        showImage(imagenVisible?.toFxImage())
    }

    // Helper 2: aplica cualquier transformación de los Módulos 5, 6 y 7 solo sobre la capa activa
    private fun editarCapaActiva(nombreOperacion: String, transformar: (Imagen) -> Imagen) {
        val capa = documento.capaActiva ?: run {
            setStatus("No hay ninguna capa activa.")
            return
        }
        historial.registrar(documento.crearSnapshot())
        val resultado = transformar(capa.imagen)
        capa.imagen = resultado

        // Si solo existe una capa y cambió de tamaño (ej. Zoom o Rotar 90°), ajustamos el lienzo
        if (documento.capas.size == 1) {
            documento.canvasAncho = resultado.ancho
            documento.canvasAlto = resultado.alto
        }

        sincronizarUi()
        onRefreshInfo()
        setStatus("Aplicado: $nombreOperacion")
    }

    private var ultimaCarpeta: File? = null

    private fun elegirArchivoImagen(owner: Window?, titulo: String): File? {
        val chooser = FileChooser().apply {
            title = titulo
            ultimaCarpeta?.takeIf { it.isDirectory }?.let { initialDirectory = it }
            extensionFilters.addAll(
                FileChooser.ExtensionFilter("Imágenes soportadas", "*.bmp", "*.png", "*.pbm", "*.pgm", "*.ppm"),
                FileChooser.ExtensionFilter("BMP / PNG", "*.bmp", "*.png"),
                FileChooser.ExtensionFilter("Netpbm (PBM, PGM, PPM)", "*.pbm", "*.pgm", "*.ppm")
            )
        }
        val file = chooser.showOpenDialog(owner)
        if (file != null) ultimaCarpeta = file.parentFile
        return file
    }

    // ==================== 1. ACTUALIZAR LA INTERFAZ ====================

    fun showImage(image: Image?, metadata: ImageMetadata? = null) {
        state.currentImage.set(image)
        if (metadata != null) state.metadata.set(metadata)
    }

    fun updateMetadata(metadata: ImageMetadata) = state.metadata.set(metadata)
    fun updateHistogram(data: HistogramSeries?) = state.histogram.set(data)
    fun updateTonalCurve(curve: TonalCurveSeries) = state.tonalCurve.set(curve)
    fun updateLineProfile(profile: LineProfileSeries?) = state.lineProfile.set(profile)
    fun setLayers(items: List<LayerViewItem>, activeId: String?) {
        state.layers.setAll(items)
        state.activeLayerId.set(activeId)
    }
    fun setSecondaryMaskName(name: String) = state.secondaryMaskName.set(name)
    fun setHistoryFlags(canUndo: Boolean, canRedo: Boolean) {
        state.canUndo.set(canUndo)
        state.canRedo.set(canRedo)
    }
    fun setStatus(message: String) = state.statusText.set(message)

    fun updateCursor(x: Int?, y: Int?) {
        val img = state.currentImage.get()
        val reader = img?.pixelReader
        if (img == null || reader == null || x == null || y == null ||
            x !in 0 until img.width.toInt() || y !in 0 until img.height.toInt()
        ) {
            state.cursorText.set("")
            return
        }
        val p = reader.getArgb(x, y)
        val r = (p ushr 16) and 0xFF
        val g = (p ushr 8) and 0xFF
        val b = p and 0xFF
        state.cursorText.set("($x, $y) RGB($r, $g, $b)")
    }

    fun clearProfileLine() {
        state.profileSelection.set(null)
        state.lineProfile.set(null)
    }

    // ==================== 2. EVENTOS DE LA INTERFAZ ====================

    // --- Archivo (Req. 16) ---
    fun onOpenFile(owner: Window?) {
        val file = elegirArchivoImagen(owner, "Abrir imagen") ?: return
        try {
            val imagen = LoadImage.cargar(file)
            historial.limpiar()
            documento.inicializarConImagen(imagen)
            state.fitReferenceSize.set(imagen.ancho.toDouble() to imagen.alto.toDouble())
            clearProfileLine()
            sincronizarUi()
            onRefreshInfo()
            updateTonalCurve(TonalCurveSeries.identity())
            setStatus("Cargada: ${imagen.nombreArchivo} (${imagen.ancho}×${imagen.alto}, ${imagen.bitsPixel} bpp, ${imagen.formatoOrigen})")
        } catch (e: Exception) {
            setStatus("Error al abrir ${file.name}: ${e.message}")
        }
    }

    fun onSaveFile(owner: Window?) {
        val imagen = documento.capaActiva?.imagen ?: run {
            setStatus("No hay ninguna imagen para guardar.")
            return
        }

        val analisis = DepthAnalyzer.analizar(imagen)
        val nombreBase = imagen.nombreArchivo.substringBeforeLast('.').ifBlank { "imagen" }

        val pngFilter = FileChooser.ExtensionFilter("PNG (${analisis.bppMinimoPng} bpp)", "*.png")
        val bmpFilter = FileChooser.ExtensionFilter("BMP (${analisis.bppMinimoOpaco} bpp)", "*.bmp")
        val netpbmFilter = FileChooser.ExtensionFilter(
            "Netpbm ASCII óptimo (${analisis.magicNetpbm} .${analisis.extensionNetpbm}, ${analisis.bppMinimoNetpbm} bpp)",
            "*.${analisis.extensionNetpbm}", "*.pbm", "*.pgm", "*.ppm"
        )

        val chooser = FileChooser().apply {
            title = "Guardar imagen"
            ultimaCarpeta?.takeIf { it.isDirectory }?.let { initialDirectory = it }
            initialFileName = nombreBase
            extensionFilters.addAll(pngFilter, bmpFilter, netpbmFilter)
            selectedExtensionFilter = when (imagen.formatoOrigen.uppercase()) {
                "BMP" -> bmpFilter
                "PBM", "PGM", "PPM" -> netpbmFilter
                else -> pngFilter
            }
        }

        val file = chooser.showSaveDialog(owner) ?: return
        ultimaCarpeta = file.parentFile

        val formato = when (file.extension.lowercase()) {
            "bmp" -> FormatoGuardado.BMP
            "png" -> FormatoGuardado.PNG
            "pbm", "pgm", "ppm", "pnm" -> FormatoGuardado.NETPBM_ASCII
            else -> when (chooser.selectedExtensionFilter) {
                bmpFilter -> FormatoGuardado.BMP
                netpbmFilter -> FormatoGuardado.NETPBM_ASCII
                else -> FormatoGuardado.PNG
            }
        }

        try {
            val res = SaveImage.guardar(imagen, file, formato)
            setStatus("Guardada: ${res.archivo.name} (${res.formatoDescripcion}, ${res.bitsPixel} bpp)")
        } catch (e: Exception) {
            setStatus("Error al guardar ${file.name}: ${e.message}")
        }
    }

    // --- Edición ---
    fun onUndo() {
        val previo = historial.deshacer(documento.crearSnapshot()) ?: return
        documento.restaurarSnapshot(previo)
        sincronizarUi()
        onRefreshInfo()
        setStatus("Deshacer aplicado.")
    }

    fun onRedo() {
        val siguiente = historial.rehacer(documento.crearSnapshot()) ?: return
        documento.restaurarSnapshot(siguiente)
        sincronizarUi()
        onRefreshInfo()
        setStatus("Rehacer aplicado.")
    }

    fun onResetOriginal() {
        val orig = documento.imagenOriginal ?: return
        historial.registrar(documento.crearSnapshot())
        documento.inicializarConImagen(orig.copy())
        sincronizarUi()
        onRefreshInfo()
        updateTonalCurve(TonalCurveSeries.identity())
        setStatus("Imagen restaurada al original.")
    }

    // --- Análisis (Req. 02, 04, 05, 15) ---
    fun onRefreshInfo() {
        val img = documento.capaActiva?.imagen ?: return
        updateMetadata(imgAnalysis.GeneralInfo(img))
        updateHistogram(imgAnalysis.Histograma(img))

        val sel = state.profileSelection.get()
        if (sel != null) {
            val cabe = sel.x0 in 0 until img.ancho && sel.x1 in 0 until img.ancho &&
                    sel.y0 in 0 until img.alto && sel.y1 in 0 until img.alto
            if (cabe) {
                updateLineProfile(imgAnalysis.perfilDeLinea(img, sel))
            } else {
                clearProfileLine()
            }
        }
        setStatus("Información actualizada.")
    }

    fun onProfileLineSelected(selection: ProfileLineSelection) {
        state.profileSelection.set(selection)
        val img = documento.capaActiva?.imagen ?: return
        val perfil = imgAnalysis.perfilDeLinea(img, selection)
        updateLineProfile(perfil)
        setStatus("Perfil (${selection.mode}): (${selection.x0},${selection.y0}) -> (${selection.x1},${selection.y1})")
    }

    fun onSelectHorizontalRow(rowY: Int) {
        val img = state.currentImage.get() ?: return
        val y = rowY.coerceIn(0, (img.height.toInt() - 1).coerceAtLeast(0))
        onProfileLineSelected(
            ProfileLineSelection(0, y, (img.width.toInt() - 1).coerceAtLeast(0), y, ProfileMode.HORIZONTAL)
        )
    }

    fun onSelectVerticalColumn(colX: Int) {
        val img = state.currentImage.get() ?: return
        val x = colX.coerceIn(0, (img.width.toInt() - 1).coerceAtLeast(0))
        onProfileLineSelected(
            ProfileLineSelection(x, 0, x, (img.height.toInt() - 1).coerceAtLeast(0), ProfileMode.VERTICAL)
        )
    }

    // --- Color y Puntuales (Req. 01, 03, 06, 07) ---
    fun onGrayscale(method: String) = editarCapaActiva("Escala de grises ($method)"){
        ColorTransform.EscalaGrises(method, it)
    }

    fun onColorScale(color: Color) = editarCapaActiva("Escala de color") {
        ColorTransform.EscalaColor(it, color)
    }

    fun onNegative() {
        editarCapaActiva("Negativo de Imagen") { ColorTransform.Negativo(it) }
        updateTonalCurve(imgAnalysis.CrearTonal("Negativo") { 255 - it })
    }

    fun onBrightnessContrast(brightness: Int, contrast: Double) {
        if (documento.capaActiva == null) return
        val curvaLUT = ColorTransform.crearCurvaBrilloContraste(brightness, contrast)
        editarCapaActiva("Brillo=$brightness, Contraste=${contrast.toInt()}") {
            ColorTransform.BrilloContraste(it, curvaLUT)
        }
        updateTonalCurve(curvaLUT)
    }

    fun onSingleThreshold(threshold: Int) {
        editarCapaActiva("Umbral sencillo: $threshold") {
            ColorTransform.UmbralSencillo(it, threshold)
        }
        updateTonalCurve(imgAnalysis.CrearTonal("Umbral $threshold") { if (it >= threshold) 255 else 0 })
    }

    fun onMultipleThreshold(thresholds: List<Int>) {
        if (thresholds.isEmpty()) {
            setStatus("Ingresa al menos un umbral válido (0..255).")
            return
        }
        if (documento.capaActiva == null) return
        editarCapaActiva("Umbral múltiple: ${thresholds.joinToString(", ")}") {
            ColorTransform.UmbralMultiple(it, thresholds)
        }
        updateTonalCurve(imgAnalysis.CrearTonal("Umbral múltiple") { r ->
            ColorTransform.nivelUmbral(r, thresholds)
        })
    }

    // --- Geometría (Req. 08, 09) ---
    fun onZoom(scaleFactor: Double, interpolation: String) =
        editarCapaActiva("Zoom %.2fx (%s)".format(scaleFactor, interpolation)) {
            GeometryTransform.Zoom(it, interpolation, scaleFactor)
        }

    fun onRotate(direction: String) = editarCapaActiva("Rotar $direction") {
        GeometryTransform.RotarGrados(it, direction)
    }

    fun onFlip(axis: String) = editarCapaActiva("Espejo $axis") {
        GeometryTransform.Rotar(it, axis)
    }

    // --- Filtros y Kernel Arbitrario (Req. 10–14, 19) ---
    fun onMeanFilter(rows: Int, cols: Int) =
        editarCapaActiva("Filtro promedio ${rows}x$cols") {
            LocalTransform.Promedio(it, rows, cols)
        }

    fun onMedianFilter(rows: Int, cols: Int) =
        editarCapaActiva("Filtro mediana ${rows}x$cols") {
            LocalTransform.Mediana(it, rows, cols)
        }

    fun onGaussianFilter(rows: Int, cols: Int, sigma: Double) =
        editarCapaActiva("Filtro Gaussiano ${rows}x$cols (sigma=%.2f)".format(sigma)) {
            LocalTransform.Gaussiano(it, rows, cols, sigma)
        }

    fun onEdgeFilter(
        operator: String,
        rows: Int,
        cols: Int,
        direction: String = "Ambos",
        relief: Boolean = false
    ) {
        val sufijo = if (relief && direction != "Ambos") "$direction, +128" else direction
        when (operator) {
            "Sobel" -> editarCapaActiva("Bordes Sobel ${rows}x$cols ($sufijo)") {
                LocalTransform.Sobel(it, rows, cols, direccion = direction, relieve = relief)
            }
            "Prewitt" -> editarCapaActiva("Bordes Prewitt ${rows}x$cols ($sufijo)") {
                LocalTransform.Prewitt(it, rows, cols, direccion = direction, relieve = relief)
            }
            "Roberts" -> editarCapaActiva("Bordes Roberts ${rows}x$cols ($sufijo)") {
                LocalTransform.Roberts(it, rows, cols, direccion = direction, relieve = relief)
            }
            else -> setStatus("Bordes $operator ${rows}x$cols ($sufijo)")
        }
    }

    fun onGradientFilter(
        rows: Int,
        cols: Int,
        direction: String = "Ambos",
        relief: Boolean = false
    ) {
        val sufijo = if (relief && direction != "Ambos") "$direction, +128" else direction
        editarCapaActiva("Gradiente ${rows}x$cols ($sufijo)") {
            LocalTransform.Gradiente(it, rows, cols, direccion = direction, relieve = relief)
        }
    }
    fun onSharpenFilter(rows: Int, cols: Int, strength: Double) =
        editarCapaActiva("Perfilado ${rows}x$cols (fuerza=%.2f)".format(strength)) {
            LocalTransform.Perfilado(it, rows, cols, strength)
        }

    fun onCustomKernel(kernel: KernelInput) =
        editarCapaActiva("Kernel ${kernel.rows}x${kernel.cols} (${kernel.goal})") {
            LocalTransform.KernelPersonalizado(it, kernel)
        }

    // --- Capas (Req. 17) ---
    fun onLayerSelected(layerId: String?) {
        state.activeLayerId.set(layerId)
        setStatus("Capa activa: ${state.activeLayer?.name ?: "-"}")
    }

    fun onLayerAddFromFile(owner: Window?) {
        val file = elegirArchivoImagen(owner, "Añadir capa desde archivo") ?: return
        try {
            val imagen = LoadImage.cargar(file)
            historial.registrar(documento.crearSnapshot())
            documento.agregarCapaArriba(Capa(nombre = imagen.nombreArchivo, imagen = imagen))
            if (state.fitReferenceSize.get() == null) {
                state.fitReferenceSize.set(imagen.ancho.toDouble() to imagen.alto.toDouble())
            }
            sincronizarUi()
            setStatus("Capa añadida: ${imagen.nombreArchivo} (${imagen.ancho}×${imagen.alto})")
        } catch (e: Exception) {
            setStatus("Error al añadir capa ${file.name}: ${e.message}")
        }
    }

    fun onLayerAddEmpty() {
        val item = LayerViewItem(UUID.randomUUID().toString(), "Vacía ${state.layers.size + 1}")
        state.layers.add(0, item)
        state.activeLayerId.set(item.id)
        setStatus("Nueva capa vacía")
    }

    fun onLayerDuplicate(layerId: String) {
        val idx = state.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return
        val src = state.layers[idx]
        val copy = src.copy(id = UUID.randomUUID().toString(), name = "${src.name} copia")
        state.layers.add(idx, copy)
        state.activeLayerId.set(copy.id)
        setStatus("Capa duplicada: ${copy.name}")
    }

    fun onLayerDelete(layerId: String) {
        val idx = state.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return
        state.layers.removeAt(idx)
        val next = state.layers.getOrNull(idx.coerceAtMost(state.layers.lastIndex))?.id
        state.activeLayerId.set(next)
        setStatus("Capa eliminada")
    }

    fun onLayerMoveUp(layerId: String) {
        val idx = state.layers.indexOfFirst { it.id == layerId }
        if (idx <= 0) return
        val item = state.layers.removeAt(idx)
        state.layers.add(idx - 1, item)
        state.activeLayerId.set(item.id)
    }

    fun onLayerMoveDown(layerId: String) {
        val idx = state.layers.indexOfFirst { it.id == layerId }
        if (idx < 0 || idx >= state.layers.lastIndex) return
        val item = state.layers.removeAt(idx)
        state.layers.add(idx + 1, item)
        state.activeLayerId.set(item.id)
    }

    fun onLayerRename(layerId: String, newName: String) {
        val name = newName.trim()
        if (name.isEmpty()) return
        updateLayer(layerId) { it.copy(name = name) }
        setStatus("Capa renombrada: $name")
    }

    fun onLayerVisibility(layerId: String, visible: Boolean) {
        updateLayer(layerId) { it.copy(visible = visible) }
    }

    fun onLayerOpacity(layerId: String, opacity: Double) {
        updateLayer(layerId) { it.copy(opacity = opacity.coerceIn(0.0, 1.0)) }
    }

    fun onLayerBlendMode(layerId: String, blendMode: String) {
        updateLayer(layerId) { it.copy(blendMode = blendMode) }
        setStatus("Modo de fusión: $blendMode")
    }

    fun onLayerTransform(layerId: String, dx: Int, dy: Int, scale: Double) {
        updateLayer(layerId) { it.copy(dx = dx, dy = dy, scale = scale.coerceIn(0.1, 4.0)) }
        setStatus("Transformar capa: dx=$dx, dy=$dy, escala=%.2fx".format(scale))
    }

    fun onFlattenLayers() = setStatus("Acoplar capas (Flatten)")

    private fun updateLayer(id: String, updater: (LayerViewItem) -> LayerViewItem) {
        val idx = state.layers.indexOfFirst { it.id == id }
        if (idx >= 0) state.layers[idx] = updater(state.layers[idx])
    }

    // --- Operaciones Lógicas y Enmascaramiento (Req. 22) ---
    fun onLoadSecondaryMask(owner: Window?) {
        setStatus("Cargar segunda imagen / máscara...")
    }

    fun onGenerateBinaryMask(shape: String, sizePercent: Int, inverted: Boolean) {
        val name = "$shape ($sizePercent%${if (inverted) ", inv" else ""})"
        setSecondaryMaskName(name)
        setStatus("Máscara generada: $name")
    }

    fun onClearSecondaryMask() {
        setSecondaryMaskName("Ninguna")
        setStatus("Máscara limpiada")
    }

    fun onBitwiseOp(operator: String, sizePolicy: String) {
        setStatus("Operación $operator ($sizePolicy)")
    }

    fun onApplyBinaryMask(sizePolicy: String) {
        setStatus("Enmascaramiento binario ($sizePolicy)")
    }
}
