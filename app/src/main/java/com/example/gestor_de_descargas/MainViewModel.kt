package com.example.gestor_de_descargas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.mapper.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Opcion(
    val etiqueta: String,
    val esAudio: Boolean,
    val altura: Int? = null
)

data class VideoData(
    val titulo: String,
    val miniatura: String?,
    val autor: String?,
    val duracion: String,
    val opciones: List<Opcion>
)

sealed interface UiState{
    data object Inactivo : UiState
    data object Analizando : UiState
    data class Listo(val video: VideoData) : UiState
    data class Error(val mensaje: String) : UiState
}

class MainViewModel : ViewModel(){
    private val _state = MutableStateFlow<UiState>(UiState.Inactivo)
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun analizar(url: String) {
        if(url.isBlank()) return
        _state.value = UiState.Analizando
        viewModelScope.launch {
            _state.value = try {
                val info = withContext(Dispatchers.IO){
                    YoutubeDL.getInstance().getInfo(url.trim())
                }
                UiState.Listo(info.aVideoData())
            } catch(e: Exception){
                UiState.Error(e.message ?: "No se pudo analizar el enlace")
            }
        }
    }
}

private fun VideoInfo.aVideoData(): VideoData {
    val alturas = formats.orEmpty()
        .filter { (it.vcodec ?: "none") != "none"}
        .map { it.height ?: 0 }
        .filter{ it > 0 }
        .distinct()
        .sortedDescending()

    val opciones = alturas.map { Opcion("Video ${it}p", esAudio = false, altura = it)} +
            Opcion("Solo audio (MP3)", esAudio = true)

    val seg = duration ?: 0
    val duracionTxt = "%d:%02d".format(seg/60, seg % 60)

    return VideoData(
        titulo = title ?: "sin título",
        miniatura = thumbnail,
        autor = uploader,
        duracion = duracionTxt,
        opciones = opciones
    )
}
