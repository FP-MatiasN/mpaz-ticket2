package com.example.mpazticket.data

import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.TicketUpdateRequest
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.data.repository.TicketRepository
import com.example.mpazticket.model.Ticket
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// PRUEBAS DEL MODO SIN CONEXION
// se usa un servicio de mentira (FakeTicketsApi) y una copia local en memoria (FakeTicketCache).
// "internet" simula el modo avion: false = sin conexion, true = con conexion.
class TicketRepositoryOfflineTest {

    private val api = FakeTicketsApi()
    private val cache = FakeTicketCache()
    private var internet = true
    private var contador = 0L
    private val repo = TicketRepository(api, cache, { internet }, { contador -= 1; contador })

    private val ana = "ana@escuela.cl"
    private val t1 = Ticket(1001, ana, "Ana", "Mobiliario", "Sala de clases N° 12", "Silla rota", "Media", "Pendiente",
        space = "Sala de clases", room = 12, reservationDate = "2026-12-14", moduleNumber = 3)
    private val t2 = Ticket(1002, "luis@escuela.cl", "Luis", "Tecnología", "Biblioteca", "Proyector", "Alta", "Pendiente")

    private fun request(modulo: Int = 3, fecha: String = "2026-12-15", sala: Int? = 12) = NewTicketRequest(
        ana, "Ana", "Mobiliario", "Sala de clases N° $sala", "Silla rota en la sala", "Media", "", "", "",
        "Sala de clases", sala, fecha, modulo
    )

    private fun crearSinInternet(r: NewTicketRequest = request()): Ticket {
        internet = false
        val resultado = runBlocking { repo.create(r) }
        return (resultado as Resultado.Ok).dato
    }

    @Test
    fun `sin internet list devuelve la copia del telefono solo del usuario`() = runBlocking {
        cache.saveCachedTickets(listOf(t1, t2))
        internet = false

        val r = repo.list(ana)

        assertEquals(Resultado.Ok(listOf(t1)), r)
        assertTrue(repo.modoLocal)
    }

    @Test
    fun `con internet list actualiza la copia del telefono`() = runBlocking {
        api.servidor.add(t1)

        val r = repo.list(null)

        assertEquals(Resultado.Ok(listOf(t1)), r)
        assertEquals(listOf(t1), cache.cachedTickets())
        assertFalse(repo.modoLocal)
    }

    @Test
    fun `sin internet create guarda el ticket pendiente y no llama al servidor`() {
        val ticket = crearSinInternet()

        assertEquals(-1L, ticket.id)
        assertTrue(ticket.pending)
        assertEquals("Pendiente", ticket.status)
        assertEquals("Sala de clases", ticket.space)
        assertEquals(12, ticket.room)
        assertEquals("2026-12-15", ticket.reservationDate)
        assertEquals(3, ticket.moduleNumber)
        assertTrue(api.creadas.isEmpty())
        assertEquals(1, repo.pendientes())
        assertEquals(listOf(ticket), cache.cachedTickets())
        assertTrue(repo.modoLocal)
    }

    @Test
    fun `sin internet create rechaza una reserva repetida`() = runBlocking {
        cache.saveCachedTickets(listOf(t1.copy(reservationDate = "2026-12-15")))
        internet = false

        val r = repo.create(request())

        assertTrue(r is Resultado.Error)
        assertTrue((r as Resultado.Error).mensaje.contains("ya aparece reservado"))
        assertEquals(0, repo.pendientes())
    }

    @Test
    fun `al volver internet sincronizar envia el ticket y cambia el id temporal por el real`() = runBlocking {
        crearSinInternet()
        internet = true

        val sync = repo.sincronizar()

        assertEquals(1, sync.enviados)
        assertEquals(0, sync.faltan)
        assertEquals(1, api.creadas.size)
        assertEquals(listOf(2001L), cache.cachedTickets().map { it.id })
        assertFalse(cache.cachedTickets().first().pending)
        assertEquals(0, repo.pendientes())
    }

    @Test
    fun `list con internet envia primero lo pendiente y no duplica el ticket`() = runBlocking {
        crearSinInternet()
        internet = true

        val r = repo.list(ana) as Resultado.Ok

        assertEquals(listOf(2001L), r.dato.map { it.id })
        assertEquals(1, api.servidor.size)
    }

    @Test
    fun `sin internet update guarda el cambio y despues se envia al servidor`() = runBlocking {
        api.servidor.add(t1)
        cache.saveCachedTickets(listOf(t1))
        internet = false

        val r = repo.update(1001, "En proceso", "  ya vamos ") as Resultado.Ok

        assertEquals("En proceso", r.dato.status)
        assertEquals("ya vamos", r.dato.comment)
        assertTrue(r.dato.pending)
        assertEquals(1, repo.pendientes())

        internet = true
        repo.sincronizar()

        assertEquals(listOf(1001L to TicketUpdateRequest("En proceso", "ya vamos")), api.actualizadas)
        assertEquals("En proceso", cache.cachedTickets().first().status)
        assertFalse(cache.cachedTickets().first().pending)
    }

    @Test
    fun `un cambio sobre un ticket creado sin conexion usa el numero real despues del create`() = runBlocking {
        crearSinInternet()
        repo.update(-1, "Revisado", "ok")
        internet = true

        repo.sincronizar()

        assertEquals(1, api.creadas.size)
        assertEquals(listOf(2001L), api.actualizadas.map { it.first })
        assertEquals("Revisado", cache.cachedTickets().first().status)
    }

    @Test
    fun `borrar un ticket creado sin conexion lo olvida sin avisar al servidor`() = runBlocking {
        crearSinInternet()

        val r = repo.delete(-1)

        assertTrue(r is Resultado.Ok)
        assertTrue(cache.cachedTickets().isEmpty())
        assertEquals(0, repo.pendientes())
        assertTrue(api.borradas.isEmpty())
    }

    @Test
    fun `sin internet delete de un ticket del servidor se envia despues`() = runBlocking {
        api.servidor.add(t1)
        cache.saveCachedTickets(listOf(t1))
        internet = false

        repo.delete(1001)

        assertTrue(cache.cachedTickets().isEmpty())
        assertEquals(1, repo.pendientes())
        assertTrue(api.borradas.isEmpty())

        internet = true
        repo.sincronizar()

        assertEquals(listOf(1001L), api.borradas)
        assertEquals(0, repo.pendientes())
    }

    @Test
    fun `si el servidor rechaza una reserva hecha sin conexion se avisa y se quita`() = runBlocking {
        crearSinInternet()
        internet = true
        api.codigoDeError = 409
        api.mensajeDeError = "Ese espacio ya está reservado para esa fecha y módulo horario."

        val sync = repo.sincronizar()

        assertEquals(1, sync.rechazados.size)
        assertTrue(sync.rechazados.first().contains("Ese espacio ya está reservado"))
        assertTrue(cache.cachedTickets().isEmpty())
        assertEquals(0, repo.pendientes())
        assertEquals(1, repo.tomarRechazos().size)
        assertTrue(repo.tomarRechazos().isEmpty())
    }

    @Test
    fun `un error 503 del servidor se trata como falta de conexion`() = runBlocking {
        cache.saveCachedTickets(listOf(t1))
        api.codigoDeError = 503

        val r = repo.list(null)

        assertEquals(Resultado.Ok(listOf(t1)), r)
        assertTrue(repo.modoLocal)
    }

    @Test
    fun `si se corta la conexion a mitad de la sincronizacion lo que falta queda en la cola`() = runBlocking {
        crearSinInternet(request(modulo = 1))
        runBlocking { repo.create(request(modulo = 2)) }
        internet = true
        api.maximoDeCreates = 1

        val sync = repo.sincronizar()

        assertEquals(1, sync.enviados)
        assertEquals(1, sync.faltan)
        assertEquals(1, repo.pendientes())
        assertEquals(1, cache.cachedTickets().count { it.id < 0 })
        assertEquals(1, cache.cachedTickets().count { it.id > 0 })
    }

    @Test
    fun `un error 400 al crear con internet se muestra y no se guarda en el telefono`() = runBlocking {
        api.codigoDeError = 400
        api.mensajeDeError = "La fecha de reserva no puede ser anterior a hoy."

        val r = repo.create(request())

        assertEquals(Resultado.Error("La fecha de reserva no puede ser anterior a hoy."), r)
        assertEquals(0, repo.pendientes())
        assertTrue(cache.cachedTickets().isEmpty())
    }
}
