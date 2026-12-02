package com.example.mpazticket.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// prueba la logica pura del modelo: filtros, permisos y clima
class ModelsTest {

    private val ana = User("ana@escuela.cl", "Ana", "Funcionario")
    private val ti = User("ti@escuela.cl", "Tomas", "Encargado TI")

    private val t1 = Ticket(1001, "ana@escuela.cl", "Ana", "Mobiliario", "Sala 3", "Silla rota", "Media", "Pendiente")
    private val t2 = Ticket(1002, "ana@escuela.cl", "Ana", "Tecnología", "Biblioteca", "Proyector no enciende", "Alta", "En proceso")
    private val t3 = Ticket(1003, "luis@escuela.cl", "Luis", "Infraestructura", "Patio", "Gotera en el techo", "Alta", "Solucionado")
    private val todos = listOf(t1, t2, t3)

    @Test
    fun `ticketNumber agrega el prefijo MP`() {
        assertEquals("MP-1001", ticketNumber(1001))
    }

    @Test
    fun `solo el funcionario no es personal`() {
        assertFalse(isStaff("Funcionario"))
        assertTrue(isStaff("Encargado TI"))
        assertTrue(isStaff("Auxiliar"))
    }

    @Test
    fun `un ticket solucionado o cerrado ya no esta abierto`() {
        assertTrue(isOpen(t1))
        assertFalse(isOpen(t3))
        assertFalse(isOpen(t1.copy(status = "Cerrado")))
    }

    @Test
    fun `filterTickets sin filtros devuelve todo del mas nuevo al mas antiguo`() {
        assertEquals(listOf(1003L, 1002L, 1001L), filterTickets(todos, "", "Todos").map { it.id })
    }

    @Test
    fun `filterTickets filtra por estado`() {
        assertEquals(listOf(t2), filterTickets(todos, "", "En proceso"))
    }

    @Test
    fun `filterTickets busca por numero ubicacion y descripcion`() {
        assertEquals(listOf(t3), filterTickets(todos, "mp-1003", "Todos"))
        assertEquals(listOf(t2), filterTickets(todos, "BIBLIOTECA", "Todos"))
        assertEquals(listOf(t1), filterTickets(todos, "silla", "Todos"))
    }

    @Test
    fun `filterTickets combina buscador y estado`() {
        assertTrue(filterTickets(todos, "silla", "Solucionado").isEmpty())
    }

    @Test
    fun `el dueno puede borrar solo mientras esta pendiente`() {
        assertTrue(canDelete(t1, ana))
        assertFalse(canDelete(t2, ana))
    }

    @Test
    fun `un funcionario no puede borrar tickets de otros`() {
        assertFalse(canDelete(t3, ana))
    }

    @Test
    fun `el personal puede borrar cualquier ticket`() {
        assertTrue(canDelete(t3, ti))
    }

    @Test
    fun `describirClima traduce los codigos`() {
        assertEquals("Despejado", describirClima(0))
        assertEquals("Parcialmente nublado", describirClima(2))
        assertEquals("Niebla", describirClima(45))
        assertEquals("Llovizna", describirClima(53))
        assertEquals("Lluvia", describirClima(63))
        assertEquals("Nieve", describirClima(73))
        assertEquals("Chubascos", describirClima(81))
        assertEquals("Tormenta", describirClima(95))
        assertEquals("Sin datos", describirClima(-1))
    }

    @Test
    fun `consejoMantencion avisa de lluvia por precipitacion o por codigo`() {
        val lluvia = "Hay lluvia: revisa goteras y filtraciones."
        assertEquals(lluvia, consejoMantencion(0, 1.2))
        assertEquals(lluvia, consejoMantencion(63, 0.0))
        assertEquals("Buen día para revisar el exterior de la escuela.", consejoMantencion(0, 0.0))
    }
}
