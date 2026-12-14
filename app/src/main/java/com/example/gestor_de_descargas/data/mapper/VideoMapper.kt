package com.example.gestor_de_descargas.data.mapper

import com.example.gestor_de_descargas.model.Opcion
import com.example.gestor_de_descargas.model.VideoData
import com.example.gestor_de_descargas.util.etiquetaAltura
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo

fun tamanoDe(f: VideoFormat): Long {
    val exacto = f.fileSize ?: 0L
    return if (exacto > 0) exacto else (f.fileSizeApproximate ?: 0L)
}

fun VideoInfo.aVideoData(): VideoData {
    val todos = formats.orEmpty()

    val mejorAudio = todos
        .filter { (it.vcodec ?: "none") == "none" && (it.acodec ?: "none") != "none" }
        .maxByOrNull { it.abr ?: 0 }
    val tamAudio = mejorAudio?.let { tamanoDe(it) } ?: 0L

    val porAltura = todos
        .filter { (it.vcodec ?: "none") != "none" && (it.height ?: 0) > 0 }
        .groupBy { it.height ?: 0 }

    val opcionesVideo = porAltura.keys.sortedDescending().map { h ->
        val grupo = porAltura.getValue(h)
        val mejor = grupo.maxByOrNull { tamanoDe(it) } ?: grupo.first()
        val propio = tamanoDe(mejor)
        val sinAudio = (mejor.acodec ?: "none") == "none"
        val total = if (propio > 0) propio + (if (sinAudio) tamAudio else 0L) else 0L
        Opcion(
            etiqueta = etiquetaAltura(h),
            esAudio = false,
            altura = h,
            tamanoBytes = total.takeIf { it > 0 }
        )
    }

    val opcionesAudio = listOf(
        Opcion("MP3", esAudio = true, formatoAudio = "mp3"),
        Opcion("M4A", esAudio = true, formatoAudio = "m4a", tamanoBytes = tamAudio.takeIf { it > 0 })
    )

    val seg = duration ?: 0
    val duracionTxt = "%d:%02d".format(seg / 60, seg % 60)

    return VideoData(
        titulo = title ?: "Sin título",
        miniatura = thumbnail,
        autor = uploader,
        duracion = duracionTxt,
        opciones = opcionesVideo + opcionesAudio
    )
}
