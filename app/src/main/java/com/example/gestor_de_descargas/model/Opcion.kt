package com.example.gestor_de_descargas.model

data class Opcion(
    val etiqueta: String,
    val esAudio: Boolean,
    val altura: Int? = null,
    val formatoAudio: String = "mp3",
    val tamanoBytes: Long? = null
)
