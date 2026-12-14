package com.example.gestor_de_descargas.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.gestor_de_descargas.data.repository.HistoryRepository
import com.example.gestor_de_descargas.model.DownloadHistory
import com.example.gestor_de_descargas.util.reproducirArchivo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FiltroTipo {
    TODOS, VIDEO, AUDIO
}

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = HistoryRepository(app)

    private val _historialOriginal = MutableStateFlow<List<DownloadHistory>>(emptyList())
    val historialOriginal: StateFlow<List<DownloadHistory>> = _historialOriginal.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    private val _filtro = MutableStateFlow(FiltroTipo.TODOS)
    val filtro: StateFlow<FiltroTipo> = _filtro.asStateFlow()

    private val _cantidadVisible = MutableStateFlow(4)
    val cantidadVisible: StateFlow<Int> = _cantidadVisible.asStateFlow()

    init {
        cargarHistorial()
    }

    fun cargarHistorial() {
        _historialOriginal.value = repository.obtenerHistorial()
    }

    fun cambiarBusqueda(query: String) {
        _busqueda.value = query
        _cantidadVisible.value = 4
    }

    fun cambiarFiltro(nuevoFiltro: FiltroTipo) {
        _filtro.value = nuevoFiltro
        _cantidadVisible.value = 4
    }

    fun cargarMas() {
        _cantidadVisible.value += 4
    }

    fun reproducirArchivo(context: Context, item: DownloadHistory) {
        reproducirArchivo(
            context = context,
            uriString = item.uri,
            esAudio = item.esAudio,
            titulo = item.titulo
        )
    }
}
