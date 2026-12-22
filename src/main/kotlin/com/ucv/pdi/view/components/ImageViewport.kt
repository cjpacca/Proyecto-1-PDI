package com.ucv.pdi.view.components

import com.ucv.pdi.controller.FrontendController
import com.ucv.pdi.model.ProfileLineSelection
import com.ucv.pdi.model.ProfileMode
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.Cursor
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.image.ImageView
import javafx.scene.layout.Pane
import javafx.scene.layout.Region
import javafx.scene.layout.StackPane
import javafx.scene.paint.Color
import javafx.scene.shape.Line
import kotlin.math.floor

/**
 * Visor central simple: ajusta la imagen al espacio disponible al abrirla,
 * lee coordenadas (x, y) al mover el mouse y permite trazar la línea de perfil (Req. 15).
 */
class ImageViewport(private val controller: FrontendController) : ScrollPane() {

    private val state = controller.state

    private val imageView = ImageView().apply {
        isSmooth = false
        isPreserveRatio = true
    }

    private val profileLine = Line().apply {
        stroke = Color.RED
        strokeWidth = 1.5
        isMouseTransparent = true
        isVisible = false
    }

    private val overlay = Pane(profileLine).apply {
        isMouseTransparent = true
    }

    private val emptyLabel = Label("Sin imagen cargada (Archivo → Abrir)").apply {
        style = "-fx-text-fill: #666666;"
    }

    private val imageBox = StackPane(imageView, overlay).apply {
        alignment = Pos.TOP_LEFT
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE)
    }

    private val container = StackPane(emptyLabel, imageBox).apply {
        alignment = Pos.CENTER
        padding = Insets(16.0)
        style = "-fx-background-color: #dcdcdc;"
    }

    private var startX = 0
    private var startY = 0
    private var displayScale = 1.0

    init {
        content = container
        isFitToWidth = true
        isFitToHeight = true

        imageBox.isVisible = false

        state.currentImage.addListener { _, _, img ->
            imageView.image = img
            val hasImg = img != null
            imageBox.isVisible = hasImg
            emptyLabel.isVisible = !hasImg
            updateDisplaySize()
            updateLineOverlay(state.profileSelection.get())
        }

        state.fitReferenceSize.addListener { _, _, _ ->
            hvalue = 0.0
            vvalue = 0.0
            updateDisplaySize()
            updateLineOverlay(state.profileSelection.get())
        }

        widthProperty().addListener { _, _, _ ->
            updateDisplaySize()
            updateLineOverlay(state.profileSelection.get())
        }

        heightProperty().addListener { _, _, _ ->
            updateDisplaySize()
            updateLineOverlay(state.profileSelection.get())
        }

        state.profileSelection.addListener { _, _, sel ->
            updateLineOverlay(sel)
        }

        state.lineToolActive.addListener { _, _, active ->
            imageBox.cursor = if (active) Cursor.CROSSHAIR else Cursor.DEFAULT
        }

        imageBox.setOnMouseMoved { e ->
            controller.updateCursor(toImageCoord(e.x), toImageCoord(e.y))
        }
        imageBox.setOnMouseExited {
            controller.updateCursor(null, null)
        }

        imageBox.setOnMousePressed { e ->
            if (!state.lineToolActive.get()) return@setOnMousePressed
            startX = toImageCoord(e.x)
            startY = toImageCoord(e.y)
            emitSelection(startX, startY, startX, startY)
        }

        imageBox.setOnMouseDragged { e ->
            if (!state.lineToolActive.get()) return@setOnMouseDragged
            val x = toImageCoord(e.x)
            val y = toImageCoord(e.y)
            controller.updateCursor(x, y)
            emitSelection(startX, startY, x, y)
        }
    }

    private fun updateDisplaySize() {
        val img = state.currentImage.get() ?: return
        if (img.width <= 0.0 || img.height <= 0.0) return

        val availW = width - snappedLeftInset() - snappedRightInset() -
            container.padding.left - container.padding.right - 2.0
        val availH = height - snappedTopInset() - snappedBottomInset() -
            container.padding.top - container.padding.bottom - 2.0

        val ref = state.fitReferenceSize.get()
        val (fitW, fitH) = when {
            ref == null -> img.width to img.height
            img.width == ref.second && img.height == ref.first -> ref.second to ref.first
            else -> ref
        }

        displayScale = if (availW > 0.0 && availH > 0.0 && fitW > 0.0 && fitH > 0.0) {
            minOf(1.0, availW / fitW, availH / fitH)
        } else {
            1.0
        }

        val displayedW = (img.width * displayScale).coerceAtLeast(1.0)
        val displayedH = (img.height * displayScale).coerceAtLeast(1.0)

        imageView.isSmooth = displayScale < 1.0
        imageView.fitWidth = displayedW
        imageView.fitHeight = displayedH
        overlay.setPrefSize(displayedW, displayedH)
        overlay.setMaxSize(displayedW, displayedH)
    }

    private fun toImageCoord(displayCoord: Double): Int =
        floor(displayCoord / displayScale).toInt()

    private fun emitSelection(x0: Int, y0: Int, x1: Int, y1: Int) {
        val img = state.currentImage.get() ?: return
        val maxX = (img.width.toInt() - 1).coerceAtLeast(0)
        val maxY = (img.height.toInt() - 1).coerceAtLeast(0)
        val cx0 = x0.coerceIn(0, maxX)
        val cy0 = y0.coerceIn(0, maxY)
        val cx1 = x1.coerceIn(0, maxX)
        val cy1 = y1.coerceIn(0, maxY)

        val mode = state.profileMode.get()
        val sel = when (mode) {
            ProfileMode.HORIZONTAL -> ProfileLineSelection(0, cy1, maxX, cy1, mode)
            ProfileMode.VERTICAL -> ProfileLineSelection(cx1, 0, cx1, maxY, mode)
            ProfileMode.SEGMENT -> ProfileLineSelection(cx0, cy0, cx1, cy1, mode)
        }
        controller.onProfileLineSelected(sel)
    }

    private fun updateLineOverlay(sel: ProfileLineSelection?) {
        if (sel == null || state.currentImage.get() == null) {
            profileLine.isVisible = false
            return
        }
        profileLine.startX = sel.x0 * displayScale
        profileLine.startY = sel.y0 * displayScale
        profileLine.endX = sel.x1 * displayScale
        profileLine.endY = sel.y1 * displayScale
        profileLine.isVisible = true
    }
}
