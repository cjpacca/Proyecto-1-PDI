package com.ucv.pdi.model

import java.util.UUID

data class DocumentoSnapshot(
    val canvasAncho: Int,
    val canvasAlto: Int,
    val capas: List<Capa>,
    val activeLayerId: String?
)

class DocumentoCapas {
    var canvasAncho: Int = 0
    var canvasAlto: Int = 0
    var imagenOriginal: Imagen? = null
    var mascaraSecundaria: Imagen? = null

    // Índice 0 = capa superior (arriba en la lista), último índice = capa fondo
    val capas: MutableList<Capa> = mutableListOf()
    var activeLayerId: String? = null

    val capaActiva: Capa?
        get() = capas.firstOrNull { it.id == activeLayerId }

    fun inicializarConImagen(imagen: Imagen) {
        canvasAncho = imagen.ancho
        canvasAlto = imagen.alto
        imagenOriginal = imagen.copy()
        capas.clear()
        val fondo = Capa(nombre = imagen.nombreArchivo, imagen = imagen)
        capas.add(fondo)
        activeLayerId = fondo.id
    }

    fun agregarCapaArriba(capa: Capa) {
        if (capas.isEmpty()) {
            canvasAncho = capa.imagen.ancho
            canvasAlto = capa.imagen.alto
        }
        capas.add(0, capa)
        activeLayerId = capa.id
    }

    fun duplicar(id: String): Capa? {
        val idx = capas.indexOfFirst { it.id == id }
        if (idx < 0) return null
        val original = capas[idx]
        val copia = original.copy(
            nuevoId = UUID.randomUUID().toString(),
            nuevoNombre = "${original.nombre} copia"
        )
        capas.add(idx, copia)
        activeLayerId = copia.id
        return copia
    }

    fun eliminar(id: String): Boolean {
        val idx = capas.indexOfFirst { it.id == id }
        if (idx < 0) return false
        capas.removeAt(idx)
        activeLayerId = capas.getOrNull(idx.coerceAtMost(capas.lastIndex))?.id
        return true
    }

    fun moverArriba(id: String): Boolean {
        val idx = capas.indexOfFirst { it.id == id }
        if (idx <= 0) return false
        val capa = capas.removeAt(idx)
        capas.add(idx - 1, capa)
        return true
    }

    fun moverAbajo(id: String): Boolean {
        val idx = capas.indexOfFirst { it.id == id }
        if (idx < 0 || idx >= capas.lastIndex) return false
        val capa = capas.removeAt(idx)
        capas.add(idx + 1, capa)
        return true
    }

    fun toViewItems(): List<LayerViewItem> = capas.map { it.toViewItem() }

    fun crearSnapshot(): DocumentoSnapshot = DocumentoSnapshot(
        canvasAncho = canvasAncho,
        canvasAlto = canvasAlto,
        capas = capas.map { it.copy() },
        activeLayerId = activeLayerId
    )

    fun restaurarSnapshot(snap: DocumentoSnapshot) {
        canvasAncho = snap.canvasAncho
        canvasAlto = snap.canvasAlto
        capas.clear()
        capas.addAll(snap.capas.map { it.copy() })
        activeLayerId = snap.activeLayerId
    }
}