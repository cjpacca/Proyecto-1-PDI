package com.ucv.pdi.view.components

import com.ucv.pdi.controller.FrontendController
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ColorPicker
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.control.Separator
import javafx.scene.control.Slider
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TextField
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox
import javafx.scene.paint.Color
import javafx.stage.Window

/**
 * Panel izquierdo simple con 4 pestañas para las operaciones de la tarea:
 * Color (01, 03, 06, 07), Geometría (08, 09), Filtros (10–14, 19) y Lógica (22).
 */
class OperationsPane(
    private val controller: FrontendController,
    private val ownerWindowProvider: () -> Window?
) : TabPane() {

    private val state = controller.state

    init {
        prefWidth = 280.0
        minWidth = 260.0
        tabClosingPolicy = TabClosingPolicy.UNAVAILABLE

        tabs.addAll(
            Tab("Color", scroll(buildColorTab())),
            Tab("Geom.", scroll(buildGeometryTab())),
            Tab("Filtros", scroll(buildFiltersTab())),
            Tab("Lógica", scroll(buildLogicTab()))
        )
    }

    private fun buildColorTab(): VBox {
        // Req. 01: Escala de grises y de color
        val grayCombo = ComboBox<String>().apply {
            items.addAll("Luminancia", "Promedio")
            value = "Luminancia"
            maxWidth = Double.MAX_VALUE
        }
        val colorPicker = ColorPicker(Color.STEELBLUE).apply { maxWidth = Double.MAX_VALUE }

        // Req. 06: Brillo y contraste
        val brightLabel = Label("0")
        val brightSlider = Slider(-255.0, 255.0, 0.0).apply {
            valueProperty().addListener { _, _, v -> brightLabel.text = v.toInt().toString() }
        }
        val contrastLabel = Label("0")
        val contrastSlider = Slider(-100.0, 100.0, 0.0).apply {
            valueProperty().addListener { _, _, v -> contrastLabel.text = v.toInt().toString() }
        }

        // Req. 07: Umbralización sencilla y múltiple
        val threshLabel = Label("128")
        val threshSlider = Slider(0.0, 255.0, 128.0).apply {
            valueProperty().addListener { _, _, v -> threshLabel.text = v.toInt().toString() }
        }
        val multiField = TextField("85, 170").apply {
            promptText = "Ej: 64, 128, 192"
        }

        return VBox(
            8.0,
            boldLabel("Color (Req. 01 y 03)"),
            grayCombo,
            btn("Escala de grises") { controller.onGrayscale(grayCombo.value) },
            colorPicker,
            btn("Escala de color") { controller.onColorScale(colorPicker.value) },
            btn("Negativo") { controller.onNegative() },
            Separator(),
            boldLabel("Brillo y contraste (Req. 06)"),
            HBox(8.0, Label("Brillo:"), brightLabel),
            brightSlider,
            HBox(8.0, Label("Contraste:"), contrastLabel),
            contrastSlider,
            btn("Aplicar brillo/contraste") {
                controller.onBrightnessContrast(brightSlider.value.toInt(), contrastSlider.value)
            },
            Separator(),
            boldLabel("Umbralización (Req. 07)"),
            HBox(8.0, Label("Umbral:"), threshLabel),
            threshSlider,
            btn("Umbral sencillo") { controller.onSingleThreshold(threshSlider.value.toInt()) },
            Label("Múltiple (separados por coma):"),
            multiField,
            btn("Umbral múltiple") {
                val values = multiField.text.split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 0..255 }
                    .distinct()
                    .sorted()
                controller.onMultipleThreshold(values)
            }
        )
    }

    private fun buildGeometryTab(): VBox {
        // Req. 08: Zoom
        val factorSpinner = Spinner<Double>(SpinnerValueFactory.DoubleSpinnerValueFactory(0.25, 4.0, 2.0, 0.25)).apply {
            isEditable = true
            maxWidth = Double.MAX_VALUE
        }
        val interpCombo = ComboBox<String>().apply {
            items.addAll("Vecino Más Próximo", "Interpolación Bilineal")
            value = "Interpolación Bilineal"
            maxWidth = Double.MAX_VALUE
        }

        // Req. 09: Rotación y espejos
        val rotGrid = GridPane().apply {
            hgap = 6.0
            vgap = 6.0
            add(btn("90° Izq.") { controller.onRotate("90° antihorario") }, 0, 0)
            add(btn("90° Der.") { controller.onRotate("90° horario") }, 1, 0)
            add(btn("180°") { controller.onRotate("180°") }, 0, 1, 2, 1)
            add(btn("Espejo Horiz.") { controller.onFlip("Horizontal") }, 0, 2)
            add(btn("Espejo Vert.") { controller.onFlip("Vertical") }, 1, 2)
        }

        return VBox(
            8.0,
            boldLabel("Zoom / Escalado (Req. 08)"),
            Label("Factor de escala:"),
            factorSpinner,
            Label("Interpolación:"),
            interpCombo,
            btn("Aplicar Zoom") { controller.onZoom(factorSpinner.value, interpCombo.value) },
            Separator(),
            boldLabel("Rotación y espejos (Req. 09)"),
            rotGrid
        )
    }

    private fun buildFiltersTab(): VBox {
        // Req. 14: Tamaño del kernel (2x1 ó 1x2 hasta 7x7)
        val rowsSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(1, 7, state.kernelRows.get())).apply {
            prefWidth = 70.0
        }
        val colsSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(1, 7, state.kernelCols.get())).apply {
            prefWidth = 70.0
        }

        fun syncSize() {
            val r = rowsSpinner.value
            var c = colsSpinner.value
            if (r == 1 && c == 1) {
                c = 2
                colsSpinner.valueFactory.value = 2
            }
            state.setKernelSize(r, c)
        }
        rowsSpinner.valueProperty().addListener { _, _, _ -> syncSize() }
        colsSpinner.valueProperty().addListener { _, _, _ -> syncSize() }

        val sigmaSpinner = Spinner<Double>(SpinnerValueFactory.DoubleSpinnerValueFactory(0.2, 5.0, 1.0, 0.2)).apply {
            isEditable = true
            prefWidth = 80.0
        }
        val sharpSpinner = Spinner<Double>(SpinnerValueFactory.DoubleSpinnerValueFactory(0.2, 3.0, 1.0, 0.2)).apply {
            isEditable = true
            prefWidth = 80.0
        }
        val edgeDirCombo = ComboBox<String>().apply {
            items.addAll("Ambos", "X", "Y")
            value = "Ambos"
            maxWidth = Double.MAX_VALUE
        }
        val edgeReliefCheck = CheckBox("Relieve (+128)").apply {
            isDisable = true
        }
        edgeDirCombo.valueProperty().addListener { _, _, dir ->
            edgeReliefCheck.isDisable = (dir == "Ambos")
        }

        return VBox(
            8.0,
            boldLabel("Tamaño del kernel (Req. 14)"),
            HBox(8.0, Label("Filas:"), rowsSpinner, Label("Cols:"), colsSpinner).apply {
                alignment = Pos.CENTER_LEFT
            },
            Separator(),
            boldLabel("Suavizado (Req. 10)"),
            btn("Promedio") { controller.onMeanFilter(state.kernelRows.get(), state.kernelCols.get()) },
            btn("Mediana") { controller.onMedianFilter(state.kernelRows.get(), state.kernelCols.get()) },
            HBox(8.0, Label("Sigma:"), sigmaSpinner).apply { alignment = Pos.CENTER_LEFT },
            btn("Gaussiano") {
                controller.onGaussianFilter(state.kernelRows.get(), state.kernelCols.get(), sigmaSpinner.value)
            },
            Separator(),
            boldLabel("Bordes y perfilado (Req. 11–13)"),
            HBox(8.0, Label("Dirección:"), edgeDirCombo).apply { alignment = Pos.CENTER_LEFT },
            edgeReliefCheck,
            btn("Sobel") { controller.onEdgeFilter("Sobel", state.kernelRows.get(), state.kernelCols.get(), edgeDirCombo.value, edgeReliefCheck.isSelected) },
            btn("Prewitt") { controller.onEdgeFilter("Prewitt", state.kernelRows.get(), state.kernelCols.get(), edgeDirCombo.value, edgeReliefCheck.isSelected) },
            btn("Roberts") { controller.onEdgeFilter("Roberts", state.kernelRows.get(), state.kernelCols.get(), edgeDirCombo.value, edgeReliefCheck.isSelected) },
            btn("Gradiente") { controller.onGradientFilter(state.kernelRows.get(), state.kernelCols.get(), edgeDirCombo.value, edgeReliefCheck.isSelected) },
            HBox(8.0, Label("Fuerza:"), sharpSpinner).apply { alignment = Pos.CENTER_LEFT },
            btn("Perfilado") {
                controller.onSharpenFilter(state.kernelRows.get(), state.kernelCols.get(), sharpSpinner.value)
            },
            Separator(),
            boldLabel("Kernel arbitrario (Req. 19)"),
            btn("Definir kernel...") {
                val dialog = KernelEditorDialog(state.kernelRows.get(), state.kernelCols.get())
                dialog.initOwner(ownerWindowProvider())
                dialog.showAndWait().ifPresent { controller.onCustomKernel(it) }
            }
        )
    }

    private fun buildLogicTab(): VBox {
        // Req. 22: Operaciones lógicas bit a bit y enmascaramiento binario
        val maskLabel = Label().apply {
            textProperty().bind(state.secondaryMaskName)
            isWrapText = true
        }
        val shapeCombo = ComboBox<String>().apply {
            items.addAll("Rectángulo", "Círculo", "Franja horizontal", "Franja vertical")
            value = "Círculo"
            maxWidth = Double.MAX_VALUE
        }
        val sizeSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(10, 100, 50, 5)).apply {
            prefWidth = 80.0
        }
        val invertCheck = CheckBox("Invertir máscara")

        val policyCombo = ComboBox<String>().apply {
            items.addAll("Recortar al mínimo", "Rellenar con 0", "Reescalar máscara")
            value = "Recortar al mínimo"
            maxWidth = Double.MAX_VALUE
        }

        val opsGrid = GridPane().apply {
            hgap = 6.0
            vgap = 6.0
            add(btn("AND") { controller.onBitwiseOp("AND", policyCombo.value) }, 0, 0)
            add(btn("OR") { controller.onBitwiseOp("OR", policyCombo.value) }, 1, 0)
            add(btn("XOR") { controller.onBitwiseOp("XOR", policyCombo.value) }, 2, 0)
            add(btn("NOT") { controller.onBitwiseOp("NOT", policyCombo.value) }, 0, 1)
            add(btn("NAND") { controller.onBitwiseOp("NAND", policyCombo.value) }, 1, 1)
            add(btn("NOR") { controller.onBitwiseOp("NOR", policyCombo.value) }, 2, 1)
        }

        return VBox(
            8.0,
            boldLabel("2da imagen / máscara (Req. 22)"),
            HBox(6.0, Label("Actual:"), maskLabel),
            HBox(
                6.0,
                btn("Cargar...") { controller.onLoadSecondaryMask(ownerWindowProvider()) },
                Button("Quitar").apply { setOnAction { controller.onClearSecondaryMask() } }
            ),
            Separator(),
            Label("Generar máscara binaria:"),
            shapeCombo,
            HBox(8.0, Label("Tamaño (%):"), sizeSpinner).apply { alignment = Pos.CENTER_LEFT },
            invertCheck,
            btn("Generar máscara") {
                controller.onGenerateBinaryMask(shapeCombo.value, sizeSpinner.value, invertCheck.isSelected)
            },
            Separator(),
            Label("Diferencia de tamaño:"),
            policyCombo,
            Label("Operaciones bit a bit:"),
            opsGrid,
            btn("Aplicar enmascaramiento") { controller.onApplyBinaryMask(policyCombo.value) }
        )
    }

    private fun scroll(box: VBox): ScrollPane {
        box.padding = Insets(10.0)
        return ScrollPane(box).apply { isFitToWidth = true }
    }

    private fun btn(text: String, action: () -> Unit) = Button(text).apply {
        maxWidth = Double.MAX_VALUE
        setOnAction { action() }
    }

    private fun boldLabel(text: String) = Label(text).apply {
        style = "-fx-font-weight: bold;"
    }
}
