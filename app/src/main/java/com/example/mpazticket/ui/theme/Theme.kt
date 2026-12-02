package com.example.mpazticket.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// paleta de la app: indigo + turquesa + ambar (Material 3)
private val colores = lightColorScheme(
    primary = Color(0xFF3F3D9E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E1FF),
    onPrimaryContainer = Color(0xFF1B1A5C),
    secondary = Color(0xFF0F8B8D),
    tertiary = Color(0xFFF2A33A),
    background = Color(0xFFF7F6FB),
    surface = Color.White
)

@Composable
fun MpazTicketTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, content = content)
}

// color de cada estado del ticket
fun statusColor(status: String): Color = when (status) {
    "Pendiente" -> Color(0xFFF2A33A)
    "Revisado" -> Color(0xFF3B82C4)
    "Asignado" -> Color(0xFF7E57C2)
    "En proceso" -> Color(0xFFE5703A)
    "Solucionado" -> Color(0xFF2E9E5B)
    else -> Color(0xFF757575)
}

// color de cada prioridad (se usa en las tarjetas de tickets)
fun priorityColor(priority: String): Color = when (priority) {
    "Alta" -> Color(0xFFD32F2F)
    "Media" -> Color(0xFFF2A33A)
    else -> Color(0xFF2E9E5B)
}
