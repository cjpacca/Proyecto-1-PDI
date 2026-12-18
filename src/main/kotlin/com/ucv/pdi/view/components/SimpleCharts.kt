package com.ucv.pdi.view.components

import com.ucv.pdi.model.HistogramSeries
import com.ucv.pdi.model.LineProfileSeries
import com.ucv.pdi.model.TonalCurveSeries
import javafx.scene.canvas.Canvas
import javafx.scene.paint.Color

/**
 * Gráfica simple de Histograma (Req. 05).
 */
class HistogramChart(width: Double = 250.0, height: Double = 130.0) : Canvas(width, height) {

    var data: HistogramSeries? = null
        set(value) { field = value; draw() }
    var showR = true
        set(value) { field = value; draw() }
    var showG = true
        set(value) { field = value; draw() }
    var showB = true
        set(value) { field = value; draw() }
    var showGray = true
        set(value) { field = value; draw() }

    init { draw() }

    fun draw() {
        val gc = graphicsContext2D
        gc.fill = Color.WHITE
        gc.fillRect(0.0, 0.0, width, height)
        gc.stroke = Color.GRAY
        gc.strokeRect(0.5, 0.5, width - 1.0, height - 1.0)

        val d = data
        if (d == null) {
            gc.fill = Color.GRAY
            gc.fillText("Sin datos", 12.0, height / 2.0)
            return
        }

        val channels = buildList {
            if (showR) add(d.red to Color.RED)
            if (showG) add(d.green to Color.GREEN)
            if (showB) add(d.blue to Color.BLUE)
            if (showGray) add(d.gray to Color.BLACK)
        }
        val maxVal = channels.flatMap { it.first.asIterable() }.maxOrNull()?.coerceAtLeast(1) ?: 1

        val pad = 8.0
        val w = width - 2 * pad
        val h = height - 2 * pad
        val baseY = pad + h

        for ((arr, color) in channels) {
            gc.stroke = color
            gc.lineWidth = 1.0
            gc.beginPath()
            for (i in 0 until 256) {
                val x = pad + (i / 255.0) * w
                val y = baseY - (arr[i].toDouble() / maxVal) * h
                if (i == 0) gc.moveTo(x, y) else gc.lineTo(x, y)
            }
            gc.stroke()
        }
    }
}

/**
 * Gráfica simple de Curva Tonal (Req. 04).
 */
class TonalCurveChart(width: Double = 250.0, height: Double = 130.0) : Canvas(width, height) {

    var data: TonalCurveSeries = TonalCurveSeries.identity()
        set(value) { field = value; draw() }

    init { draw() }

    fun draw() {
        val gc = graphicsContext2D
        gc.fill = Color.WHITE
        gc.fillRect(0.0, 0.0, width, height)
        gc.stroke = Color.GRAY
        gc.strokeRect(0.5, 0.5, width - 1.0, height - 1.0)

        val pad = 8.0
        val w = width - 2 * pad
        val h = height - 2 * pad
        val baseY = pad + h

        // Diagonal de referencia
        gc.stroke = Color.LIGHTGRAY
        gc.lineWidth = 1.0
        gc.strokeLine(pad, baseY, pad + w, pad)

        // Curva tonal
        gc.stroke = Color.ROYALBLUE
        gc.lineWidth = 1.8
        gc.beginPath()
        for (i in 0 until 256) {
            val x = pad + (i / 255.0) * w
            val y = baseY - (data.lut[i].coerceIn(0, 255) / 255.0) * h
            if (i == 0) gc.moveTo(x, y) else gc.lineTo(x, y)
        }
        gc.stroke()
    }
}

/**
 * Gráfica simple de Perfil de Línea (Req. 15).
 */
class LineProfileChart(width: Double = 250.0, height: Double = 130.0) : Canvas(width, height) {

    var data: LineProfileSeries? = null
        set(value) { field = value; draw() }

    init { draw() }

    fun draw() {
        val gc = graphicsContext2D
        gc.fill = Color.WHITE
        gc.fillRect(0.0, 0.0, width, height)
        gc.stroke = Color.GRAY
        gc.strokeRect(0.5, 0.5, width - 1.0, height - 1.0)

        val d = data
        if (d == null || d.gray.isEmpty()) {
            gc.fill = Color.GRAY
            gc.fillText("Sin línea seleccionada", 12.0, height / 2.0)
            return
        }

        val pad = 8.0
        val w = width - 2 * pad
        val h = height - 2 * pad
        val baseY = pad + h

        fun plot(values: IntArray, color: Color) {
            if (values.isEmpty()) return
            val denom = (values.size - 1).coerceAtLeast(1).toDouble()
            gc.stroke = color
            gc.lineWidth = 1.2
            gc.beginPath()
            for (i in values.indices) {
                val x = pad + (i / denom) * w
                val y = baseY - (values[i].coerceIn(0, 255) / 255.0) * h
                if (i == 0) gc.moveTo(x, y) else gc.lineTo(x, y)
            }
            gc.stroke()
        }

        plot(d.red, Color.RED)
        plot(d.green, Color.GREEN)
        plot(d.blue, Color.BLUE)
        plot(d.gray, Color.BLACK)
    }
}
