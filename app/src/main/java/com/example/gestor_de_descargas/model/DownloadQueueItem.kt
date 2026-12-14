package com.example.gestor_de_descargas.model

enum class EstadoCola {
    DESCARGANDO, EN_ESPERA, PAUSADO, COMPLETADO, ERROR
}

data class DownloadQueueItem(
    val id: String,
    val titulo: String,
    val miniatura: String?,
    val formato: String,
    val carpeta: String = "/Descargas",
    val tamanoTotalBytes: Long,
    val bytesDescargados: Long = 0L,
    val progreso: Float = 0f,
    val velocidadTexto: String? = null,
    val estado: EstadoCola = EstadoCola.EN_ESPERA,
    val esAudio: Boolean = false,
    val url: String = ""
)
