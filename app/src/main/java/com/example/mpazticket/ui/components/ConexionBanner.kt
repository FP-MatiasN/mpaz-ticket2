package com.example.mpazticket.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// AVISO DE CONEXION (con animacion): aparece cuando no hay internet o hay cambios sin enviar.
// la app sigue funcionando: usa los datos guardados en el telefono.
@Composable
fun ConexionBanner(sinConexion: Boolean, pendientes: Int, onSincronizar: () -> Unit) {
    val cambios = if (pendientes == 1) "1 cambio" else "$pendientes cambios"
    val texto = when {
        sinConexion && pendientes > 0 -> "Sin conexión · modo local · $cambios por enviar"
        sinConexion -> "Sin conexión · usando los datos guardados en el teléfono"
        else -> "$cambios sin sincronizar"
    }
    AnimatedVisibility(
        visible = sinConexion || pendientes > 0,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Surface(color = Color(0xFFFFF3CD), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    texto,
                    color = Color(0xFF5C4300),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                // con internet pero con cambios pendientes: permite reintentar el envio a mano
                if (!sinConexion && pendientes > 0) {
                    TextButton(onClick = onSincronizar) { Text("Sincronizar") }
                }
            }
        }
    }
}
