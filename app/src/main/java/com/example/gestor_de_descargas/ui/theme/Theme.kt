package com.example.gestor_de_descargas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaClaro = lightColorScheme(
    primary = Color(0xFF4A1942),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF1DCEB),
    onPrimaryContainer = Color(0xFF3A0F33),
    secondaryContainer = Color(0xFFDDCFF5),
    onSecondaryContainer = Color(0xFF4B3A72),
    background = Color(0xFFFDF2F6),
    onBackground = Color(0xFF2B1B27),
    surface = Color(0xFFFFFAFC),
    onSurface = Color(0xFF2B1B27),
    surfaceVariant = Color(0xFFF6E9EF),
    onSurfaceVariant = Color(0xFF6E5B68),
    outline = Color(0xFFC9B3C0),
    outlineVariant = Color(0xFFE8D5DE),
    errorContainer = Color(0xFFFFE3E3),
    onErrorContainer = Color(0xFF8C1D18)
)

@Composable
fun DescargaProTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EsquemaClaro, content = content)
}