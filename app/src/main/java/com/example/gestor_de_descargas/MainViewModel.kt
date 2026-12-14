package com.example.gestor_de_descargas

import android.app.Application
import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestor_de_descargas.data.mapper.aVideoData
import com.example.gestor_de_descargas.data.repository.HistoryRepository
import com.example.gestor_de_descargas.model.DescargaState
import com.example.gestor_de_descargas.model.DownloadHistory
import com.example.gestor_de_descargas.model.DownloadQueueItem
import com.example.gestor_de_descargas.model.EstadoCola
import com.example.gestor_de_descargas.model.Opcion
import com.example.gestor_de_descargas.model.UiState
import com.example.gestor_de_descargas.model.VideoData
import com.example.gestor_de_descargas.service.DownloadService
import com.example.gestor_de_descargas.util.InfoAlmacenamiento
import com.example.gestor_de_descargas.util.formatoTamano
import com.example.gestor_de_descargas.util.obtenerInfoAlmacenamiento
import com.example.gestor_de_descargas.util.resumen
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private companion object {
        const val PROCESS_ID = "descarga_actual"
        const val CARPETA = ""
        const val CARPETA_VISIBLE = "Descargas"

        val REGEX_VEL = Regex("""at\s+([\d.]+\s*[KMG]?i?B/s)""")
        val REGEX_TOTAL = Regex("""of\s+~?\s*([\d.]+)\s*([KMG]i?B)""")
    }

    private val _state = MutableStateFlow<UiState>(UiState.Inactivo)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _descarga = MutableStateFlow<DescargaState>(DescargaState.Ninguna)
    val descarga: StateFlow<DescargaState> = _descarga.asStateFlow()

    private val _cola = MutableStateFlow<List<DownloadQueueItem>>(emptyList())
    val cola: StateFlow<List<DownloadQueueItem>> = _cola.asStateFlow()

    private val _almacenamiento = MutableStateFlow(obtenerInfoAlmacenamiento())
    val almacenamiento: StateFlow<InfoAlmacenamiento> = _almacenamiento.asStateFlow()

    private val _todasPausadas = MutableStateFlow(false)
    val todasPausadas: StateFlow<Boolean> = _todasPausadas.asStateFlow()

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private var urlActual: String? = null
    private var videoActual: VideoData? = null
    private var analisisJob: Job? = null
    private var descargaJob: Job? = null
    private var cancelado = false

    fun actualizarUrlInput(nuevaUrl: String) {
        _urlInput.value = nuevaUrl
    }

    fun cargarUrlCompartida(url: String) {
        val limpia = url.trim()
        if (limpia.isNotBlank()) {
            _urlInput.value = limpia
            analizar(limpia, forzar = true)
        }
    }

    fun analizar(url: String, forzar: Boolean = false) {
        val limpia = url.trim()
        if (limpia.isEmpty()) return
        if (!forzar && limpia == urlActual && _state.value !is UiState.Error) return

        urlActual = limpia
        analisisJob?.cancel()
        _state.value = UiState.Analizando
        analisisJob = viewModelScope.launch {
            try {
                val req = YoutubeDLRequest(limpia).apply {
                    addOption("--no-playlist")
                }
                val info = withContext(Dispatchers.IO) {
                    YoutubeDL.getInstance().getInfo(req)
                }
                val datos = info.aVideoData()
                videoActual = datos
                _state.value = UiState.Listo(datos)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState.Error(limpiarMensajeError(e.message))
            }
        }
    }

    fun limpiar() {
        analisisJob?.cancel()
        urlActual = null
        videoActual = null
        _state.value = UiState.Inactivo
    }

    fun descargar(opcion: Opcion) {
        if (descargaJob?.isActive == true) return
        val url = urlActual ?: return
        val video = videoActual ?: return
        val detalle = "${opcion.resumen()} • /$CARPETA_VISIBLE"

        val idDescarga = "dl_${System.currentTimeMillis()}"
        val nuevoItemCola = DownloadQueueItem(
            id = idDescarga,
            titulo = video.titulo,
            miniatura = video.miniatura,
            formato = "${opcion.etiqueta} ${if (opcion.esAudio) "Audio" else "MP4"}",
            carpeta = CARPETA_VISIBLE,
            tamanoTotalBytes = opcion.tamanoBytes ?: 0L,
            bytesDescargados = 0L,
            progreso = 0f,
            velocidadTexto = "Iniciando...",
            estado = EstadoCola.DESCARGANDO,
            esAudio = opcion.esAudio,
            url = url
        )

        _cola.value = _cola.value + nuevoItemCola

        cancelado = false
        val app = getApplication<Application>()
        DownloadService.iniciar(app, video.titulo)
        viewModelScope.launch(Dispatchers.Main) {
            Toast.makeText(app, "Descarga iniciada: ${video.titulo}", Toast.LENGTH_SHORT).show()
        }

        _descarga.value = DescargaState.EnCurso(
            titulo = video.titulo,
            miniatura = video.miniatura,
            detalle = detalle,
            progreso = 0f,
            etaSegundos = -1,
            velocidad = null,
            totalBytes = opcion.tamanoBytes
        )

        descargaJob = viewModelScope.launch {
            val temporal = File(
                app.cacheDir,
                "dl_${System.currentTimeMillis()}"
            )
            try {
                val resultado = withContext(Dispatchers.IO) {
                    temporal.mkdirs()
                    val req = YoutubeDLRequest(url).apply {
                        addOption("--no-playlist")
                        addOption("-o", "${temporal.absolutePath}/%(title).80s.%(ext)s")
                    }

                    if (opcion.esAudio) {
                        req.addOption("-f", "bestaudio/best")
                        req.addOption("-x")
                        req.addOption("--audio-format", opcion.formatoAudio)
                    } else {
                        val h = opcion.altura ?: 720
                        req.addOption(
                            "-f",
                            "bestvideo[height<=$h][ext=mp4]+bestaudio[ext=m4a]/" +
                                    "best[height<=$h][ext=mp4]/best[height<=$h]"
                        )
                        req.addOption("--merge-output-format", "mp4")
                    }

                    YoutubeDL.getInstance().execute(req, PROCESS_ID) { progreso, eta, linea ->
                        if (progreso >= 0f) {
                            val texto = linea.orEmpty()
                            val vel = REGEX_VEL.find(texto)?.groupValues?.get(1)?.replace("iB", "B")
                            val total = REGEX_TOTAL.find(texto)?.let {
                                aBytes(it.groupValues[1], it.groupValues[2])
                            }
                            val previo = _descarga.value as? DescargaState.EnCurso

                            val totalBytesUsar = total ?: opcion.tamanoBytes ?: 0L
                            val bytesHechos = (totalBytesUsar * (progreso / 100.0)).toLong()

                            DownloadService.actualizarProgreso(
                                app,
                                video.titulo,
                                progreso,
                                vel
                            )

                            _descarga.value = DescargaState.EnCurso(
                                titulo = video.titulo,
                                miniatura = video.miniatura,
                                detalle = detalle,
                                progreso = progreso,
                                etaSegundos = eta,
                                velocidad = vel ?: previo?.velocidad,
                                totalBytes = totalBytesUsar
                            )

                            _cola.value = _cola.value.map { item ->
                                if (item.id == idDescarga) {
                                    item.copy(
                                        progreso = progreso,
                                        bytesDescargados = bytesHechos,
                                        tamanoTotalBytes = totalBytesUsar,
                                        velocidadTexto = vel ?: item.velocidadTexto
                                    )
                                } else item
                            }
                        }
                    }

                    val archivo = temporal.listFiles()
                        ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                        ?.maxByOrNull { it.length() }
                        ?: error("No se encontró el archivo descargado")

                    val uriGuardado = guardarEnDescargas(archivo)

                    try {
                        val itemHistorial = DownloadHistory(
                            id = System.currentTimeMillis(),
                            titulo = video.titulo,
                            miniatura = video.miniatura,
                            duracion = video.duracion,
                            detalle = "${opcion.etiqueta} ${if (opcion.esAudio) "Audio" else "MP4"} • ${formatoTamano(archivo.length())}",
                            esAudio = opcion.esAudio,
                            tamanoBytes = archivo.length(),
                            uri = uriGuardado.toString(),
                            fecha = System.currentTimeMillis(),
                            carpeta = CARPETA_VISIBLE
                        )
                        HistoryRepository(app).agregarElemento(itemHistorial)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    Triple(archivo.name, uriGuardado.toString(), opcion.esAudio)
                }
                val (nombre, uriMedia, esAudio) = resultado
                _cola.value = _cola.value.filterNot { it.id == idDescarga }
                _descarga.value = DescargaState.Terminada(
                    nombre = nombre,
                    carpeta = CARPETA_VISIBLE,
                    uri = uriMedia,
                    esAudio = esAudio
                )
                DownloadService.notificarCompletado(app, video.titulo, uriMedia, esAudio)
            } catch (e: CancellationException) {
                _cola.value = _cola.value.filterNot { it.id == idDescarga }
                DownloadService.detener(app)
                throw e
            } catch (e: Exception) {
                _cola.value = _cola.value.filterNot { it.id == idDescarga }
                _descarga.value = if (cancelado) DescargaState.Ninguna
                else DescargaState.Fallo(limpiarMensajeError(e.message))
                DownloadService.detener(app)
            } finally {
                temporal.deleteRecursively()
                _almacenamiento.value = obtenerInfoAlmacenamiento()
            }
        }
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
    }

    fun cancelarDescargaEnCola(id: String) {
        _cola.value = _cola.value.filterNot { it.id == id }
        cancelar()
    }

    fun priorizarDescarga(id: String) {
        val actual = _cola.value.toMutableList()
        val index = actual.indexOfFirst { it.id == id }
        if (index > 0) {
            val item = actual.removeAt(index)
            actual.add(0, item)
            _cola.value = actual
        }
    }

    fun cancelar() {
        cancelado = true
        YoutubeDL.getInstance().destroyProcessById(PROCESS_ID)
    }

    fun descartarResultado() {
        if (_descarga.value !is DescargaState.EnCurso) _descarga.value = DescargaState.Ninguna
    }

    private fun limpiarMensajeError(msg: String?): String {
        if (msg == null) return "Ocurrió un error inesperado"
        val lineasLimpias = msg.lines()
            .filterNot { it.contains("WARNING:", ignoreCase = true) }
            .joinToString("\n")
            .trim()
        return lineasLimpias.ifEmpty { "Error durante la ejecución" }
    }

    private fun aBytes(valor: String, unidad: String): Long? {
        val n = valor.toDoubleOrNull() ?: return null
        val factor = when (unidad.firstOrNull()) {
            'K' -> 1024.0
            'M' -> 1024.0 * 1024.0
            'G' -> 1024.0 * 1024.0 * 1024.0
            else -> 1.0
        }
        return (n * factor).toLong()
    }

    private fun guardarEnDescargas(archivo: File): android.net.Uri {
        val resolver = getApplication<Application>().contentResolver

        val mime = when (archivo.extension.lowercase()) {
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            else -> "application/octet-stream"
        }

        val valores = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, archivo.name)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(
                MediaStore.Downloads.RELATIVE_PATH,
                if (CARPETA.isEmpty()) Environment.DIRECTORY_DOWNLOADS else "${Environment.DIRECTORY_DOWNLOADS}/$CARPETA"
            )
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
            ?: error("No se pudo crear el archivo en Descargas")

        try {
            resolver.openOutputStream(uri)?.use { salida ->
                archivo.inputStream().use { it.copyTo(salida) }
            } ?: error("No se pudo escribir en Descargas")

            valores.clear()
            valores.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, valores, null, null)
            return uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}
