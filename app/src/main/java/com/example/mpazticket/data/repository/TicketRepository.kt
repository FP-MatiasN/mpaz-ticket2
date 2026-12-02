package com.example.mpazticket.data.repository

import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.TicketUpdateRequest
import com.example.mpazticket.data.remote.TicketsApi
import com.example.mpazticket.model.Ticket

// REPOSITORY de tickets: las 4 operaciones del CRUD contra el microservicio de tickets
class TicketRepository(private val api: TicketsApi) {

    // READ: owner = null trae todos los tickets (personal); con correo trae solo los de ese usuario
    suspend fun list(owner: String?): Resultado<List<Ticket>> = llamar { api.list(owner) }

    // CREATE
    suspend fun create(request: NewTicketRequest): Resultado<Ticket> = llamar { api.create(request) }

    // UPDATE: cambia el estado y el comentario de seguimiento
    suspend fun update(id: Long, status: String, comment: String): Resultado<Ticket> =
        llamar { api.update(id, TicketUpdateRequest(status, comment.trim())) }

    // DELETE
    suspend fun delete(id: Long): Resultado<Unit> = llamar { api.delete(id) }
}
