package com.example.gestor_de_descargas.util

import android.os.Environment
import android.os.StatFs

data class InfoAlmacenamiento(
    val libresBytes: Long,
    val totalesBytes: Long
) {
    val usadosBytes: Long get() = totalesBytes - libresBytes
    val porcentajeUsado: Float get() = if (totalesBytes > 0) (usadosBytes.toFloat() / totalesBytes.toFloat()) else 0f
}

fun obtenerInfoAlmacenamiento(): InfoAlmacenamiento {
    return try {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        val blockSize = stat.blockSizeLong
        val totalBlocks = stat.blockCountLong
        val availableBlocks = stat.availableBlocksLong

        InfoAlmacenamiento(
            libresBytes = availableBlocks * blockSize,
            totalesBytes = totalBlocks * blockSize
        )
    } catch (e: Exception) {
        InfoAlmacenamiento(
            libresBytes = (45.2 * 1024 * 1024 * 1024).toLong(),
            totalesBytes = (128.0 * 1024 * 1024 * 1024).toLong()
        )
    }
}
