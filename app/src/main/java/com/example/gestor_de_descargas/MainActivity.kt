package com.example.gestor_de_descargas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    PantallaPrincipal()
                }
            }
        }

    }
}

@Composable
fun PantallaPrincipal(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var url by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ){
        Text("Descargador", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Pega el enlace aquí")},
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                TextButton(onClick = {
                    url = clipboard.getText()?.text ?: ""
                }) { Text("Pegar")}
            }
        )

        Button(
            onClick = {vm.analizar(url)},
            enabled = url.isNotBlank() && state !is UiState.Analizando,
            modifier = Modifier.fillMaxSize()
        ){Text("Analizar")}

        when (val s = state) {
            UiState.Inactivo -> {}
            UiState.Analizando -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ){
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Analizando...")
                }
            }
            is UiState.Error -> {
                Text(
                    s.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
            is UiState.Listo -> TarjetaVideo(s.video)
        }
    }
}

@Composable
fun TarjetaVideo(video: VideoData) {
    Card(Modifier.fillMaxWidth()) {
        Column{
            AsyncImage(
                model = video.miniatura,
                contentDescription = "Miniatura",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(video.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 3)
                Text(
                    "${video.autor ?: "Desconocido"} • ${video.duracion}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
    Text("Calidades disponibles", style = MaterialTheme.typography.titleSmall)
    video.opciones.forEach { opcion ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Text(opcion.etiqueta, Modifier.padding(16.dp))
        }
    }
}
