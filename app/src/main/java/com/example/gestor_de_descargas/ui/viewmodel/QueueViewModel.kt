package com.example.gestor_de_descargas.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.gestor_de_descargas.model.DownloadQueueItem
import com.example.gestor_de_descargas.model.EstadoCola
import com.example.gestor_de_descargas.util.InfoAlmacenamiento
import com.example.gestor_de_descargas.util.obtenerInfoAlmacenamiento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class QueueViewModel(app: Application) : AndroidViewModel(app) {

    private companion object {
        const val CONCURRENCIA_MAXIMA = 3
    }

    private val _cola = MutableStateFlow<List<DownloadQueueItem>>(emptyList())
    val cola: StateFlow<List<DownloadQueueItem>> = _cola.asStateFlow()

    private val _almacenamiento = MutableStateFlow(obtenerInfoAlmacenamiento())
    val almacenamiento: StateFlow<InfoAlmacenamiento> = _almacenamiento.asStateFlow()

    private val _todasPausadas = MutableStateFlow(false)
    val todasPausadas: StateFlow<Boolean> = _todasPausadas.asStateFlow()

    fun agregarACola(item: DownloadQueueItem) {
        val actual = _cola.value.toMutableList()
        val activos = actual.count { it.estado == EstadoCola.DESCARGANDO }
        val nuevoEstado = if (activos < CONCURRENCIA_MAXIMA && !_todasPausadas.value) {
            EstadoCola.DESCARGANDO
        } else {
            EstadoCola.EN_ESPERA
        }
        actual.add(item.copy(estado = nuevoEstado))
        _cola.value = actual
    }

    fun alternarPausarTodas() {
        val nuevoEstadoPausa = !_todasPausadas.value
        _todasPausadas.value = nuevoEstadoPausa

        _cola.value = _cola.value.map { item ->
            if (nuevoEstadoPausa) {
                if (item.estado == EstadoCola.DESCARGANDO) item.copy(estado = EstadoCola.PAUSADO) else item
            } else {
                if (item.estado == EstadoCola.PAUSADO) item.copy(estado = EstadoCola.DESCARGANDO) else item
            }
        }
        procesarColaSiguiente()
    }

    fun alternarPausaItem(id: String) {
        _cola.value = _cola.value.map { item ->
            if (item.id == id) {
                when (item.estado) {
                    EstadoCola.DESCARGANDO -> item.copy(estado = EstadoCola.PAUSADO)
                    EstadoCola.PAUSADO -> item.copy(estado = EstadoCola.DESCARGANDO)
                    else -> item
                }
            } else item
        }
        procesarColaSiguiente()
    }

    fun cancelarDescarga(id: String) {
        _cola.value = _cola.value.filterNot { it.id == id }
        procesarColaSiguiente()
    }

    fun priorizarDescarga(id: String) {
        val actual = _cola.value.toMutableList()
        val index = actual.indexOfFirst { it.id == id }
        if (index > 0) {
            val item = actual.removeAt(index)
            actual.add(0, item)
            _cola.value = actual
            procesarColaSiguiente()
        }
    }

    private fun procesarColaSiguiente() {
        val lista = _cola.value.toMutableList()
        val activos = lista.count { it.estado == EstadoCola.DESCARGANDO }

        if (activos < CONCURRENCIA_MAXIMA) {
            val cuposDisponibles = CONCURRENCIA_MAXIMA - activos
            var promovidos = 0

            for (i in lista.indices) {
                if (promovidos >= cuposDisponibles) break
                if (lista[i].estado == EstadoCola.EN_ESPERA && !_todasPausadas.value) {
                    lista[i] = lista[i].copy(estado = EstadoCola.DESCARGANDO)
                    promovidos++
                }
            }
            _cola.value = lista
        }
    }
}
