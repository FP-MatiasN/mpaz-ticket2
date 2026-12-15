package com.example.mpazticket.data

import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.TicketUpdateRequest
import com.example.mpazticket.data.remote.TicketsApi
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.data.repository.TicketRepository
import com.example.mpazticket.model.Ticket
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

// prueba las 4 operaciones del CRUD del repositorio de tickets con el servicio simulado
class TicketRepositoryTest {

    private val api = mockk<TicketsApi>()
    private val repo = TicketRepository(api, FakeTicketCache()) // con internet y copia local vacia
    private val ticket = Ticket(id = 1001, owner = "ana@escuela.cl", ownerName = "Ana", category = "Mobiliario",
        location = "Sala 3", description = "Silla rota en la sala")

    @Test
    fun `list sin owner pide todos los tickets`() = runTest {
        coEvery { api.list(null) } returns Response.success(listOf(ticket))

        val r = repo.list(null)

        assertEquals(Resultado.Ok(listOf(ticket)), r)
        coVerify { api.list(null) }
    }

    @Test
    fun `list con owner pide solo los de ese usuario`() = runTest {
        coEvery { api.list("ana@escuela.cl") } returns Response.success(listOf(ticket))

        val r = repo.list("ana@escuela.cl")

        assertEquals(Resultado.Ok(listOf(ticket)), r)
    }

    @Test
    fun `create devuelve el ticket con su numero`() = runTest {
        val request = NewTicketRequest(
            "ana@escuela.cl", "Ana", "Mobiliario", "Sala 3", "Silla rota en la sala", "Media", "", "", "",
            "Sala de clases", 3, "2026-12-15", 2
        )
        coEvery { api.create(request) } returns Response.success(ticket)

        val r = repo.create(request)

        assertEquals(Resultado.Ok(ticket), r)
    }

    @Test
    fun `update envia el estado y el comentario sin espacios sobrantes`() = runTest {
        val actualizado = ticket.copy(status = "En proceso", comment = "Ya vamos")
        coEvery { api.update(1001, any()) } returns Response.success(actualizado)

        val r = repo.update(1001, "En proceso", "  Ya vamos ")

        assertEquals(Resultado.Ok(actualizado), r)
        coVerify { api.update(1001, TicketUpdateRequest("En proceso", "Ya vamos")) }
    }

    @Test
    fun `delete responde Ok cuando el servidor contesta sin contenido`() = runTest {
        coEvery { api.delete(1001) } returns Response.success<Unit>(null)

        val r = repo.delete(1001)

        assertTrue(r is Resultado.Ok)
    }
}
