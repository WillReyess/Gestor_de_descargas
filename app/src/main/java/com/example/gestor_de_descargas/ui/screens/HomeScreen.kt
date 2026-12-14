package com.example.gestor_de_descargas.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gestor_de_descargas.MainViewModel
import com.example.gestor_de_descargas.model.DescargaState
import com.example.gestor_de_descargas.model.UiState
import com.example.gestor_de_descargas.ui.components.Cabecera
import com.example.gestor_de_descargas.ui.components.MenuLateral
import com.example.gestor_de_descargas.ui.components.SeccionDescarga
import com.example.gestor_de_descargas.ui.components.TarjetaVideo
import com.example.gestor_de_descargas.ui.components.VideoCardSkeleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PantallaPrincipal(
    vm: MainViewModel = viewModel(),
    onIrACola: () -> Unit = {},
    onIrAHistorial: () -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val descarga by vm.descarga.collectAsStateWithLifecycle()
    val urlInputState by vm.urlInput.collectAsStateWithLifecycle()

    var url by remember { mutableStateOf(urlInputState) }
    val clipboard = LocalClipboardManager.current
    val enCurso = descarga is DescargaState.EnCurso

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(urlInputState) {
        if (urlInputState.isNotBlank() && url != urlInputState) {
            url = urlInputState
        }
    }

    LaunchedEffect(url) {
        val limpio = url.trim()
        if (limpio.startsWith("http://") || limpio.startsWith("https://")) {
            vm.actualizarUrlInput(limpio)
            delay(400)
            vm.analizar(limpio)
        } else if (limpio.isEmpty()) {
            vm.actualizarUrlInput("")
            vm.limpiar()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MenuLateral(
                onSeleccionarInicio = {
                    scope.launch { drawerState.close() }
                },
                onSeleccionarCola = {
                    scope.launch {
                        drawerState.close()
                        onIrACola()
                    }
                },
                onSeleccionarHistorial = {
                    scope.launch {
                        drawerState.close()
                        onIrAHistorial()
                    }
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

                if (descarga !is DescargaState.Ninguna) {
                    SeccionDescarga(
                        descarga = descarga,
                        onCancelar = { vm.cancelar() },
                        onDescartar = { vm.descartarResultado() },
                        onVerCola = onIrACola
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Nuevo enlace",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            placeholder = { Text("https://...") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            trailingIcon = {
                                if (url.isNotEmpty()) {
                                    IconButton(onClick = { url = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Borrar")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = { vm.analizar(url, forzar = true) }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { url = clipboard.getText()?.text ?: "" },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pegar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                when (val s = state) {
                    UiState.Inactivo -> {}
                    UiState.Analizando -> {
                        VideoCardSkeleton()
                    }
                    is UiState.Error -> {
                        Text(
                            s.mensaje,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    is UiState.Listo -> {
                        TarjetaVideo(
                            video = s.video,
                            habilitado = !enCurso,
                            onDescargar = { opcion -> vm.descargar(opcion) }
                        )
                    }
                }
            }
        }
    }
}
