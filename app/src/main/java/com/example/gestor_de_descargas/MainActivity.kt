package com.example.gestor_de_descargas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.gestor_de_descargas.ui.screens.PantallaBienvenida
import com.example.gestor_de_descargas.ui.screens.PantallaCola
import com.example.gestor_de_descargas.ui.screens.PantallaHistorial
import com.example.gestor_de_descargas.ui.screens.PantallaPrincipal
import com.example.gestor_de_descargas.ui.theme.DescargaProTheme

enum class PantallaNavegacion {
    INICIO, COLA, HISTORIAL
}

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        procesarIntentCompartido(intent)

        setContent {
            DescargaProTheme {
                var mostrarSplash by remember { mutableStateOf(true) }
                var pantallaActual by remember { mutableStateOf(PantallaNavegacion.INICIO) }

                if (mostrarSplash) {
                    PantallaBienvenida(
                        onCompletado = { mostrarSplash = false }
                    )
                } else {
                    when (pantallaActual) {
                        PantallaNavegacion.INICIO -> {
                            PantallaPrincipal(
                                vm = mainViewModel,
                                onIrACola = { pantallaActual = PantallaNavegacion.COLA },
                                onIrAHistorial = { pantallaActual = PantallaNavegacion.HISTORIAL }
                            )
                        }
                        PantallaNavegacion.COLA -> {
                            PantallaCola(
                                onIrAInicio = { pantallaActual = PantallaNavegacion.INICIO },
                                onIrAHistorial = { pantallaActual = PantallaNavegacion.HISTORIAL }
                            )
                        }
                        PantallaNavegacion.HISTORIAL -> {
                            PantallaHistorial(
                                onIrAInicio = { pantallaActual = PantallaNavegacion.INICIO },
                                onIrACola = { pantallaActual = PantallaNavegacion.COLA }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarIntentCompartido(intent)
    }

    private fun procesarIntentCompartido(intent: Intent?) {
        val action = intent?.action
        var urlCompartida: String? = null

        if (action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val texto = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!texto.isNullOrBlank()) {
                val regex = Regex("""(https?://[^\s]+)""")
                urlCompartida = regex.find(texto)?.value
            }
        } else if (action == Intent.ACTION_VIEW) {
            urlCompartida = intent.dataString
        }

        if (!urlCompartida.isNullOrBlank()) {
            mainViewModel.cargarUrlCompartida(urlCompartida)
        }
    }
}
