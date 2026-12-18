package com.ucv.pdi.model

import java.util.UUID

class Capa(
    val id: String = UUID.randomUUID().toString(),
    var nombre: String,
    var imagen: Imagen,
    var visible: Boolean = true,
    var opacity: Double = 1.0,
    var blendMode: String = "Normal",
    var dx: Int = 0,
    var dy: Int = 0,
    var scale: Double = 1.0
) {
    // Copia profunda para duplicar capa o guardar snapshot en historial
    fun copy(nuevoId: String = this.id, nuevoNombre: String = this.nombre): Capa = Capa(
        id = nuevoId,
        nombre = nuevoNombre,
        imagen = imagen.copy(),
        visible = visible,
        opacity = opacity,
        blendMode = blendMode,
        dx = dx,
        dy = dy,
        scale = scale
    )

    // Convierte a lo que necesita UiState / LayersPane
    fun toViewItem(): LayerViewItem = LayerViewItem(
        id = id,
        name = nombre,
        visible = visible,
        opacity = opacity,
        blendMode = blendMode,
        dx = dx,
        dy = dy,
        scale = scale
    )
}