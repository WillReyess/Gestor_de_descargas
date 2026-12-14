package com.example.gestor_de_descargas.model

data class DownloadHistory(
    val id: Long,
    val titulo: String,
    val miniatura: String?,
    val duracion: String,
    val detalle: String,
    val esAudio: Boolean,
    val tamanoBytes: Long,
    val uri: String,
    val fecha: Long,
    val carpeta: String = ""
)
