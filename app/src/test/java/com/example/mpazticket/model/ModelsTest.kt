package com.example.mpazticket.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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

    // ---------- reserva: espacio, sala, fecha y modulo ----------

    private val hoy = LocalDate.of(2026, 12, 14) // lunes

    @Test
    fun `una reserva completa y valida no tiene errores`() {
        val e = validarReserva("Sala de clases", 12, "2026-12-15", 3, hoy)
        assertFalse(e.hayErrores)
    }

    @Test
    fun `sin fecha pide elegirla en el calendario`() {
        assertEquals("Elige la fecha de la reserva en el calendario", validarReserva("Biblioteca", null, "", 1, hoy).fecha)
    }

    @Test
    fun `no se puede reservar en una fecha pasada`() {
        assertEquals("La fecha no puede ser anterior a hoy", validarReserva("Biblioteca", null, "2026-12-11", 1, hoy).fecha)
    }

    @Test
    fun `hoy si se puede reservar`() {
        assertEquals(null, validarReserva("Biblioteca", null, "2026-12-14", 1, hoy).fecha)
    }

    @Test
    fun `no se puede reservar sabado ni domingo`() {
        assertEquals("Solo se puede reservar de lunes a viernes", validarReserva("Biblioteca", null, "2026-12-19", 1, hoy).fecha)
        assertEquals("Solo se puede reservar de lunes a viernes", validarReserva("Biblioteca", null, "2026-12-20", 1, hoy).fecha)
    }

    @Test
    fun `una fecha con formato incorrecto se rechaza`() {
        assertEquals("La fecha no es válida", validarReserva("Biblioteca", null, "15/12/2026", 1, hoy).fecha)
    }

    @Test
    fun `las salas de clases y laboratorios exigen numero de sala entre 1 y 50`() {
        assertEquals("Elige el número de sala (del 1 al 50)", validarReserva("Sala de clases", null, "2026-12-15", 1, hoy).sala)
        assertEquals("Elige el número de sala (del 1 al 50)", validarReserva("Laboratorio de computación", 51, "2026-12-15", 1, hoy).sala)
        assertEquals("Elige el número de sala (del 1 al 50)", validarReserva("Sala de clases", 0, "2026-12-15", 1, hoy).sala)
        assertEquals(null, validarReserva("Sala de clases", 1, "2026-12-15", 1, hoy).sala)
        assertEquals(null, validarReserva("Laboratorio de computación", 50, "2026-12-15", 1, hoy).sala)
    }

    @Test
    fun `los demas espacios no piden numero de sala`() {
        assertEquals(null, validarReserva("Gimnasio", null, "2026-12-15", 1, hoy).sala)
    }

    @Test
    fun `el modulo horario debe existir`() {
        assertEquals("Elige un módulo horario", validarReserva("Gimnasio", null, "2026-12-15", null, hoy).modulo)
        assertEquals("Elige un módulo horario", validarReserva("Gimnasio", null, "2026-12-15", 9, hoy).modulo)
        assertEquals(null, validarReserva("Gimnasio", null, "2026-12-15", 8, hoy).modulo)
    }

    @Test
    fun `hay 8 modulos y el tercero parte a las 9 45`() {
        assertEquals(8, modulos.size)
        assertEquals("Módulo 3 · 09:45–10:30", moduloPorNumero(3)?.etiqueta)
    }

    @Test
    fun `descripcionLugar arma el texto con sala y detalle`() {
        assertEquals("Sala de clases N° 12", descripcionLugar("Sala de clases", 12))
        assertEquals("Sala de clases N° 12 (segundo piso)", descripcionLugar("Sala de clases", 12, " segundo piso "))
        assertEquals("Biblioteca", descripcionLugar("Biblioteca", 12))
    }

    @Test
    fun `hayConflicto detecta el mismo espacio sala fecha y modulo`() {
        val reserva = Ticket(1, "ana@escuela.cl", "Ana", "Mobiliario", "Sala de clases N° 12", "Silla", "Media", "Pendiente",
            space = "Sala de clases", room = 12, reservationDate = "2026-12-15", moduleNumber = 3)
        assertTrue(hayConflicto(listOf(reserva), "Sala de clases", 12, "2026-12-15", 3))
        assertFalse(hayConflicto(listOf(reserva), "Sala de clases", 13, "2026-12-15", 3))
        assertFalse(hayConflicto(listOf(reserva), "Sala de clases", 12, "2026-12-15", 4))
        assertFalse(hayConflicto(listOf(reserva), "Sala de clases", 12, "2026-12-16", 3))
    }

    @Test
    fun `una reserva cerrada libera el espacio`() {
        val cerrada = Ticket(1, "ana@escuela.cl", "Ana", "Mobiliario", "Sala", "Silla", "Media", "Cerrado",
            space = "Sala de clases", room = 12, reservationDate = "2026-12-15", moduleNumber = 3)
        assertFalse(hayConflicto(listOf(cerrada), "Sala de clases", 12, "2026-12-15", 3))
    }

    @Test
    fun `formatearFecha escribe el dia en español`() {
        assertEquals("Lunes 14 de diciembre de 2026", formatearFecha("2026-12-14"))
        assertEquals("Sin fecha", formatearFecha(null))
        assertEquals("Sin fecha", formatearFecha("basura"))
    }

    @Test
    fun `los milisegundos del calendario se convierten a fecha y vuelven`() {
        val fecha = LocalDate.of(2026, 12, 15)
        assertEquals(fecha, millisUtcAFecha(fechaAMillisUtc(fecha)))
    }

    @Test
    fun `el calendario solo deja elegir desde hoy y de lunes a viernes`() {
        assertTrue(esFechaReservable(LocalDate.of(2026, 12, 14), hoy))
        assertTrue(esFechaReservable(LocalDate.of(2026, 12, 18), hoy))
        assertFalse(esFechaReservable(LocalDate.of(2026, 12, 13), hoy))
        assertFalse(esFechaReservable(LocalDate.of(2026, 12, 19), hoy))
    }

    @Test
    fun `un ticket creado sin conexion se muestra como nuevo y va primero en la lista`() {
        val local = Ticket(-5, "ana@escuela.cl", "Ana", "Mobiliario", "Sala", "Silla nueva rota", "Media", "Pendiente", pending = true)
        assertEquals("MP-nuevo", ticketNumber(local.id))
        assertEquals(-5L, filterTickets(todos + local, "", "Todos").first().id)
    }

    @Test
    fun `textoReserva junta fecha y modulo`() {
        val t = t1.copy(reservationDate = "2026-12-15", moduleNumber = 3)
        assertEquals("Martes 15 de diciembre de 2026 · Módulo 3 · 09:45–10:30", textoReserva(t))
        assertEquals(null, textoReserva(t1))
    }
}
