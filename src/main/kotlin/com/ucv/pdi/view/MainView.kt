package com.ucv.pdi.view

import com.ucv.pdi.controller.FrontendController
import com.ucv.pdi.view.components.AnalysisPane
import com.ucv.pdi.view.components.ImageViewport
import com.ucv.pdi.view.components.LayersPane
import com.ucv.pdi.view.components.OperationsPane
import javafx.application.Platform
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.Separator
import javafx.scene.control.SeparatorMenuItem
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.ToggleButton
import javafx.scene.control.ToolBar
import javafx.scene.input.KeyCombination
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.Region
import javafx.scene.layout.VBox
import javafx.stage.Window

/**
 * Vista principal simple en JavaFX nativo (MVC - View).
 */
class MainView(
    private val controller: FrontendController,
    private val ownerWindowProvider: () -> Window?
) : BorderPane() {

    private val state = controller.state

    init {
        val operationsPane = OperationsPane(controller, ownerWindowProvider)
        val viewport = ImageViewport(controller)
        val rightTabs = TabPane(
            Tab("Capas", LayersPane(controller, ownerWindowProvider)),
            Tab("Análisis", AnalysisPane(controller))
        ).apply {
            prefWidth = 300.0
            minWidth = 280.0
            tabClosingPolicy = TabPane.TabClosingPolicy.UNAVAILABLE
        }

        top = VBox(buildMenuBar(), buildToolBar())
        left = operationsPane
        center = viewport
        right = rightTabs
        bottom = buildStatusBar()
    }

    private fun buildMenuBar(): MenuBar {
        val fileMenu = Menu("Archivo").apply {
            items.addAll(
                menuItem("Abrir imagen...", "Shortcut+O") { controller.onOpenFile(ownerWindowProvider()) },
                menuItem("Guardar imagen...", "Shortcut+S") { controller.onSaveFile(ownerWindowProvider()) },
                SeparatorMenuItem(),
                menuItem("Salir") { Platform.exit() }
            )
        }

        val undoItem = menuItem("Deshacer", "Shortcut+Z") { controller.onUndo() }.apply {
            disableProperty().bind(state.canUndo.not())
        }
        val redoItem = menuItem("Rehacer", "Shortcut+Y") { controller.onRedo() }.apply {
            disableProperty().bind(state.canRedo.not())
        }
        val editMenu = Menu("Edición").apply {
            items.addAll(
                undoItem,
                redoItem,
                SeparatorMenuItem(),
                menuItem("Restaurar original") { controller.onResetOriginal() }
            )
        }

        val layersMenu = Menu("Capas").apply {
            items.addAll(
                menuItem("Nueva capa desde archivo...") { controller.onLayerAddFromFile(ownerWindowProvider()) },
                menuItem("Nueva capa vacía") { controller.onLayerAddEmpty() },
                menuItem("Duplicar capa activa") { state.activeLayer?.let { controller.onLayerDuplicate(it.id) } },
                SeparatorMenuItem(),
                menuItem("Acoplar capas (Flatten)") { controller.onFlattenLayers() }
            )
        }

        return MenuBar(fileMenu, editMenu, layersMenu)
    }

    private fun buildToolBar(): ToolBar {
        val openBtn = Button("Abrir").apply { setOnAction { controller.onOpenFile(ownerWindowProvider()) } }
        val saveBtn = Button("Guardar").apply { setOnAction { controller.onSaveFile(ownerWindowProvider()) } }
        val undoBtn = Button("Deshacer").apply {
            disableProperty().bind(state.canUndo.not())
            setOnAction { controller.onUndo() }
        }
        val redoBtn = Button("Rehacer").apply {
            disableProperty().bind(state.canRedo.not())
            setOnAction { controller.onRedo() }
        }
        val resetBtn = Button("Original").apply { setOnAction { controller.onResetOriginal() } }

        val lineToolBtn = ToggleButton("Línea de perfil").apply {
            selectedProperty().bindBidirectional(state.lineToolActive)
        }

        return ToolBar(
            openBtn, saveBtn,
            Separator(),
            undoBtn, redoBtn, resetBtn,
            Separator(),
            lineToolBtn
        )
    }

    private fun buildStatusBar(): HBox {
        val statusLabel = Label().apply { textProperty().bind(state.statusText) }
        val cursorLabel = Label().apply { textProperty().bind(state.cursorText) }
        val spacer = Region().apply { HBox.setHgrow(this, Priority.ALWAYS) }

        return HBox(10.0, statusLabel, spacer, cursorLabel).apply {
            alignment = Pos.CENTER_LEFT
            padding = Insets(5.0, 10.0, 5.0, 10.0)
            style = "-fx-border-color: #cccccc transparent transparent transparent;"
        }
    }

    private fun menuItem(text: String, shortcut: String? = null, action: () -> Unit) = MenuItem(text).apply {
        if (shortcut != null) accelerator = KeyCombination.keyCombination(shortcut)
        setOnAction { action() }
    }
}
