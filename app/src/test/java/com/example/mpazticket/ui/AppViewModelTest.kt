package com.example.mpazticket.ui

import com.example.mpazticket.data.LocalStore
import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.repository.AuthRepository
import com.example.mpazticket.data.repository.ClimaRepository
import com.example.mpazticket.data.repository.MENSAJE_SIN_CONEXION
import com.example.mpazticket.data.repository.Resultado
import com.example.mpazticket.data.repository.TicketRepository
import com.example.mpazticket.model.Clima
import com.example.mpazticket.model.Document
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.User
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// PRUEBAS DEL VIEWMODEL
// MOCKK simula los 3 repositorios y el almacenamiento local, asi no se necesita internet ni telefono.
// setMain reemplaza el hilo principal de Android por uno de prueba (las corrutinas corren al tiro).
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private val auth = mockk<AuthRepository>()
    private val ticketRepo = mockk<TicketRepository>()
    private val climaRepo = mockk<ClimaRepository>()
    private val store = mockk<LocalStore>(relaxed = true)

    private val ana = User("ana@escuela.cl", "Ana", "Funcionario")
    private val ti = User("ti@escuela.cl", "Tomas", "Encargado TI")
    private val t1 = Ticket(1001, "ana@escuela.cl", "Ana", "Mobiliario", "Sala 3", "Silla rota en la sala", "Media")
    private val t2 = Ticket(1002, "luis@escuela.cl", "Luis", "Tecnología", "Biblioteca", "Proyector no enciende", "Alta")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { store.session() } returns null
        every { store.documents() } returns emptyList()
        every { store.cachedClima() } returns null
        // el repositorio es un mock estricto: hay que decirle que responde en modo normal (con internet)
        every { ticketRepo.modoLocal } returns false
        every { ticketRepo.pendientes() } returns 0
        every { ticketRepo.tomarRechazos() } returns emptyList()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(sessionUser: User? = null): AppViewModel {
        every { store.session() } returns sessionUser
        return AppViewModel(auth, ticketRepo, climaRepo, store)
    }

    // ---------- sesion ----------

    @Test
    fun `al iniciar lee la sesion guardada`() {
        val vm = viewModel(ana)
        assertEquals(ana, vm.currentUser)
    }

    @Test
    fun `login correcto guarda la sesion`() {
        coEvery { auth.login("ana@escuela.cl", "123456") } returns Resultado.Ok(ana)
        val vm = viewModel()
        var resultado: String? = "sin respuesta"

        vm.login("ana@escuela.cl", "123456") { resultado = it }

        assertNull(resultado)
        assertEquals(ana, vm.currentUser)
        assertFalse(vm.loading)
        verify { store.saveSession(ana) }
    }

    @Test
    fun `login incorrecto devuelve el error y no guarda sesion`() {
        coEvery { auth.login(any(), any()) } returns Resultado.Error("Correo o contraseña incorrectos.")
        val vm = viewModel()
        var resultado: String? = null

        vm.login("ana@escuela.cl", "mala") { resultado = it }

        assertEquals("Correo o contraseña incorrectos.", resultado)
        assertNull(vm.currentUser)
        verify(exactly = 0) { store.saveSession(any()) }
    }

    @Test
    fun `registro correcto deja la sesion iniciada`() {
        coEvery { auth.register("Ana", "ana@escuela.cl", "Funcionario", "123456") } returns Resultado.Ok(ana)
        val vm = viewModel()
        var resultado: String? = "sin respuesta"

        vm.register("Ana", "ana@escuela.cl", "Funcionario", "123456") { resultado = it }

        assertNull(resultado)
        assertEquals(ana, vm.currentUser)
        verify { store.saveSession(ana) }
    }

    @Test
    fun `registro con correo repetido muestra el error`() {
        coEvery { auth.register(any(), any(), any(), any()) } returns Resultado.Error("Ese correo ya está registrado.")
        val vm = viewModel()
        var resultado: String? = null

        vm.register("Ana", "ana@escuela.cl", "Funcionario", "123456") { resultado = it }

        assertEquals("Ese correo ya está registrado.", resultado)
        assertNull(vm.currentUser)
    }

    @Test
    fun `logout borra la sesion y los tickets`() {
        coEvery { ticketRepo.list("ana@escuela.cl") } returns Resultado.Ok(listOf(t1))
        val vm = viewModel(ana)
        vm.loadTickets()

        vm.logout()

        assertNull(vm.currentUser)
        assertTrue(vm.tickets.isEmpty())
        verify { store.saveSession(null) }
    }

    @Test
    fun `updateProfile actualiza al usuario`() {
        val actualizado = ana.copy(name = "Ana P")
        coEvery { auth.updateProfile("ana@escuela.cl", "Ana P", "") } returns Resultado.Ok(actualizado)
        val vm = viewModel(ana)
        var resultado: String? = "sin respuesta"

        vm.updateProfile("Ana P", "") { resultado = it }

        assertNull(resultado)
        assertEquals(actualizado, vm.currentUser)
        verify { store.saveSession(actualizado) }
    }

    @Test
    fun `updateProfile sin sesion devuelve error`() {
        val vm = viewModel()
        var resultado: String? = null

        vm.updateProfile("Ana", "") { resultado = it }

        assertEquals("No hay sesión activa.", resultado)
    }

    // ---------- tickets ----------

    @Test
    fun `el funcionario pide solo sus tickets`() {
        coEvery { ticketRepo.list("ana@escuela.cl") } returns Resultado.Ok(listOf(t1))
        val vm = viewModel(ana)

        vm.loadTickets()

        assertEquals(listOf(t1), vm.tickets)
        coVerify { ticketRepo.list("ana@escuela.cl") }
    }

    @Test
    fun `el personal pide todos los tickets`() {
        coEvery { ticketRepo.list(null) } returns Resultado.Ok(listOf(t1, t2))
        val vm = viewModel(ti)

        vm.loadTickets()

        assertEquals(listOf(t1, t2), vm.tickets)
        coVerify { ticketRepo.list(null) }
    }

    @Test
    fun `si falla la carga avisa el error y mantiene la lista`() {
        coEvery { ticketRepo.list(any()) } returns Resultado.Error("No hay conexión con el servidor.")
        val vm = viewModel(ana)
        var resultado: String? = null

        vm.loadTickets { resultado = it }

        assertEquals("No hay conexión con el servidor.", resultado)
        assertTrue(vm.tickets.isEmpty())
    }

    @Test
    fun `createTicket envia los datos del usuario y agrega el ticket al inicio`() {
        val enviado = slot<NewTicketRequest>()
        coEvery { ticketRepo.list(any()) } returns Resultado.Ok(listOf(t1))
        coEvery { ticketRepo.create(capture(enviado)) } returns Resultado.Ok(t2.copy(id = 1005))
        val vm = viewModel(ana)
        vm.loadTickets()
        var creado: Ticket? = null
        var error: String? = "sin respuesta"

        vm.createTicket(
            "Tecnología", "  Biblioteca ", " Proyector no enciende ", "Alta",
            "Biblioteca", 7, "2026-12-15", 3, "", "", ""
        ) { t, e ->
            creado = t
            error = e
        }

        assertNull(error)
        assertEquals(1005L, creado?.id)
        assertEquals(1005L, vm.tickets.first().id)
        assertEquals(2, vm.tickets.size)
        assertEquals("ana@escuela.cl", enviado.captured.owner)
        assertEquals("Ana", enviado.captured.ownerName)
        assertEquals("Biblioteca", enviado.captured.location)
        assertEquals("Proyector no enciende", enviado.captured.description)
        // la reserva viaja completa; la biblioteca no usa sala numerada, asi que la sala se envia vacia
        assertEquals("Biblioteca", enviado.captured.space)
        assertNull(enviado.captured.room)
        assertEquals("2026-12-15", enviado.captured.reservationDate)
        assertEquals(3, enviado.captured.moduleNumber)
    }

    @Test
    fun `createTicket en una sala de clases envia el numero de sala`() {
        val enviado = slot<NewTicketRequest>()
        coEvery { ticketRepo.create(capture(enviado)) } returns Resultado.Ok(t1)
        val vm = viewModel(ana)

        vm.createTicket(
            "Mobiliario", "Sala de clases N° 12", "Silla rota en la sala", "Media",
            "Sala de clases", 12, "2026-12-15", 2, "", "", ""
        ) { _, _ -> }

        assertEquals(12, enviado.captured.room)
    }

    @Test
    fun `createTicket sin internet muestra el ticket pendiente y activa el aviso de conexion`() {
        val local = t1.copy(id = -1, pending = true)
        coEvery { ticketRepo.create(any()) } returns Resultado.Ok(local)
        every { ticketRepo.modoLocal } returns true
        every { ticketRepo.pendientes() } returns 1
        val vm = viewModel(ana)
        var creado: Ticket? = null

        vm.createTicket("Mobiliario", "Sala", "Silla rota en la sala", "Media", "Biblioteca", null, "2026-12-15", 1, "", "", "") { t, _ ->
            creado = t
        }

        assertTrue(creado?.pending == true)
        assertEquals(listOf(local), vm.tickets)
        assertTrue(vm.sinConexion)
        assertEquals(1, vm.pendientes)
    }

    @Test
    fun `createTicket sin sesion devuelve error`() {
        val vm = viewModel()
        var error: String? = null

        vm.createTicket("Mobiliario", "Sala", "Silla rota en la sala", "Media", "Biblioteca", null, "2026-12-15", 1, "", "", "") { _, e -> error = e }

        assertEquals("No hay sesión activa.", error)
    }

    @Test
    fun `createTicket con error del servidor no agrega nada`() {
        coEvery { ticketRepo.create(any()) } returns Resultado.Error("La categoría no es válida.")
        val vm = viewModel(ana)
        var error: String? = null

        vm.createTicket("Otra", "Sala", "Silla rota en la sala", "Media", "Biblioteca", null, "2026-12-15", 1, "", "", "") { _, e -> error = e }

        assertEquals("La categoría no es válida.", error)
        assertTrue(vm.tickets.isEmpty())
    }

    @Test
    fun `updateTicket reemplaza el ticket en la lista`() {
        val actualizado = t2.copy(status = "En proceso", comment = "Ya vamos")
        coEvery { ticketRepo.list(null) } returns Resultado.Ok(listOf(t1, t2))
        coEvery { ticketRepo.update(1002, "En proceso", "Ya vamos") } returns Resultado.Ok(actualizado)
        val vm = viewModel(ti)
        vm.loadTickets()
        var error: String? = "sin respuesta"

        vm.updateTicket(1002, "En proceso", "Ya vamos") { error = it }

        assertNull(error)
        assertEquals(actualizado, vm.tickets.first { it.id == 1002L })
        assertEquals(t1, vm.tickets.first { it.id == 1001L })
    }

    @Test
    fun `deleteTicket quita el ticket de la lista`() {
        coEvery { ticketRepo.list(null) } returns Resultado.Ok(listOf(t1, t2))
        coEvery { ticketRepo.delete(1001) } returns Resultado.Ok(Unit)
        val vm = viewModel(ti)
        vm.loadTickets()
        var error: String? = "sin respuesta"

        vm.deleteTicket(1001) { error = it }

        assertNull(error)
        assertEquals(listOf(t2), vm.tickets)
    }

    @Test
    fun `deleteTicket con error mantiene el ticket`() {
        coEvery { ticketRepo.list(null) } returns Resultado.Ok(listOf(t1))
        coEvery { ticketRepo.delete(1001) } returns Resultado.Error("El ticket no existe.")
        val vm = viewModel(ti)
        vm.loadTickets()
        var error: String? = null

        vm.deleteTicket(1001) { error = it }

        assertEquals("El ticket no existe.", error)
        assertEquals(listOf(t1), vm.tickets)
    }

    // ---------- clima ----------

    @Test
    fun `loadClima guarda el clima cuando la API responde`() {
        val clima = Clima(18.0, 0.0, "Despejado", "Buen día para revisar el exterior de la escuela.")
        coEvery { climaRepo.actual() } returns Resultado.Ok(clima)
        val vm = viewModel(ana)

        vm.loadClima()

        assertEquals(clima, vm.clima)
    }

    @Test
    fun `loadClima deja el clima vacio si la API falla`() {
        coEvery { climaRepo.actual() } returns Resultado.Error("sin conexión")
        val vm = viewModel(ana)

        vm.loadClima()

        assertNull(vm.clima)
    }

    @Test
    fun `loadClima guarda el dato en el telefono cuando la API responde`() {
        val clima = Clima(18.0, 0.0, "Despejado", "Buen día para revisar el exterior de la escuela.")
        coEvery { climaRepo.actual() } returns Resultado.Ok(clima)
        val vm = viewModel(ana)

        vm.loadClima()

        verify { store.saveClima(clima) }
        assertFalse(vm.climaGuardado)
    }

    @Test
    fun `sin internet loadClima muestra el ultimo clima guardado`() {
        val guardado = Clima(15.0, 0.0, "Despejado", "Buen día para revisar el exterior de la escuela.")
        coEvery { climaRepo.actual() } returns Resultado.Error(MENSAJE_SIN_CONEXION)
        every { store.cachedClima() } returns guardado
        val vm = viewModel(ana)

        vm.loadClima()

        assertEquals(guardado, vm.clima)
        assertTrue(vm.climaGuardado)
    }

    // ---------- modo sin conexion ----------

    @Test
    fun `sin internet el login funciona si el usuario ya habia entrado en este telefono`() {
        coEvery { auth.login(any(), any()) } returns Resultado.Error(MENSAJE_SIN_CONEXION)
        every { store.verifyOfflineCredential("ana@escuela.cl", "123456") } returns ana
        val vm = viewModel()
        var resultado: String? = "sin respuesta"

        vm.login("ana@escuela.cl", "123456") { resultado = it }

        assertNull(resultado)
        assertEquals(ana, vm.currentUser)
        verify { store.saveSession(ana) }
    }

    @Test
    fun `sin internet el login falla con un mensaje claro si nunca habia entrado`() {
        coEvery { auth.login(any(), any()) } returns Resultado.Error(MENSAJE_SIN_CONEXION)
        every { store.verifyOfflineCredential(any(), any()) } returns null
        val vm = viewModel()
        var resultado: String? = null

        vm.login("ana@escuela.cl", "123456") { resultado = it }

        assertTrue(resultado!!.startsWith("Sin conexión"))
        assertNull(vm.currentUser)
    }

    @Test
    fun `un login correcto en linea guarda el acceso para usar sin internet`() {
        coEvery { auth.login("ana@escuela.cl", "123456") } returns Resultado.Ok(ana)
        val vm = viewModel()

        vm.login("ana@escuela.cl", "123456") { }

        verify { store.saveOfflineCredential(ana, "123456") }
    }

    @Test
    fun `sin internet el registro explica que se necesita conexion la primera vez`() {
        coEvery { auth.register(any(), any(), any(), any()) } returns Resultado.Error(MENSAJE_SIN_CONEXION)
        val vm = viewModel()
        var resultado: String? = null

        vm.register("Ana", "ana@escuela.cl", "Funcionario", "123456") { resultado = it }

        assertTrue(resultado!!.contains("necesitas internet"))
        assertNull(vm.currentUser)
    }

    @Test
    fun `sin internet loadTickets muestra los datos locales y avisa que no hay conexion`() {
        coEvery { ticketRepo.list("ana@escuela.cl") } returns Resultado.Ok(listOf(t1))
        every { ticketRepo.modoLocal } returns true
        every { ticketRepo.pendientes() } returns 2
        val vm = viewModel(ana)
        var error: String? = "sin respuesta"

        vm.loadTickets { error = it }

        assertNull(error) // sin internet NO es un error: la app sigue funcionando
        assertEquals(listOf(t1), vm.tickets)
        assertTrue(vm.sinConexion)
        assertEquals(2, vm.pendientes)
    }

    @Test
    fun `al volver internet se actualizan los tickets y se quita el aviso`() {
        coEvery { ticketRepo.list("ana@escuela.cl") } returns Resultado.Ok(listOf(t1))
        coEvery { climaRepo.actual() } returns Resultado.Error(MENSAJE_SIN_CONEXION)
        val vm = viewModel(ana)

        vm.onNetworkChange(false)
        assertTrue(vm.sinConexion)

        vm.onNetworkChange(true)

        assertFalse(vm.sinConexion)
        assertEquals(listOf(t1), vm.tickets)
        coVerify { ticketRepo.list("ana@escuela.cl") }
    }

    @Test
    fun `un cambio rechazado por el servidor al sincronizar se muestra como aviso`() {
        coEvery { ticketRepo.list(any()) } returns Resultado.Ok(listOf(t1))
        every { ticketRepo.tomarRechazos() } returns listOf("La reserva hecha sin conexión no se pudo enviar: ya reservado")
        val vm = viewModel(ana)

        vm.loadTickets()

        assertTrue(vm.aviso!!.contains("ya reservado"))
        vm.avisoMostrado()
        assertNull(vm.aviso)
    }

    // ---------- documentos (almacenamiento local) ----------

    @Test
    fun `addDocument guarda el archivo a nombre del usuario`() {
        val vm = viewModel(ana)

        vm.addDocument(Document(1, "", "informe.pdf", "application/pdf", "content://informe"))

        assertEquals(1, vm.documents.size)
        assertEquals("ana@escuela.cl", vm.documents.first().owner)
        verify { store.saveDocuments(vm.documents) }
    }

    @Test
    fun `addDocument sin sesion no guarda nada`() {
        val vm = viewModel()

        vm.addDocument(Document(1, "", "informe.pdf", "application/pdf", "content://informe"))

        assertTrue(vm.documents.isEmpty())
    }

    @Test
    fun `removeDocument elimina el archivo`() {
        val vm = viewModel(ana)
        vm.addDocument(Document(1, "", "informe.pdf", "application/pdf", "content://informe"))

        vm.removeDocument(1)

        assertTrue(vm.documents.isEmpty())
    }
}
