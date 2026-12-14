package com.example.gestor_de_descargas.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.gestor_de_descargas.model.DownloadHistory
import com.example.gestor_de_descargas.ui.components.Cabecera
import com.example.gestor_de_descargas.ui.components.MenuLateral
import com.example.gestor_de_descargas.ui.viewmodel.FiltroTipo
import com.example.gestor_de_descargas.ui.viewmodel.HistoryViewModel
import com.example.gestor_de_descargas.util.formatoTamano
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import android.content.ClipData

private fun formatearFecha(fechaMs: Long): String {
    val ahora = System.currentTimeMillis()
    val diff = ahora - fechaMs
    val horaMs = 60 * 60 * 1000L

    val horaFormato = SimpleDateFormat("HH:mm", Locale.getDefault()).format(fechaMs)
    val diaFormato = SimpleDateFormat("d MMM", Locale.getDefault()).format(fechaMs)

    return when {
        diff < 24 * horaMs -> "Hoy, $horaFormato"
        diff < 48 * horaMs -> "Ayer, $horaFormato"
        else -> diaFormato
    }
}

@Composable
fun PantallaHistorial(
    vm: HistoryViewModel = viewModel(),
    onIrAInicio: () -> Unit = {},
    onIrACola: () -> Unit = {}
) {
    val context = LocalContext.current
    val historialOriginal by vm.historialOriginal.collectAsStateWithLifecycle()
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()
    val filtro by vm.filtro.collectAsStateWithLifecycle()
    val cantidadVisible by vm.cantidadVisible.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val conteoTodos = historialOriginal.size
    val conteoVideo = remember(historialOriginal) { historialOriginal.count { !it.esAudio } }
    val conteoAudio = remember(historialOriginal) { historialOriginal.count { it.esAudio } }

    val tamanoTotalBytes = remember(historialOriginal) { historialOriginal.sumOf { it.tamanoBytes } }
    val textoTamanoTotal = remember(tamanoTotalBytes) { formatoTamano(tamanoTotalBytes) }

    val historialFiltrado = remember(historialOriginal, busqueda, filtro) {
        historialOriginal.filter { item ->
            val coincideFiltro = when (filtro) {
                FiltroTipo.TODOS -> true
                FiltroTipo.VIDEO -> !item.esAudio
                FiltroTipo.AUDIO -> item.esAudio
            }
            val coincideBusqueda = busqueda.isBlank() ||
                    item.titulo.contains(busqueda, ignoreCase = true) ||
                    item.detalle.contains(busqueda, ignoreCase = true)

            coincideFiltro && coincideBusqueda
        }
    }

    val itemsAMostrar = remember(historialFiltrado, cantidadVisible) {
        historialFiltrado.take(cantidadVisible)
    }

    val hayMas = historialFiltrado.size > cantidadVisible
    val restantes = historialFiltrado.size - cantidadVisible

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MenuLateral(
                onSeleccionarInicio = {
                    scope.launch {
                        drawerState.close()
                        onIrAInicio()
                    }
                },
                onSeleccionarCola = {
                    scope.launch {
                        drawerState.close()
                        onIrACola()
                    }
                },
                onSeleccionarHistorial = {
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Cabecera(onMenu = { scope.launch { drawerState.open() } })

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Completadas (${historialFiltrado.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = textoTamanoTotal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { vm.cambiarBusqueda(it) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Buscar por título o formato...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (busqueda.isNotEmpty()) {
                            IconButton(onClick = { vm.cambiarBusqueda("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Borrar")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChipFiltroHistorial(
                        texto = "Todos ($conteoTodos)",
                        seleccionado = filtro == FiltroTipo.TODOS,
                        onClick = { vm.cambiarFiltro(FiltroTipo.TODOS) }
                    )
                    ChipFiltroHistorial(
                        texto = "Video ($conteoVideo)",
                        seleccionado = filtro == FiltroTipo.VIDEO,
                        onClick = { vm.cambiarFiltro(FiltroTipo.VIDEO) }
                    )
                    ChipFiltroHistorial(
                        texto = "Audio ($conteoAudio)",
                        seleccionado = filtro == FiltroTipo.AUDIO,
                        onClick = { vm.cambiarFiltro(FiltroTipo.AUDIO) }
                    )
                }

                if (itemsAMostrar.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (busqueda.isNotBlank()) "No se encontraron resultados" else "No hay descargas en el historial",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsAMostrar.forEach { item ->
                            TarjetaHistorialItem(
                                item = item,
                                onReproducir = { vm.reproducirArchivo(context, item) }
                            )
                        }
                    }
                }

                if (hayMas) {
                    FilledTonalButton(
                        onClick = { vm.cargarMas() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Cargar más ($restantes restantes)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipFiltroHistorial(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (seleccionado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (seleccionado) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TarjetaHistorialItem(
    item: DownloadHistory,
    onReproducir: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 64.dp)
            ) {
                AsyncImage(
                    model = item.miniatura,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )
                if (item.duracion.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = item.duracion,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.titulo,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.carpeta} • ${formatearFecha(item.fecha)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = onReproducir,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Reproducir",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
