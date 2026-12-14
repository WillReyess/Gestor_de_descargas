package com.example.gestor_de_descargas.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SplashUiState {
    data class Cargando(val mensaje: String, val progreso: Float? = null) : SplashUiState
    data object Completado : SplashUiState
    data class Error(val mensaje: String) : SplashUiState
}

class SplashViewModel(app: Application) : AndroidViewModel(app) {

    private companion object {
        const val PREFS_NAME = "app_settings"
        const val KEY_LAST_UPDATE = "last_yt_dlp_update_ms"
        // Actualizamos automáticamente como máximo una vez cada 24 horas (86,400,000 ms)
        const val UPDATE_INTERVAL_MS = 24 * 60 * 60 * 1000L
    }

    private val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow<SplashUiState>(SplashUiState.Cargando("Inicializando motores..."))
    val state: StateFlow<SplashUiState> = _state.asStateFlow()

    init {
        iniciarApp()
    }

    fun iniciarApp(forzarActualizacion: Boolean = false) {
        viewModelScope.launch {
            try {
                _state.value = SplashUiState.Cargando("Inicializando motores...")

                val ahora = System.currentTimeMillis()
                val ultimaActualizacion = prefs.getLong(KEY_LAST_UPDATE, 0L)
                val necesitaActualizar = forzarActualizacion || (ahora - ultimaActualizacion > UPDATE_INTERVAL_MS)

                if (necesitaActualizar) {
                    _state.value = SplashUiState.Cargando("Comprobando actualizaciones de yt-dlp...")
                    withContext(Dispatchers.IO) {
                        try {
                            YoutubeDL.getInstance().updateYoutubeDL(
                                getApplication<Application>(),
                                YoutubeDL.UpdateChannel.STABLE
                            )
                            prefs.edit().putLong(KEY_LAST_UPDATE, System.currentTimeMillis()).apply()
                        } catch (_: Exception) {
                            // Si falla la red al intentar actualizar, continuamos con la versión local instalada
                        }
                    }
                }

                _state.value = SplashUiState.Cargando("¡Todo listo!")
                _state.value = SplashUiState.Completado
            } catch (e: Exception) {
                _state.value = SplashUiState.Error(e.message ?: "Ocurrió un error al iniciar la aplicación")
            }
        }
    }

    fun omitirErrorYContinuar() {
        _state.value = SplashUiState.Completado
    }
}
