package com.example.gestor_de_descargas.util

import com.example.gestor_de_descargas.model.Opcion

fun Opcion.resumen(): String = if (esAudio) etiqueta else "$etiqueta MP4"

fun formatoTamano(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) "%.1f GB".format(mb / 1024) else "%.0f MB".format(mb)
}

fun mbTexto(bytes: Double): String = "%.1f".format(bytes / (1024.0 * 1024.0))

fun etiquetaAltura(h: Int): String = when (h) {
    4320 -> "8K"
    2160 -> "4K"
    else -> "${h}p"
}
