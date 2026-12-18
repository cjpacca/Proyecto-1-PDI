package com.ucv.pdi.view.components

import com.ucv.pdi.controller.FrontendController
import com.ucv.pdi.model.ProfileMode
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.control.Separator
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox

/**
 * Pestaña de Análisis del panel derecho:
 * Información (Req. 02), Histograma (Req. 05), Curva Tonal (Req. 04) y Perfil de Línea (Req. 15).
 */
class AnalysisPane(private val controller: FrontendController) : ScrollPane() {

    private val state = controller.state

    private val fileLabel = Label("-")
    private val dimsLabel = Label("-")
    private val bppLabel = Label("-")
    private val colorsLabel = Label("-")

    private val histChart = HistogramChart()
    private val curveChart = TonalCurveChart()
    private val profileChart = LineProfileChart()

    init {
        isFitToWidth = true

        // Información (Req. 02)
        val infoGrid = GridPane().apply {
            hgap = 8.0
            vgap = 4.0
            add(Label("Archivo:"), 0, 0); add(fileLabel, 1, 0)
            add(Label("Dimensiones:"), 0, 1); add(dimsLabel, 1, 1)
            add(Label("Bits/píxel:"), 0, 2); add(bppLabel, 1, 2)
            add(Label("Colores únicos:"), 0, 3); add(colorsLabel, 1, 3)
        }
        val refreshBtn = Button("Actualizar info").apply {
            setOnAction { controller.onRefreshInfo() }
        }

        // Histograma (Req. 05)
        val cbR = CheckBox("R").apply { isSelected = true; setOnAction { histChart.showR = isSelected } }
        val cbG = CheckBox("G").apply { isSelected = true; setOnAction { histChart.showG = isSelected } }
        val cbB = CheckBox("B").apply { isSelected = true; setOnAction { histChart.showB = isSelected } }
        val cbGray = CheckBox("Gris").apply { isSelected = true; setOnAction { histChart.showGray = isSelected } }
        val histChecks = HBox(8.0, cbR, cbG, cbB, cbGray)

        // Perfil de Línea (Req. 15)
        val modeCombo = ComboBox<ProfileMode>().apply {
            items.addAll(ProfileMode.entries)
            value = state.profileMode.get()
            valueProperty().addListener { _, _, m -> if (m != null) state.profileMode.set(m) }
        }
        val rowSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(0, 5000, 0)).apply {
            isEditable = true
            prefWidth = 75.0
        }
        val colSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(0, 5000, 0)).apply {
            isEditable = true
            prefWidth = 75.0
        }
        val rowBtn = Button("Fila").apply { setOnAction { controller.onSelectHorizontalRow(rowSpinner.value) } }
        val colBtn = Button("Col").apply { setOnAction { controller.onSelectVerticalColumn(colSpinner.value) } }
        val clearLineBtn = Button("Limpiar").apply { setOnAction { controller.clearProfileLine() } }

        content = VBox(
            8.0,
            boldLabel("Información de imagen"),
            infoGrid,
            refreshBtn,
            Separator(),
            boldLabel("Histograma"),
            histChecks,
            histChart,
            Separator(),
            boldLabel("Curva tonal"),
            curveChart,
            Separator(),
            boldLabel("Perfil de línea"),
            HBox(6.0, Label("Modo:"), modeCombo, clearLineBtn).apply { alignment = Pos.CENTER_LEFT },
            HBox(6.0, rowSpinner, rowBtn, colSpinner, colBtn).apply { alignment = Pos.CENTER_LEFT },
            profileChart
        ).apply {
            padding = Insets(10.0)
        }

        // Enlaces con el estado
        state.metadata.addListener { _, _, m ->
            fileLabel.text = m.fileName
            dimsLabel.text = m.dimensions
            bppLabel.text = m.bitsPerPixel
            colorsLabel.text = m.uniqueColors
        }
        state.histogram.addListener { _, _, h -> histChart.data = h }
        state.tonalCurve.addListener { _, _, c -> if (c != null) curveChart.data = c }
        state.lineProfile.addListener { _, _, p -> profileChart.data = p }
        state.currentImage.addListener { _, _, img ->
            if (img != null) {
                val maxH = (img.height.toInt() - 1).coerceAtLeast(0)
                val maxW = (img.width.toInt() - 1).coerceAtLeast(0)
                rowSpinner.valueFactory = SpinnerValueFactory.IntegerSpinnerValueFactory(0, maxH, maxH / 2)
                colSpinner.valueFactory = SpinnerValueFactory.IntegerSpinnerValueFactory(0, maxW, maxW / 2)
            }
        }
    }

    private fun boldLabel(text: String) = Label(text).apply {
        style = "-fx-font-weight: bold;"
    }
}
