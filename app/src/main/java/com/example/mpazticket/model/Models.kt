package com.example.mpazticket.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// usuario con sesion iniciada (la clave NUNCA llega a la app: la guarda el microservicio con hash)
data class User(
    val email: String = "",
    val name: String = "",
    val role: String = ""
)

// reporte de mantencion. el id lo asigna el microservicio y es el numero de ticket (MP-1001...)
data class Ticket(
    val id: Long = 0,
    val owner: String = "",
    val ownerName: String = "",
    val category: String = "",
    val location: String = "",
    val description: String = "",
    val priority: String = "Media",
    val status: String = "Pendiente",
    val comment: String = "",
    val attachmentName: String = "",
    val attachmentUri: String = "",
    val attachmentType: String = "",
    // ---- datos de la reserva (null en los tickets antiguos, creados antes de esta version) ----
    val space: String? = null,
    val room: Int? = null,
    val reservationDate: String? = null, // fecha en formato AAAA-MM-DD
    val moduleNumber: Int? = null,
    // true = se creo o edito SIN CONEXION y todavia no llega al servidor (solo existe en el telefono)
    val pending: Boolean = false
)

// archivo pdf o word que sube el usuario (se guarda solo en el telefono)
data class Document(
    val id: Long,
    val owner: String,
    val name: String,
    val type: String,
    val uri: String
)

val roles = listOf("Funcionario", "Encargado TI", "Auxiliar")
val categories = listOf("Infraestructura", "Mobiliario", "Tecnología")
val priorities = listOf("Baja", "Media", "Alta")
val statuses = listOf("Pendiente", "Revisado", "Asignado", "En proceso", "Solucionado", "Cerrado")

// el encargado TI y el auxiliar ven todos los tickets; el funcionario solo los suyos
fun isStaff(role: String): Boolean = role != "Funcionario"

// un ticket creado sin conexion tiene un id negativo temporal hasta que el servidor le asigna su numero
fun ticketNumber(id: Long): String = if (id < 0) "MP-nuevo" else "MP-$id"

// un ticket esta "abierto" mientras no este solucionado ni cerrado
fun isOpen(ticket: Ticket): Boolean = ticket.status != "Solucionado" && ticket.status != "Cerrado"

// puede borrar el dueno mientras el ticket sigue pendiente, o el personal en cualquier momento
fun canDelete(ticket: Ticket, user: User): Boolean =
    isStaff(user.role) || (ticket.owner == user.email && ticket.status == "Pendiente")

// BUSCADOR + FILTRO: busca por numero, categoria, ubicacion o descripcion y filtra por estado
fun filterTickets(tickets: List<Ticket>, query: String, status: String): List<Ticket> {
    val q = query.trim().lowercase()
    return tickets
        .filter { status == "Todos" || it.status == status }
        .filter {
            q.isEmpty() ||
                ticketNumber(it.id).lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.location.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                (it.reservationDate ?: "").contains(q)
        }
        .sortedByDescending { ordenDeLista(it) }
}

// los tickets creados sin conexion (id negativo) van primero; el resto del mas nuevo al mas antiguo
private fun ordenDeLista(ticket: Ticket): Long =
    if (ticket.id < 0) Long.MAX_VALUE / 2 - ticket.id else ticket.id

// ---------- reserva: espacio, sala, fecha y modulo horario ----------

// un modulo horario es un bloque de la jornada escolar
data class Modulo(val numero: Int, val inicio: String, val fin: String) {
    val etiqueta: String get() = "Módulo $numero · $inicio–$fin"
}

val modulos = listOf(
    Modulo(1, "08:00", "08:45"),
    Modulo(2, "08:45", "09:30"),
    Modulo(3, "09:45", "10:30"),
    Modulo(4, "10:30", "11:15"),
    Modulo(5, "11:30", "12:15"),
    Modulo(6, "12:15", "13:00"),
    Modulo(7, "14:00", "14:45"),
    Modulo(8, "14:45", "15:30")
)

fun moduloPorNumero(numero: Int?): Modulo? = modulos.firstOrNull { it.numero == numero }

// espacios de la escuela que se pueden reservar (el microservicio valida la misma lista)
val espacios = listOf(
    "Sala de clases", "Laboratorio de computación", "Biblioteca", "Gimnasio",
    "Patio", "Sala de profesores", "Oficina administrativa"
)

// solo estos espacios tienen salas numeradas
val espaciosConSala = listOf("Sala de clases", "Laboratorio de computación")

const val SALA_MIN = 1
const val SALA_MAX = 50

fun usaSala(space: String): Boolean = espaciosConSala.contains(space)

// texto que se guarda en "location": "Sala de clases N° 12 (segundo piso)"
fun descripcionLugar(space: String, room: Int?, detalle: String = ""): String {
    val base = if (usaSala(space) && room != null) "$space N° $room" else space
    val extra = detalle.trim()
    return if (extra.isEmpty()) base else "$base ($extra)"
}

// errores de cada campo de la reserva (null = el campo esta bien)
class ErroresReserva(val fecha: String? = null, val sala: String? = null, val modulo: String? = null) {
    val hayErrores: Boolean get() = fecha != null || sala != null || modulo != null
}

// VALIDACION con mensaje por campo; "hoy" se puede cambiar para probarla en las pruebas unitarias
fun validarReserva(
    space: String,
    room: Int?,
    fechaIso: String,
    modulo: Int?,
    hoy: LocalDate = LocalDate.now()
): ErroresReserva {
    val fecha = parsearFecha(fechaIso)
    val errorFecha = when {
        fechaIso.isBlank() -> "Elige la fecha de la reserva en el calendario"
        fecha == null -> "La fecha no es válida"
        fecha.isBefore(hoy) -> "La fecha no puede ser anterior a hoy"
        esFinDeSemana(fecha) -> "Solo se puede reservar de lunes a viernes"
        else -> null
    }
    val errorSala = if (usaSala(space) && (room == null || room < SALA_MIN || room > SALA_MAX)) {
        "Elige el número de sala (del $SALA_MIN al $SALA_MAX)"
    } else {
        null
    }
    val errorModulo = if (moduloPorNumero(modulo) == null) "Elige un módulo horario" else null
    return ErroresReserva(errorFecha, errorSala, errorModulo)
}

// true si ya hay una reserva abierta para el mismo espacio, sala, fecha y modulo
fun hayConflicto(tickets: List<Ticket>, space: String, room: Int?, fechaIso: String, modulo: Int): Boolean =
    tickets.any {
        isOpen(it) && it.space == space && it.room == room &&
            it.reservationDate == fechaIso && it.moduleNumber == modulo
    }

// ---------- fechas ----------

fun parsearFecha(iso: String): LocalDate? = try {
    LocalDate.parse(iso)
} catch (e: Exception) {
    null
}

fun esFinDeSemana(fecha: LocalDate): Boolean =
    fecha.dayOfWeek == DayOfWeek.SATURDAY || fecha.dayOfWeek == DayOfWeek.SUNDAY

// el calendario solo deja elegir desde hoy y de lunes a viernes
fun esFechaReservable(fecha: LocalDate, hoy: LocalDate = LocalDate.now()): Boolean =
    !fecha.isBefore(hoy) && !esFinDeSemana(fecha)

// el calendario de Material 3 entrega la fecha en milisegundos UTC
fun millisUtcAFecha(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

fun fechaAMillisUtc(fecha: LocalDate): Long = fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private val formatoLargo = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CL"))

// "2026-12-14" -> "Lunes 14 de diciembre de 2026"
fun formatearFecha(iso: String?): String {
    val fecha = iso?.let { parsearFecha(it) } ?: return "Sin fecha"
    return formatoLargo.format(fecha).replaceFirstChar { it.uppercase() }
}

// "Lunes 14 de diciembre de 2026 · Módulo 3 · 09:45–10:30" (null si el ticket no tiene reserva)
fun textoReserva(ticket: Ticket): String? {
    val iso = ticket.reservationDate ?: return null
    val modulo = moduloPorNumero(ticket.moduleNumber)
    return formatearFecha(iso) + (if (modulo != null) " · ${modulo.etiqueta}" else "")
}

// ---------- clima (API externa) ----------

data class Clima(
    val temperatura: Double,
    val lluviaMm: Double,
    val descripcion: String,
    val consejo: String
)

// traduce el codigo de clima de Open-Meteo a texto
fun describirClima(code: Int): String = when (code) {
    0 -> "Despejado"
    1, 2, 3 -> "Parcialmente nublado"
    45, 48 -> "Niebla"
    in 51..57 -> "Llovizna"
    in 61..67 -> "Lluvia"
    in 71..77 -> "Nieve"
    in 80..82 -> "Chubascos"
    in 95..99 -> "Tormenta"
    else -> "Sin datos"
}

// consejo para el personal de mantencion segun el clima
fun consejoMantencion(code: Int, lluviaMm: Double): String {
    val llueve = lluviaMm > 0.0 || code in 51..67 || code in 80..82 || code in 95..99
    return if (llueve) {
        "Hay lluvia: revisa goteras y filtraciones."
    } else {
        "Buen día para revisar el exterior de la escuela."
    }
}
