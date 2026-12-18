package com.ucv.pdi.view.components

import com.ucv.pdi.controller.FrontendController
import com.ucv.pdi.model.LayerViewItem
import javafx.collections.ListChangeListener
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.control.Button
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.control.ScrollPane
import javafx.scene.control.Separator
import javafx.scene.control.Slider
import javafx.scene.control.Spinner
import javafx.scene.control.SpinnerValueFactory
import javafx.scene.control.TextInputDialog
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.VBox
import javafx.stage.Window

/**
 * Panel dedicado de Capas (Req. 17 obligatorio) con controles simples nativos de JavaFX.
 */
class LayersPane(
    private val controller: FrontendController,
    private val ownerWindowProvider: () -> Window?
) : ScrollPane() {

    private val state = controller.state
    private var syncing = false

    private val layerList = ListView(state.layers).apply {
        prefHeight = 200.0
    }

    private val blendCombo = ComboBox<String>().apply {
        items.addAll("Normal", "Multiplicar", "Trama", "Superponer", "Diferencia", "Oscurecer", "Aclarar")
        value = "Normal"
        maxWidth = Double.MAX_VALUE
    }

    private val opacityLabel = Label("100%")
    private val opacitySlider = Slider(0.0, 100.0, 100.0)

    private val dxSpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(-4000, 4000, 0)).apply {
        isEditable = true
        prefWidth = 85.0
    }
    private val dySpinner = Spinner<Int>(SpinnerValueFactory.IntegerSpinnerValueFactory(-4000, 4000, 0)).apply {
        isEditable = true
        prefWidth = 85.0
    }
    private val scaleSpinner = Spinner<Double>(SpinnerValueFactory.DoubleSpinnerValueFactory(0.1, 4.0, 1.0, 0.1)).apply {
        isEditable = true
        prefWidth = 85.0
    }

    private val layerPropsBox: VBox

    init {
        isFitToWidth = true
        setupListCells()

        val addRow = HBox(
            6.0,
            Button("+ Archivo").apply {
                maxWidth = Double.MAX_VALUE
                HBox.setHgrow(this, Priority.ALWAYS)
                setOnAction { controller.onLayerAddFromFile(ownerWindowProvider()) }
            },
            Button("+ Vacía").apply {
                maxWidth = Double.MAX_VALUE
                HBox.setHgrow(this, Priority.ALWAYS)
                setOnAction { controller.onLayerAddEmpty() }
            }
        )

        val actionsGrid = GridPane().apply {
            hgap = 6.0
            vgap = 6.0
            add(fullBtn("Subir") { state.activeLayer?.let { controller.onLayerMoveUp(it.id) } }, 0, 0)
            add(fullBtn("Bajar") { state.activeLayer?.let { controller.onLayerMoveDown(it.id) } }, 1, 0)
            add(fullBtn("Duplicar") { state.activeLayer?.let { controller.onLayerDuplicate(it.id) } }, 0, 1)
            add(fullBtn("Renombrar") { state.activeLayer?.let { askRename(it) } }, 1, 1)
            add(fullBtn("Eliminar") { state.activeLayer?.let { controller.onLayerDelete(it.id) } }, 0, 2, 2, 1)
        }

        val transformGrid = GridPane().apply {
            hgap = 6.0
            vgap = 6.0
            add(Label("dx:"), 0, 0); add(dxSpinner, 1, 0)
            add(Label("dy:"), 2, 0); add(dySpinner, 3, 0)
            add(Label("Escala:"), 0, 1); add(scaleSpinner, 1, 1)
        }

        val applyTransformBtn = fullBtn("Aplicar posición / escala") {
            state.activeLayer?.let {
                controller.onLayerTransform(it.id, dxSpinner.value, dySpinner.value, scaleSpinner.value)
            }
        }

        layerPropsBox = VBox(
            8.0,
            Label("Modo de fusión:"),
            blendCombo,
            HBox(8.0, Label("Opacidad:"), opacityLabel),
            opacitySlider,
            Separator(),
            boldLabel("Transformación de capa"),
            transformGrid,
            applyTransformBtn
        )

        val flattenBtn = fullBtn("Acoplar capas (Flatten)") {
            controller.onFlattenLayers()
        }

        content = VBox(
            8.0,
            boldLabel("Pila de capas"),
            addRow,
            layerList,
            actionsGrid,
            Separator(),
            layerPropsBox,
            Separator(),
            flattenBtn
        ).apply {
            padding = Insets(10.0)
        }

        setupListeners()
        syncControls()
    }

    private fun setupListCells() {
        layerList.setCellFactory {
            object : ListCell<LayerViewItem>() {
                private val eyeBtn = Button().apply {
                    prefWidth = 30.0
                    minWidth = 30.0
                }
                private val label = Label()
                private val row = HBox(8.0, eyeBtn, label).apply {
                    alignment = Pos.CENTER_LEFT
                }

                override fun updateItem(item: LayerViewItem?, empty: Boolean) {
                    super.updateItem(item, empty)
                    if (empty || item == null) {
                        graphic = null
                        text = null
                        return
                    }
                    eyeBtn.text = if (item.visible) "👁" else "-"
                    eyeBtn.setOnAction { controller.onLayerVisibility(item.id, !item.visible) }
                    label.text = "${item.name} (${item.blendMode}, ${(item.opacity * 100).toInt()}%)"
                    label.opacity = if (item.visible) 1.0 else 0.5
                    graphic = row
                    text = null
                }
            }
        }
    }

    private fun setupListeners() {
        layerList.selectionModel.selectedItemProperty().addListener { _, _, sel ->
            if (!syncing && sel != null && sel.id != state.activeLayerId.get()) {
                controller.onLayerSelected(sel.id)
            }
        }

        state.activeLayerId.addListener { _, _, _ -> syncControls() }
        state.layers.addListener(ListChangeListener { syncControls() })

        blendCombo.valueProperty().addListener { _, _, mode ->
            if (!syncing && mode != null) {
                state.activeLayer?.let { controller.onLayerBlendMode(it.id, mode) }
            }
        }

        opacitySlider.valueProperty().addListener { _, _, value ->
            opacityLabel.text = "${value.toInt()}%"
            if (!syncing) {
                state.activeLayer?.let { controller.onLayerOpacity(it.id, value.toDouble() / 100.0) }
            }
        }
    }

    private fun syncControls() {
        syncing = true
        try {
            val active = state.activeLayer
            layerPropsBox.isDisable = active == null
            if (active == null) {
                layerList.selectionModel.clearSelection()
                return
            }
            val idx = state.layers.indexOfFirst { it.id == active.id }
            if (idx >= 0) layerList.selectionModel.select(idx)

            blendCombo.value = active.blendMode
            opacitySlider.value = active.opacity * 100.0
            opacityLabel.text = "${(active.opacity * 100).toInt()}%"
            dxSpinner.valueFactory.value = active.dx
            dySpinner.valueFactory.value = active.dy
            scaleSpinner.valueFactory.value = active.scale
        } finally {
            syncing = false
        }
    }

    private fun askRename(layer: LayerViewItem) {
        val dialog = TextInputDialog(layer.name).apply {
            title = "Renombrar capa"
            headerText = null
            contentText = "Nuevo nombre:"
            initOwner(ownerWindowProvider())
        }
        dialog.showAndWait().ifPresent { controller.onLayerRename(layer.id, it) }
    }

    private fun fullBtn(text: String, action: () -> Unit) = Button(text).apply {
        maxWidth = Double.MAX_VALUE
        setOnAction { action() }
    }

    private fun boldLabel(text: String) = Label(text).apply {
        style = "-fx-font-weight: bold;"
    }
}
