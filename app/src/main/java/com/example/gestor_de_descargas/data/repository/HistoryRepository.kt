package com.example.gestor_de_descargas.data.repository

import android.content.Context
import com.example.gestor_de_descargas.model.DownloadHistory
import org.json.JSONArray
import org.json.JSONObject

class HistoryRepository(context: Context) {

    private val prefs = context.getSharedPreferences("download_history_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_HISTORY = "key_history_json"
    }

    fun obtenerHistorial(): List<DownloadHistory> {
        val jsonStr = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        val lista = mutableListOf<DownloadHistory>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                lista.add(
                    DownloadHistory(
                        id = obj.optLong("id", System.currentTimeMillis()),
                        titulo = obj.optString("titulo", "Sin título"),
                        miniatura = if (obj.has("miniatura") && !obj.isNull("miniatura")) obj.getString("miniatura") else null,
                        duracion = obj.optString("duracion", "00:00"),
                        detalle = obj.optString("detalle", ""),
                        esAudio = obj.optBoolean("esAudio", false),
                        tamanoBytes = obj.optLong("tamanoBytes", 0L),
                        uri = obj.optString("uri", ""),
                        fecha = obj.optLong("fecha", System.currentTimeMillis()),
                        carpeta = obj.optString("carpeta", "/Descargas")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return lista
    }

    fun agregarElemento(item: DownloadHistory) {
        val actual = obtenerHistorial().toMutableList()
        actual.add(0, item)
        guardarLista(actual)
    }

    private fun guardarLista(lista: List<DownloadHistory>) {
        val array = JSONArray()
        for (item in lista) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("titulo", item.titulo)
                put("miniatura", item.miniatura)
                put("duracion", item.duracion)
                put("detalle", item.detalle)
                put("esAudio", item.esAudio)
                put("tamanoBytes", item.tamanoBytes)
                put("uri", item.uri)
                put("fecha", item.fecha)
                put("carpeta", item.carpeta)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }
}
