package com.example.gestor_de_descargas.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.gestor_de_descargas.model.Opcion
import com.example.gestor_de_descargas.model.VideoData
import com.example.gestor_de_descargas.util.etiquetaAltura
import com.example.gestor_de_descargas.util.formatoTamano
import com.example.gestor_de_descargas.util.resumen

private fun Opcion.textoChip(): String =
    if (tamanoBytes != null) "$etiqueta • ${formatoTamano(tamanoBytes)}" else etiqueta

private fun Opcion.textoBoton(): String {
    val base = "Descargar ${resumen()}"
    return if (tamanoBytes != null) "$base (${formatoTamano(tamanoBytes)})" else base
}

private fun elegirPorDefecto(lista: List<Opcion>): Opcion? =
    lista.firstOrNull { it.altura == 1080 }
        ?: lista.firstOrNull { (it.altura ?: 0) in 1..1080 }
        ?: lista.firstOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarjetaVideo(
    video: VideoData,
    habilitado: Boolean,
    onDescargar: (Opcion) -> Unit
) {
    val opcionesVideo = video.opciones.filter { !it.esAudio }
    val opcionesAudio = video.opciones.filter { it.esAudio }

    var modoAudio by remember(video) { mutableStateOf(opcionesVideo.isEmpty()) }
    var seleccionVideo by remember(video) { mutableStateOf<Opcion?>(elegirPorDefecto(opcionesVideo)) }
    var seleccionAudio by remember(video) { mutableStateOf<Opcion?>(opcionesAudio.firstOrNull()) }

    val opciones = if (modoAudio) opcionesAudio else opcionesVideo
    val seleccion = if (modoAudio) seleccionAudio else seleccionVideo

    val maxAltura = opcionesVideo.maxOfOrNull { it.altura ?: 0 } ?: 0
    val autor = video.autor ?: "Desconocido"
    val subtitulo =
        if (maxAltura > 0) "$autor • hasta ${etiquetaAltura(maxAltura)} disponible" else autor

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                AsyncImage(
                    model = video.miniatura,
                    contentDescription = "Miniatura",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        video.duracion,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    video.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SelectorModo(modoAudio = modoAudio, onCambio = { modoAudio = it })

            if (opciones.isEmpty()) {
                Text(
                    "No hay opciones disponibles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    opciones.forEach { o ->
                        ChipCalidad(
                            texto = o.textoChip(),
                            seleccionado = o == seleccion,
                            onClick = {
                                if (modoAudio) seleccionAudio = o else seleccionVideo = o
                            }
                        )
                    }
                }
            }

            Button(
                onClick = { seleccion?.let(onDescargar) },
                enabled = habilitado && seleccion != null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    seleccion?.textoBoton() ?: "Descargar",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SelectorModo(modoAudio: Boolean, onCambio: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Pestana(
                texto = "Video",
                icono = Icons.Filled.Videocam,
                seleccionada = !modoAudio,
                onClick = { onCambio(false) },
                modifier = Modifier.weight(1f)
            )
            Pestana(
                texto = "Solo audio",
                icono = Icons.Filled.MusicNote,
                seleccionada = modoAudio,
                onClick = { onCambio(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun Pestana(
    texto: String,
    icono: ImageVector,
    seleccionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (seleccionada) MaterialTheme.colorScheme.surface else Color.Transparent,
        border = if (seleccionada) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                texto,
                fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun ChipCalidad(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (seleccionado) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surface,
        contentColor = if (seleccionado) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface,
        border = if (seleccionado) null
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
