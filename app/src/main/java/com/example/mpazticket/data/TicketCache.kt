package com.example.mpazticket.data

import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.model.Ticket

// MODO SIN CONEXION: un cambio que se hizo sin internet y falta enviar al microservicio.
// se guarda en una "cola" en el telefono y se envia solo cuando vuelve la conexion.
data class PendingOp(
    val type: String,          // CREATE, UPDATE o DELETE
    val ticketId: Long,        // CREATE: id temporal negativo; UPDATE/DELETE: numero de ticket
    val request: NewTicketRequest? = null, // solo CREATE: los datos del ticket nuevo
    val status: String = "",   // solo UPDATE
    val comment: String = ""   // solo UPDATE
) {
    companion object {
        const val CREATE = "CREATE"
        const val UPDATE = "UPDATE"
        const val DELETE = "DELETE"
    }
}

// lo que el repositorio necesita guardar en el telefono (LocalStore lo implementa).
// al ser una interfaz, en las pruebas unitarias se reemplaza por una version en memoria.
interface TicketCache {
    fun cachedTickets(): List<Ticket>
    fun saveCachedTickets(tickets: List<Ticket>)
    fun pendingOps(): List<PendingOp>
    fun savePendingOps(ops: List<PendingOp>)
}
