package com.example.gestor_de_descargas.util

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

fun reproducirArchivo(
    context: Context,
    uriString: String,
    esAudio: Boolean = false,
    titulo: String? = null
) {
    if (uriString.isBlank() && titulo.isNullOrBlank()) {
        Toast.makeText(context, "Ubicación del archivo no disponible", Toast.LENGTH_SHORT).show()
        return
    }

    try {
        var uriParaAbrir: Uri? = null

        // 1. Si es content:// intentamos verificar o usar directamente
        if (uriString.startsWith("content://")) {
            val parsedUri = Uri.parse(uriString)
            try {
                context.contentResolver.openFileDescriptor(parsedUri, "r")?.use {}
                uriParaAbrir = parsedUri
            } catch (e: Exception) {
                // Si el Content URI original expiró o fue borrado, se probarán fallbacks
                uriParaAbrir = null
            }
        }

        // 2. Si es file:// o ruta de archivo física
        if (uriParaAbrir == null && (uriString.startsWith("file://") || uriString.startsWith("/"))) {
            val filePath = if (uriString.startsWith("file://")) {
                Uri.parse(uriString).path.orEmpty()
            } else {
                uriString
            }
            val file = File(filePath)
            if (file.exists()) {
                uriParaAbrir = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            }
        }

        // 3. Fallback: buscar en la carpeta pública de Descargas por título o nombre
        if (uriParaAbrir == null) {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (downloadsDir.exists() && downloadsDir.isDirectory) {
                val archivos = downloadsDir.listFiles()
                val coincidencia = archivos?.firstOrNull { f ->
                    !titulo.isNullOrBlank() && f.name.contains(titulo, ignoreCase = true)
                }
                if (coincidencia != null && coincidencia.exists()) {
                    uriParaAbrir = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        coincidencia
                    )
                }
            }
        }

        // 4. Fallback: Buscar en MediaStore.Downloads por título
        if (uriParaAbrir == null && !titulo.isNullOrBlank()) {
            val projection = arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME)
            val selection = "${MediaStore.Downloads.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$titulo%")
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID))
                    uriParaAbrir = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                }
            }
        }

        // 5. Si todo falla, intentamos usar la Uri parseada directamente
        if (uriParaAbrir == null) {
            if (uriString.isNotBlank()) {
                uriParaAbrir = Uri.parse(uriString)
            } else {
                Toast.makeText(context, "No se encontró el archivo descargado", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Determinar tipo MIME de forma precisa
        val extension = MimeTypeMap.getFileExtensionFromUrl(uriString)
            .ifBlank {
                val str = uriParaAbrir.toString()
                if (str.contains(".")) str.substringAfterLast(".").lowercase() else ""
            }

        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            ?: context.contentResolver.getType(uriParaAbrir)
            ?: if (esAudio) "audio/*" else "video/*"

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uriParaAbrir, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooserTitle = if (esAudio) "Reproducir audio con..." else "Reproducir video con..."
        val chooser = Intent.createChooser(intent, chooserTitle)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "No se encontró una aplicación para reproducir el archivo", Toast.LENGTH_SHORT).show()
    }
}
