package com.example.mpazticket.data

import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.TicketUpdateRequest
import com.example.mpazticket.data.remote.TicketsApi
import com.example.mpazticket.model.Ticket
import java.io.IOException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

// "microservicio de mentira": guarda los tickets en memoria y deja programar fallos (sin red, error 503, 409...)
class FakeTicketsApi : TicketsApi {
    val servidor = mutableListOf<Ticket>()   // lo que "hay en la base de datos"
    val creadas = mutableListOf<NewTicketRequest>()
    val actualizadas = mutableListOf<Pair<Long, TicketUpdateRequest>>()
    val borradas = mutableListOf<Long>()
    var siguienteId = 2001L

    var sinRed = false                       // true: toda llamada lanza IOException
    var codigoDeError: Int? = null           // si tiene valor, toda llamada responde con ese codigo HTTP
    var mensajeDeError = ""
    var maximoDeCreates: Int? = null         // despues de tantos creates exitosos, se "corta" la red

    private fun <T> falla(): Response<T>? {
        if (sinRed) throw IOException("sin red")
        val codigo = codigoDeError ?: return null
        val cuerpo = if (mensajeDeError.isEmpty()) "" else """{"message":"$mensajeDeError"}"""
        return Response.error(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
    }

    override suspend fun list(owner: String?): Response<List<Ticket>> {
        falla<List<Ticket>>()?.let { return it }
        return Response.success(servidor.filter { owner == null || it.owner == owner })
    }

    override suspend fun create(body: NewTicketRequest): Response<Ticket> {
        falla<Ticket>()?.let { return it }
        val limite = maximoDeCreates
        if (limite != null && creadas.size >= limite) throw IOException("se corto la red")
        creadas.add(body)
        val ticket = Ticket(
            id = siguienteId++, owner = body.owner, ownerName = body.ownerName, category = body.category,
            location = body.location, description = body.description, priority = body.priority,
            space = body.space, room = body.room, reservationDate = body.reservationDate,
            moduleNumber = body.moduleNumber
        )
        servidor.add(ticket)
        return Response.success(ticket)
    }

    override suspend fun update(id: Long, body: TicketUpdateRequest): Response<Ticket> {
        falla<Ticket>()?.let { return it }
        val actual = servidor.firstOrNull { it.id == id }
            ?: return Response.error(404, """{"message":"El ticket no existe."}""".toResponseBody("application/json".toMediaType()))
        actualizadas.add(id to body)
        val nuevo = actual.copy(status = body.status, comment = body.comment)
        servidor[servidor.indexOf(actual)] = nuevo
        return Response.success(nuevo)
    }

    override suspend fun delete(id: Long): Response<Unit> {
        falla<Unit>()?.let { return it }
        borradas.add(id)
        servidor.removeAll { it.id == id }
        return Response.success<Unit>(null)
    }
}
