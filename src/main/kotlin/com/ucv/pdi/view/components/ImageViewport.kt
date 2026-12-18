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

/**
 * Visor central simple: muestra la imagen a tamaño real 1:1 en un ScrollPane,
 * lee coordenadas (x, y) al mover el mouse y permite trazar la línea de perfil (Req. 15).
 */
class ImageViewport(private val controller: FrontendController) : ScrollPane() {

    private val state = controller.state

    private val imageView = ImageView().apply {
        isSmooth = false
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
            if (img != null) {
                overlay.setPrefSize(img.width, img.height)
                overlay.setMaxSize(img.width, img.height)
            }
            updateLineOverlay(state.profileSelection.get())
        }

        state.profileSelection.addListener { _, _, sel ->
            updateLineOverlay(sel)
        }

        state.lineToolActive.addListener { _, _, active ->
            imageBox.cursor = if (active) Cursor.CROSSHAIR else Cursor.DEFAULT
        }

        imageBox.setOnMouseMoved { e ->
            controller.updateCursor(e.x.toInt(), e.y.toInt())
        }
        imageBox.setOnMouseExited {
            controller.updateCursor(null, null)
        }

        imageBox.setOnMousePressed { e ->
            if (!state.lineToolActive.get()) return@setOnMousePressed
            startX = e.x.toInt()
            startY = e.y.toInt()
            emitSelection(startX, startY, startX, startY)
        }

        imageBox.setOnMouseDragged { e ->
            if (!state.lineToolActive.get()) return@setOnMouseDragged
            val x = e.x.toInt()
            val y = e.y.toInt()
            controller.updateCursor(x, y)
            emitSelection(startX, startY, x, y)
        }
    }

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
        profileLine.startX = sel.x0.toDouble()
        profileLine.startY = sel.y0.toDouble()
        profileLine.endX = sel.x1.toDouble()
        profileLine.endY = sel.y1.toDouble()
        profileLine.isVisible = true
    }
}
