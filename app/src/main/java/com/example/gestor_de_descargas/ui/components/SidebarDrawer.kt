package com.example.gestor_de_descargas.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ItemMenu(
    texto: String,
    icono: ImageVector,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(texto, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = { Icon(icono, contentDescription = null) },
        selected = false,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
fun MenuLateral(
    onSeleccionarInicio: () -> Unit = {},
    onSeleccionarCola: () -> Unit = {},
    onSeleccionarHistorial: () -> Unit = {}
) {
    ModalDrawerSheet(
        modifier = Modifier.width(260.dp)
    ) {
        Text(
            text = "DescargaPro",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
        )
        ItemMenu(
            texto = "Inicio",
            icono = Icons.Filled.Home,
            onClick = onSeleccionarInicio
        )
        ItemMenu(
            texto = "Cola de descargas",
            icono = Icons.Filled.Download,
            onClick = onSeleccionarCola
        )
        ItemMenu(
            texto = "Historial",
            icono = Icons.Filled.History,
            onClick = onSeleccionarHistorial
        )
    }
}
