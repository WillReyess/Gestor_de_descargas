package com.example.gestor_de_descargas.model

data class VideoData(
    val titulo: String,
    val miniatura: String?,
    val autor: String?,
    val duracion: String,
    val opciones: List<Opcion>
)
