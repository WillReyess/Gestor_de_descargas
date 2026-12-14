package com.example.gestor_de_descargas.model

sealed interface DescargaState {
    data object Ninguna : DescargaState
    data class EnCurso(
        val titulo: String,
        val miniatura: String?,
        val detalle: String,
        val progreso: Float,
        val etaSegundos: Long,
        val velocidad: String?,
        val totalBytes: Long?
    ) : DescargaState
    data class Terminada(
        val nombre: String,
        val carpeta: String,
        val uri: String? = null,
        val esAudio: Boolean = false
    ) : DescargaState
    data class Fallo(val mensaje: String) : DescargaState
}
