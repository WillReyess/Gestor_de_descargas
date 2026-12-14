package com.example.gestor_de_descargas.model

sealed interface UiState {
    data object Inactivo : UiState
    data object Analizando : UiState
    data class Listo(val video: VideoData) : UiState
    data class Error(val mensaje: String) : UiState
}
