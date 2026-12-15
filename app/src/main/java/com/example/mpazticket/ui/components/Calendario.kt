package com.example.mpazticket.ui.components

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.esFechaReservable
import com.example.mpazticket.model.fechaAMillisUtc
import com.example.mpazticket.model.formatearFecha
import com.example.mpazticket.model.millisUtcAFecha
import com.example.mpazticket.model.moduloPorNumero
import com.example.mpazticket.model.parsearFecha
import com.example.mpazticket.model.ticketNumber
import java.time.LocalTime
import java.time.ZoneId

// CALENDARIO (Material 3): boton que abre un selector de fecha.
// solo deja elegir desde hoy y de lunes a viernes (esFechaReservable, en Models.kt).
// la fecha se guarda como texto AAAA-MM-DD, el mismo formato que usa el microservicio.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(selectedIso: String, error: String?, onPicked: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            if (selectedIso.isBlank()) "Fecha de reserva: elegir en el calendario"
            else "Fecha de reserva: ${formatearFecha(selectedIso)}"
        )
        Spacer(Modifier.weight(1f))
    }
    FieldError(error)

    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = parsearFecha(selectedIso)?.let { fechaAMillisUtc(it) },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    esFechaReservable(millisUtcAFecha(utcTimeMillis))
            }
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onPicked(millisUtcAFecha(it).toString()) }
                    open = false
                }) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

// mensaje de error que se muestra debajo de un campo que no es de texto (lista, calendario)
@Composable
fun FieldError(error: String?) {
    if (error != null) {
        Text(
            error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

// RECURSO NATIVO: abre la app Calendario del telefono con la reserva ya escrita.
// se usa un Intent, asi la app NO necesita permisos de calendario: el usuario confirma en su calendario.
fun agregarAlCalendario(context: Context, ticket: Ticket): Boolean {
    val fecha = parsearFecha(ticket.reservationDate ?: "") ?: return false
    val modulo = moduloPorNumero(ticket.moduleNumber) ?: return false
    val zona = ZoneId.systemDefault()
    val inicio = fecha.atTime(LocalTime.parse(modulo.inicio)).atZone(zona).toInstant().toEpochMilli()
    val fin = fecha.atTime(LocalTime.parse(modulo.fin)).atZone(zona).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "Reserva ${ticketNumber(ticket.id)} · ${ticket.category}")
        putExtra(CalendarContract.Events.EVENT_LOCATION, ticket.location)
        putExtra(CalendarContract.Events.DESCRIPTION, ticket.description)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, inicio)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, fin)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }
}
