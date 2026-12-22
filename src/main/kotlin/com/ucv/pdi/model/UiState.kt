package com.ucv.pdi.model

import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.scene.image.Image

enum class ProfileMode(val label: String) {
    HORIZONTAL("Horizontal"),
    VERTICAL("Vertical"),
    SEGMENT("Segmento");

    override fun toString(): String = label
}

data class ProfileLineSelection(
    val x0: Int,
    val y0: Int,
    val x1: Int,
    val y1: Int,
    val mode: ProfileMode = ProfileMode.HORIZONTAL
)

data class ImageMetadata(
    val fileName: String = "-",
    val dimensions: String = "-",
    val bitsPerPixel: String = "-",
    val uniqueColors: String = "-"
)

class HistogramSeries(
    val red: IntArray,
    val green: IntArray,
    val blue: IntArray,
    val gray: IntArray
)

class TonalCurveSeries(
    val lut: IntArray,
    val label: String = "Identidad"
) {
    companion object {
        fun identity(): TonalCurveSeries = TonalCurveSeries(IntArray(256) { it }, "Identidad")
    }
}

class LineProfileSeries(
    val label: String,
    val red: IntArray,
    val green: IntArray,
    val blue: IntArray,
    val gray: IntArray
)

data class KernelInput(
    val rows: Int,
    val cols: Int,
    val weights: DoubleArray,
    val divisor: Double,
    val offset: Double,
    val goal: String
)

data class LayerViewItem(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val opacity: Double = 1.0,
    val blendMode: String = "Normal",
    val dx: Int = 0,
    val dy: Int = 0,
    val scale: Double = 1.0
)

/**
 * Estado observable de la interfaz (MVC - Model de UI).
 */
class UiState {
    val currentImage = SimpleObjectProperty<Image?>(null)
    val fitReferenceSize = SimpleObjectProperty<Pair<Double, Double>?>(null)
    val metadata = SimpleObjectProperty(ImageMetadata())

    val histogram = SimpleObjectProperty<HistogramSeries?>(null)
    val tonalCurve = SimpleObjectProperty(TonalCurveSeries.identity())
    val lineProfile = SimpleObjectProperty<LineProfileSeries?>(null)
    val profileSelection = SimpleObjectProperty<ProfileLineSelection?>(null)

    val lineToolActive = SimpleBooleanProperty(false)
    val profileMode = SimpleObjectProperty(ProfileMode.HORIZONTAL)

    val kernelRows = SimpleIntegerProperty(3)
    val kernelCols = SimpleIntegerProperty(3)

    val layers: ObservableList<LayerViewItem> = FXCollections.observableArrayList()
    val activeLayerId = SimpleStringProperty(null)

    val secondaryMaskName = SimpleStringProperty("Ninguna")

    val canUndo = SimpleBooleanProperty(false)
    val canRedo = SimpleBooleanProperty(false)
    val cursorText = SimpleStringProperty("")
    val statusText = SimpleStringProperty("Listo.")

    val activeLayer: LayerViewItem?
        get() = layers.firstOrNull { it.id == activeLayerId.get() }

    fun setKernelSize(rows: Int, cols: Int) {
        val r = rows.coerceIn(1, 7)
        var c = cols.coerceIn(1, 7)
        if (r == 1 && c == 1) c = 2
        kernelRows.set(r)
        kernelCols.set(c)
    }
}
