package com.example.mpazticket.model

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
    val attachmentType: String = ""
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

fun ticketNumber(id: Long): String = "MP-$id"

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
                it.description.lowercase().contains(q)
        }
        .sortedByDescending { it.id }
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
