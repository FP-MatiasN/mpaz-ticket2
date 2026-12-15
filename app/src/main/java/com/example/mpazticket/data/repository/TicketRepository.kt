package com.example.mpazticket.data.repository

import com.example.mpazticket.data.PendingOp
import com.example.mpazticket.data.TicketCache
import com.example.mpazticket.data.remote.NewTicketRequest
import com.example.mpazticket.data.remote.TicketUpdateRequest
import com.example.mpazticket.data.remote.TicketsApi
import com.example.mpazticket.model.Ticket
import com.example.mpazticket.model.hayConflicto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response

// resultado de enviar al servidor los cambios hechos sin conexion
data class ResultadoSync(
    val enviados: Int = 0,
    val rechazados: List<String> = emptyList(),
    val faltan: Int = 0
)

// REPOSITORY de tickets: el CRUD contra el microservicio + MODO SIN CONEXION.
//  - con internet: llama al microservicio (Neon) y guarda una copia en el telefono (cache)
//  - sin internet: usa la copia del telefono y deja los cambios en una cola; cuando vuelve la
//    conexion la cola se envia sola (sincronizar)
// hayInternet y nuevoIdLocal se pueden reemplazar en las pruebas unitarias.
class TicketRepository(
    private val api: TicketsApi,
    private val cache: TicketCache,
    private val hayInternet: () -> Boolean = { true },
    private val nuevoIdLocal: () -> Long = { -System.currentTimeMillis() }
) {

    // true si la ultima operacion se resolvio con los datos del telefono (sin hablar con el servidor)
    var modoLocal: Boolean = false
        private set

    // evita que dos operaciones modifiquen la cola y la copia local al mismo tiempo
    private val candado = Mutex()
    private val rechazosPendientes = mutableListOf<String>()

    // cuantos cambios hechos sin conexion faltan por enviar
    fun pendientes(): Int = cache.pendingOps().size

    // entrega (y borra) los avisos de cambios que el servidor rechazo al sincronizar
    fun tomarRechazos(): List<String> {
        val copia = rechazosPendientes.toList()
        rechazosPendientes.clear()
        return copia
    }

    // llama al servidor solo si hay internet; si no, responde de inmediato "sin conexion"
    private suspend fun <T> conRed(block: suspend () -> Response<T>): Resultado<T> =
        if (hayInternet()) llamar(block) else Resultado.Error(MENSAJE_SIN_CONEXION)

    // ---------- READ ----------

    // owner = null trae todos los tickets (personal); con correo trae solo los de ese usuario.
    // sin conexion devuelve lo ultimo que se guardo en el telefono.
    suspend fun list(owner: String?): Resultado<List<Ticket>> = candado.withLock {
        sincronizarInterno()
        when (val r = conRed { api.list(owner) }) {
            is Resultado.Ok -> {
                modoLocal = false
                val guardados = cache.cachedTickets()
                val locales = guardados.filter { it.id < 0 }
                val ajenos = if (owner == null) emptyList() else guardados.filter { it.id > 0 && it.owner != owner }
                val delServidor = aplicarPendientes(r.dato, cache.pendingOps())
                cache.saveCachedTickets(locales + ajenos + delServidor)
                Resultado.Ok(locales.filter { owner == null || it.owner == owner } + delServidor)
            }
            is Resultado.Error -> if (r.esDeRed()) {
                modoLocal = true
                Resultado.Ok(cache.cachedTickets().filter { owner == null || it.owner == owner })
            } else {
                r
            }
        }
    }

    // si quedan cambios en la cola, se muestran encima de lo que dice el servidor
    private fun aplicarPendientes(lista: List<Ticket>, ops: List<PendingOp>): List<Ticket> {
        var resultado = lista
        ops.forEach { op ->
            resultado = when (op.type) {
                PendingOp.UPDATE -> resultado.map {
                    if (it.id == op.ticketId) it.copy(status = op.status, comment = op.comment, pending = true) else it
                }
                PendingOp.DELETE -> resultado.filterNot { it.id == op.ticketId }
                else -> resultado
            }
        }
        return resultado
    }

    // ---------- CREATE ----------

    suspend fun create(request: NewTicketRequest): Resultado<Ticket> = candado.withLock {
        when (val r = conRed { api.create(request) }) {
            is Resultado.Ok -> {
                modoLocal = false
                cache.saveCachedTickets(listOf(r.dato) + cache.cachedTickets())
                r
            }
            is Resultado.Error -> if (r.esDeRed()) crearLocal(request) else r
        }
    }

    // sin conexion: el ticket queda en el telefono con un id temporal y espera en la cola
    private fun crearLocal(request: NewTicketRequest): Resultado<Ticket> {
        val guardados = cache.cachedTickets()
        if (hayConflicto(guardados, request.space, request.room, request.reservationDate, request.moduleNumber)) {
            return Resultado.Error(
                "Ese espacio ya aparece reservado para esa fecha y módulo (según los datos guardados en tu teléfono)."
            )
        }
        modoLocal = true
        val local = Ticket(
            id = nuevoIdLocal(),
            owner = request.owner.trim().lowercase(),
            ownerName = request.ownerName.trim(),
            category = request.category,
            location = request.location.trim(),
            description = request.description.trim(),
            priority = request.priority,
            status = "Pendiente",
            comment = "",
            attachmentName = request.attachmentName,
            attachmentUri = request.attachmentUri,
            attachmentType = request.attachmentType,
            space = request.space,
            room = request.room,
            reservationDate = request.reservationDate,
            moduleNumber = request.moduleNumber,
            pending = true
        )
        cache.saveCachedTickets(listOf(local) + guardados)
        cache.savePendingOps(cache.pendingOps() + PendingOp(PendingOp.CREATE, local.id, request = request))
        return Resultado.Ok(local)
    }

    // ---------- UPDATE ----------

    // cambia el estado y el comentario de seguimiento
    suspend fun update(id: Long, status: String, comment: String): Resultado<Ticket> = candado.withLock {
        val limpio = comment.trim()
        // un ticket con id negativo aun no existe en el servidor: el cambio solo se guarda en el telefono
        if (id < 0 || !hayInternet()) return@withLock actualizarLocal(id, status, limpio)
        when (val r = conRed { api.update(id, TicketUpdateRequest(status, limpio)) }) {
            is Resultado.Ok -> {
                modoLocal = false
                cache.saveCachedTickets(cache.cachedTickets().map { if (it.id == id) r.dato else it })
                r
            }
            is Resultado.Error -> if (r.esDeRed()) actualizarLocal(id, status, limpio) else r
        }
    }

    private fun actualizarLocal(id: Long, status: String, comment: String): Resultado<Ticket> {
        val guardados = cache.cachedTickets()
        val actual = guardados.firstOrNull { it.id == id }
            ?: return Resultado.Error("Ese ticket no está guardado en este teléfono.")
        modoLocal = true
        val nuevo = actual.copy(status = status, comment = comment, pending = true)
        cache.saveCachedTickets(guardados.map { if (it.id == id) nuevo else it })
        // si ya habia un cambio pendiente del mismo ticket, queda solo el mas nuevo
        val ops = cache.pendingOps().filterNot { it.type == PendingOp.UPDATE && it.ticketId == id }
        cache.savePendingOps(ops + PendingOp(PendingOp.UPDATE, id, status = status, comment = comment))
        return Resultado.Ok(nuevo)
    }

    // ---------- DELETE ----------

    suspend fun delete(id: Long): Resultado<Unit> = candado.withLock {
        // si el ticket se creo sin conexion y nunca llego al servidor, basta con olvidarlo
        if (id < 0) return@withLock borrarLocalNuevo(id)
        if (!hayInternet()) return@withLock borrarYEncolar(id)
        when (val r = conRed { api.delete(id) }) {
            is Resultado.Ok -> {
                modoLocal = false
                cache.saveCachedTickets(cache.cachedTickets().filterNot { it.id == id })
                r
            }
            is Resultado.Error -> if (r.esDeRed()) borrarYEncolar(id) else r
        }
    }

    private fun borrarLocalNuevo(id: Long): Resultado<Unit> {
        cache.saveCachedTickets(cache.cachedTickets().filterNot { it.id == id })
        cache.savePendingOps(cache.pendingOps().filterNot { it.ticketId == id })
        return Resultado.Ok(Unit)
    }

    private fun borrarYEncolar(id: Long): Resultado<Unit> {
        modoLocal = true
        cache.saveCachedTickets(cache.cachedTickets().filterNot { it.id == id })
        val ops = cache.pendingOps().filterNot { it.type == PendingOp.UPDATE && it.ticketId == id }
        cache.savePendingOps(ops + PendingOp(PendingOp.DELETE, id))
        return Resultado.Ok(Unit)
    }

    // ---------- SINCRONIZACION ----------

    // envia al microservicio, en orden, todo lo que se hizo sin conexion
    suspend fun sincronizar(): ResultadoSync = candado.withLock { sincronizarInterno() }

    private suspend fun sincronizarInterno(): ResultadoSync {
        val ops = cache.pendingOps()
        if (ops.isEmpty()) return ResultadoSync()
        if (!hayInternet()) return ResultadoSync(faltan = ops.size)

        var tickets = cache.cachedTickets()
        val restantes = mutableListOf<PendingOp>()
        val rechazados = mutableListOf<String>()
        val idsReales = mutableMapOf<Long, Long>() // id temporal -> numero real que asigno el servidor
        var enviados = 0
        var cortado = false // true cuando se cae la conexion: lo que falta queda para despues

        for (op in ops) {
            if (cortado) {
                restantes.add(op)
                continue
            }
            val idReal = idsReales[op.ticketId] ?: op.ticketId
            when (op.type) {
                PendingOp.CREATE -> {
                    val request = op.request ?: continue
                    when (val r = conRed { api.create(request) }) {
                        is Resultado.Ok -> {
                            idsReales[op.ticketId] = r.dato.id
                            tickets = tickets.map { if (it.id == op.ticketId) r.dato else it }
                            enviados++
                        }
                        is Resultado.Error -> if (r.esDeRed()) {
                            cortado = true
                            restantes.add(op)
                        } else {
                            tickets = tickets.filterNot { it.id == op.ticketId }
                            rechazados.add("La reserva hecha sin conexión no se pudo enviar: ${r.mensaje}")
                        }
                    }
                }
                PendingOp.UPDATE -> {
                    if (idReal < 0) continue // su ticket fue rechazado, no hay nada que actualizar
                    when (val r = conRed { api.update(idReal, TicketUpdateRequest(op.status, op.comment)) }) {
                        is Resultado.Ok -> {
                            tickets = tickets.map { if (it.id == idReal) r.dato else it }
                            enviados++
                        }
                        is Resultado.Error -> if (r.esDeRed()) {
                            cortado = true
                            restantes.add(op)
                        } else {
                            tickets = tickets.map { if (it.id == idReal) it.copy(pending = false) else it }
                            rechazados.add("No se pudo actualizar MP-$idReal: ${r.mensaje}")
                        }
                    }
                }
                PendingOp.DELETE -> {
                    if (idReal < 0) continue
                    when (val r = conRed { api.delete(idReal) }) {
                        is Resultado.Ok -> enviados++
                        is Resultado.Error -> if (r.esDeRed()) {
                            cortado = true
                            restantes.add(op)
                        } else if (r.mensaje != "El ticket no existe.") {
                            rechazados.add("No se pudo eliminar MP-$idReal: ${r.mensaje}")
                        }
                    }
                }
            }
        }
        cache.saveCachedTickets(tickets)
        cache.savePendingOps(restantes)
        rechazosPendientes.addAll(rechazados)
        return ResultadoSync(enviados, rechazados, restantes.size)
    }
}
