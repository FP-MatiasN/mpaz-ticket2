package com.example.mpazticket.ui.screens

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mpazticket.model.isOpen
import com.example.mpazticket.model.textoReserva
import com.example.mpazticket.model.ticketNumber
import com.example.mpazticket.ui.AppViewModel
import com.example.mpazticket.ui.components.EmptyText
import com.example.mpazticket.ui.components.StatusChip
import com.example.mpazticket.ui.navigation.Routes

// vista de bienvenida despues de iniciar sesion: clima, resumen y ultimos tickets
@Composable
fun HomeScreen(vm: AppViewModel, onNavigate: (String) -> Unit) {
    val user = vm.currentUser ?: return
    var loadError by remember { mutableStateOf<String?>(null) }

    // al abrir la pantalla se piden los tickets al microservicio y el clima a la API externa
    LaunchedEffect(Unit) {
        vm.loadTickets { loadError = it }
        vm.loadClima()
    }

    val list = vm.tickets.sortedByDescending { it.id }
    val open = list.count { isOpen(it) }
    val done = list.size - open

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("Hola, ${user.name}", style = MaterialTheme.typography.headlineSmall)
                    Text("${user.role} · ${user.email}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (vm.loading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }
        loadError?.let { message ->
            item {
                Column {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = {
                        loadError = null
                        vm.loadTickets { loadError = it }
                    }) {
                        Text("Reintentar")
                    }
                }
            }
        }
        // API EXTERNA: clima actual de Santiago (Open-Meteo, consumida con Retrofit)
        vm.clima?.let { clima ->
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (vm.climaGuardado) "Clima en Santiago (último dato guardado)" else "Clima en Santiago",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            "${clima.temperatura.toInt()} °C · ${clima.descripcion}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(clima.consejo, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(list.size, "Total")
                StatCard(open, "Abiertos")
                StatCard(done, "Resueltos")
            }
        }
        item {
            Button(onClick = { onNavigate(Routes.NUEVO) }, modifier = Modifier.fillMaxWidth()) {
                Text("Reportar un problema")
            }
        }
        item {
            Text("Últimos tickets", style = MaterialTheme.typography.titleMedium)
        }
        if (list.isEmpty() && !vm.loading) {
            item { EmptyText("Aún no hay tickets registrados.") }
        }
        items(list.take(3), key = { it.id }) { ticket ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ticketNumber(ticket.id), style = MaterialTheme.typography.titleMedium)
                        Text("${ticket.category} · ${ticket.location}")
                        textoReserva(ticket)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                    StatusChip(ticket.status)
                }
            }
        }
    }
}

// ANIMACION: el numero sube de 0 al valor real
@Composable
private fun RowScope.StatCard(value: Int, label: String) {
    var target by remember { mutableStateOf(0) }
    LaunchedEffect(value) { target = value }
    val shown by animateIntAsState(targetValue = target, animationSpec = tween(800), label = "contador")
    ElevatedCard(modifier = Modifier.weight(1f)) {
        Column(Modifier.padding(14.dp)) {
            Text("$shown", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
