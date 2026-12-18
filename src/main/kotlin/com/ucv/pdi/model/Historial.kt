package com.ucv.pdi.model

class Historial(private val maxEstados: Int = 20) {
    private val undoStack = ArrayDeque<DocumentoSnapshot>()
    private val redoStack = ArrayDeque<DocumentoSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun registrar(estadoPrevio: DocumentoSnapshot) {
        undoStack.addLast(estadoPrevio)
        if (undoStack.size > maxEstados) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun deshacer(estadoActual: DocumentoSnapshot): DocumentoSnapshot? {
        if (!canUndo) return null
        redoStack.addLast(estadoActual)
        return undoStack.removeLast()
    }

    fun rehacer(estadoActual: DocumentoSnapshot): DocumentoSnapshot? {
        if (!canRedo) return null
        undoStack.addLast(estadoActual)
        return redoStack.removeLast()
    }

    fun limpiar() {
        undoStack.clear()
        redoStack.clear()
    }
}