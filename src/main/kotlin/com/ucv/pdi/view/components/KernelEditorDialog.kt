package com.ucv.pdi.view.components

import com.ucv.pdi.model.KernelInput
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.control.Button
import javafx.scene.control.ButtonType
import javafx.scene.control.ComboBox
import javafx.scene.control.Dialog
import javafx.scene.control.Label
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory
import javafx.scene.control.TextField
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox

/**
 * Diálogo simple para ingresar un kernel arbitrario (Req. 19).
 */
class KernelEditorDialog(
    initialRows: Int = 3,
    initialCols: Int = 3
) : Dialog<KernelInput>() {

    private var rows = initialRows.coerceIn(1, 7)
    private var cols = initialCols.coerceIn(1, 7).let { if (rows == 1 && it == 1) 2 else it }

    private val rowsSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(1, 7, rows)).apply {
        prefWidth = 68.0
    }
    private val colsSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(1, 7, cols)).apply {
        prefWidth = 68.0
    }
    private val goalCombo = ComboBox<String>().apply {
        items.addAll("Suavizado", "Perfilado", "Detección de bordes")
        value = "Suavizado"
    }
    private val divisorField = TextField("1").apply { prefWidth = 70.0 }
    private val offsetField = TextField("0").apply { prefWidth = 70.0 }

    private val grid = GridPane().apply {
        hgap = 5.0
        vgap = 5.0
        alignment = Pos.CENTER
    }
    private val fields = mutableListOf<TextField>()

    init {
        title = "Kernel personalizado (Req. 19)"
        headerText = "Asigna los valores del kernel (2×1 / 1×2 hasta 7×7)"
        dialogPane.buttonTypes.addAll(ButtonType.OK, ButtonType.CANCEL)

        val topBar = HBox(
            8.0,
            Label("Filas:"), rowsSpinner,
            Label("Cols:"), colsSpinner,
            Label("Objetivo:"), goalCombo
        ).apply { alignment = Pos.CENTER_LEFT }

        val fillBar = HBox(
            8.0,
            Button("Identidad").apply { setOnAction { fillIdentity() } },
            Button("Ceros").apply { setOnAction { fillAll("0") } },
            Button("Unos").apply { setOnAction { fillAll("1") } }
        )

        val bottomBar = HBox(
            8.0,
            Label("Divisor:"), divisorField,
            Label("Offset:"), offsetField
        ).apply { alignment = Pos.CENTER_LEFT }

        dialogPane.content = VBox(10.0, topBar, fillBar, grid, bottomBar).apply {
            padding = Insets(12.0)
        }

        fun onResize() {
            rows = rowsSpinner.value
            cols = colsSpinner.value
            if (rows == 1 && cols == 1) {
                cols = 2
                colsSpinner.valueFactory.value = 2
            }
            rebuildGrid()
            fillIdentity()
            dialogPane.scene?.window?.sizeToScene()
        }

        rowsSpinner.valueProperty().addListener { _, _, _ -> onResize() }
        colsSpinner.valueProperty().addListener { _, _, _ -> onResize() }

        rebuildGrid()
        fillIdentity()

        setResultConverter { button ->
            if (button == ButtonType.OK) {
                val weights = DoubleArray(rows * cols) { i -> fields[i].text.trim().toDoubleOrNull() ?: 0.0 }
                val div = (divisorField.text.trim().toDoubleOrNull() ?: 1.0).let { if (it == 0.0) 1.0 else it }
                val off = offsetField.text.trim().toDoubleOrNull() ?: 0.0
                KernelInput(rows, cols, weights, div, off, goalCombo.value)
            } else {
                null
            }
        }
    }

    private fun rebuildGrid() {
        grid.children.clear()
        fields.clear()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val tf = TextField("0").apply {
                    prefWidth = 52.0
                    alignment = Pos.CENTER
                }
                fields.add(tf)
                grid.add(tf, c, r)
            }
        }
    }

    private fun fillAll(text: String) {
        fields.forEach { it.text = text }
    }

    private fun fillIdentity() {
        val center = (rows / 2) * cols + (cols / 2)
        fields.forEachIndexed { idx, tf -> tf.text = if (idx == center) "1" else "0" }
    }
}
