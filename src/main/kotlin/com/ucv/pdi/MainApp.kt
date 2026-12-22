

package com.ucv.pdi

import com.ucv.pdi.controller.FrontendController
import com.ucv.pdi.view.MainView
import javafx.application.Application
import javafx.scene.Scene
import javafx.stage.Stage

class MainApp : Application() {

    override fun start(stage: Stage) {
        val controller = FrontendController()
        val view = MainView(controller = controller, ownerWindowProvider = { stage })

        stage.title = "Tarea 1 - PDI (UCV)"
        stage.scene = Scene(view, 1200.0, 740.0)
        stage.minWidth = 900.0
        stage.minHeight = 600.0
        stage.show()
    }
}

fun main(args: Array<String>) {
    Application.launch(MainApp::class.java, *args)
}
