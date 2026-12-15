package com.example.mpazticket.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.User
import com.example.mpazticket.model.canDelete
import com.example.mpazticket.model.categories
import com.example.mpazticket.model.SALA_MAX
import com.example.mpazticket.model.SALA_MIN
import com.example.mpazticket.model.descripcionLugar
import com.example.mpazticket.model.espacios
import com.example.mpazticket.model.filterTickets
import com.example.mpazticket.model.isStaff
import com.example.mpazticket.model.moduloPorNumero
import com.example.mpazticket.model.modulos
import com.example.mpazticket.model.textoReserva
import com.example.mpazticket.model.usaSala
import com.example.mpazticket.model.validarReserva
import com.example.mpazticket.model.priorities
import com.example.mpazticket.model.statuses
import com.example.mpazticket.model.ticketNumber
import com.example.mpazticket.ui.AppViewModel
import com.example.mpazticket.ui.components.AppTextField
import com.example.mpazticket.ui.components.DateField
import com.example.mpazticket.ui.components.FieldError
import com.example.mpazticket.ui.components.agregarAlCalendario
import com.example.mpazticket.ui.components.DropdownField
import com.example.mpazticket.ui.components.EmptyText
import com.example.mpazticket.ui.components.FormColumn
import com.example.mpazticket.ui.components.PickedFile
import com.example.mpazticket.ui.components.StatusChip
import com.example.mpazticket.ui.theme.priorityColor
import com.example.mpazticket.ui.components.fileTypeLabel
import com.example.mpazticket.ui.components.openFile
import com.example.mpazticket.ui.components.rememberFilePicker
import com.example.mpazticket.ui.components.ticketFileTypes

// formulario para reportar un problema y RESERVAR un espacio (crea un ticket nuevo)
@Composable
fun NuevoTicketScreen(vm: AppViewModel, show: (String) -> Unit, onSent: () -> Unit) {
    var category by remember { mutableStateOf(categories.first()) }
    var priority by remember { mutableStateOf("Media") }
    var space by remember { mutableStateOf(espacios.first()) }
    var room by remember { mutableStateOf<Int?>(null) }
    var date by remember { mutableStateOf("") }
    var module by remember { mutableStateOf<Int?>(null) }
    var detail by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var attachment by remember { mutableStateOf<PickedFile?>(null) }
    var roomError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var moduleError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }

    // archivo opcional (foto, pdf o word) usando el selector nativo del telefono
    val pickFile = rememberFilePicker(ticketFileTypes) { attachment = it }

    FormColumn {
        DropdownField("Categoría", categories, category) { category = it }
        DropdownField("Prioridad", priorities, priority) { priority = it }

        // ---- datos de la reserva ----
        DropdownField("Espacio", espacios, space) { space = it; roomError = null }
        // seleccion numerica de sala (1 a 50): solo en salas de clases y laboratorios
        if (usaSala(space)) {
            DropdownField(
                "N° de sala",
                (SALA_MIN..SALA_MAX).map { it.toString() },
                room?.toString() ?: "elegir"
            ) { room = it.toInt(); roomError = null }
            FieldError(roomError)
        }
        // calendario de Material 3
        DateField(date, dateError) { date = it; dateError = null }
        DropdownField("Módulo horario", modulos.map { it.etiqueta }, moduloPorNumero(module)?.etiqueta ?: "elegir") { label ->
            module = modulos.first { it.etiqueta == label }.numero
            moduleError = null
        }
        FieldError(moduleError)
        AppTextField(detail, { detail = it }, "Detalle del lugar (opcional: piso, pasillo...)")

        AppTextField(
            description,
            { description = it; descriptionError = null },
            "Describe el problema",
            descriptionError,
            multiline = true
        )

        val file = attachment
        if (file == null) {
            OutlinedButton(onClick = pickFile, modifier = Modifier.fillMaxWidth()) {
                Text("Adjuntar foto o documento (opcional)")
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Adjunto: ${file.name}", modifier = Modifier.weight(1f))
                TextButton(onClick = { attachment = null }) { Text("Quitar") }
            }
        }

        Button(
            onClick = {
                // validaciones del formulario, con un mensaje por campo (validarReserva esta en Models.kt)
                val errores = validarReserva(space, room, date, module)
                dateError = errores.fecha
                roomError = errores.sala
                moduleError = errores.modulo
                descriptionError = if (description.trim().length < 10) "Describe el problema (mínimo 10 caracteres)" else null
                val selectedModule = module
                if (!errores.hayErrores && descriptionError == null && selectedModule != null) {
                    // el ticket se envia al microservicio de tickets; sin internet queda guardado en el telefono
                    vm.createTicket(
                        category, descripcionLugar(space, room, detail), description, priority,
                        space, room, date, selectedModule,
                        file?.name ?: "", file?.uri ?: "", file?.type ?: ""
                    ) { ticket, error ->
                        if (ticket != null) {
                            show(
                                if (ticket.pending) {
                                    "Reserva guardada en tu teléfono. Se enviará cuando vuelva internet."
                                } else {
                                    "Ticket ${ticketNumber(ticket.id)} creado."
                                }
                            )
                            onSent()
                        } else {
                            show(error ?: "No se pudo crear el ticket.")
                        }
                    }
                }
            },
            enabled = !vm.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enviar ticket")
        }
        ServerWaitHint(vm.loading)
    }
}

// lista de tickets con buscador y filtro por estado
@Composable
fun TicketsScreen(vm: AppViewModel, show: (String) -> Unit) {
    val user = vm.currentUser ?: return
    var filter by remember { mutableStateOf("Todos") }
    var query by remember { mutableStateOf("") }
    var loadError by remember { mutableStateOf<String?>(null) }

    // al abrir la pantalla se actualiza la lista desde el microservicio
    LaunchedEffect(Unit) { vm.loadTickets { loadError = it } }

    // el filtro y el buscador estan en Models.kt (filterTickets)
    val list = filterTickets(vm.tickets, query, filter)

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar por número, lugar o texto") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                loadError = null
                vm.loadTickets { loadError = it }
            }) {
                Text("Actualizar")
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("Todos") + statuses) { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option) }
                )
            }
        }
        if (vm.loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }
        loadError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (list.isEmpty() && !vm.loading) {
                item { EmptyText("No hay tickets en esta vista.") }
            }
            items(list, key = { it.id }) { ticket ->
                TicketCard(ticket, user, vm, show)
            }
        }
    }
}

// tarjeta que se abre al tocarla (ANIMACION animateContentSize) y muestra el detalle
@Composable
private fun TicketCard(ticket: Ticket, user: User, vm: AppViewModel, show: (String) -> Unit) {
    val staff = isStaff(user.role)
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var newStatus by remember(ticket.status) { mutableStateOf(ticket.status) }
    var comment by remember(ticket.comment) { mutableStateOf(ticket.comment) }
    var confirmDelete by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { expanded = !expanded }
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ticketNumber(ticket.id), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusChip(ticket.status)
            }
            Row {
                Text("${ticket.category} · Prioridad ")
                Text(ticket.priority, color = priorityColor(ticket.priority), style = MaterialTheme.typography.titleSmall)
            }
            Text("Ubicación: ${ticket.location}")
            textoReserva(ticket)?.let { Text("Reserva: $it") }
            if (ticket.pending) {
                Text(
                    "Guardado en el teléfono · se enviará cuando haya internet",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB26A00)
                )
            }

            if (expanded) {
                HorizontalDivider()
                Text(ticket.description)
                Text("Reportado por: ${ticket.ownerName}", style = MaterialTheme.typography.bodySmall)
                if (ticket.comment.isNotBlank()) {
                    Text("Comentario: ${ticket.comment}", color = MaterialTheme.colorScheme.secondary)
                }
                // RECURSO NATIVO: agrega la reserva a la app Calendario del telefono (sin pedir permisos)
                if (ticket.reservationDate != null) {
                    TextButton(onClick = {
                        if (!agregarAlCalendario(context, ticket)) {
                            show("No se pudo abrir el calendario del teléfono.")
                        }
                    }) {
                        Text("Agregar al calendario del teléfono")
                    }
                }
                if (ticket.attachmentUri.isNotBlank()) {
                    TextButton(onClick = {
                        if (!openFile(context, ticket.attachmentUri, ticket.attachmentType)) {
                            show("No hay una aplicación para abrir este archivo.")
                        }
                    }) {
                        Text("Ver adjunto (${fileTypeLabel(ticket.attachmentType)})")
                    }
                }
                // solo el encargado TI y el auxiliar pueden cambiar el estado
                if (staff) {
                    HorizontalDivider()
                    DropdownField("Estado", statuses, newStatus) { newStatus = it }
                    AppTextField(comment, { comment = it }, "Comentario de seguimiento")
                    Button(
                        onClick = {
                            // UPDATE: se envia el nuevo estado al microservicio
                            vm.updateTicket(ticket.id, newStatus, comment) { error ->
                                show(error ?: "Ticket actualizado.")
                            }
                        },
                        enabled = !vm.loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar cambios")
                    }
                }
                // DELETE: el dueno puede borrar su ticket mientras esta pendiente; el personal siempre
                if (canDelete(ticket, user)) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Text("  Eliminar ticket")
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar ticket") },
            text = { Text("¿Quieres eliminar el ticket ${ticketNumber(ticket.id)}?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteTicket(ticket.id) { error -> show(error ?: "Ticket eliminado.") }
                }) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
