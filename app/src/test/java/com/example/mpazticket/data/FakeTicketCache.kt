package com.example.mpazticket.data

import com.example.mpazticket.model.Ticket

// version en memoria de la copia local del telefono, para probar el repositorio sin Android
class FakeTicketCache : TicketCache {
    private var tickets: List<Ticket> = emptyList()
    private var ops: List<PendingOp> = emptyList()

    override fun cachedTickets(): List<Ticket> = tickets
    override fun saveCachedTickets(tickets: List<Ticket>) {
        this.tickets = tickets
    }

    override fun pendingOps(): List<PendingOp> = ops
    override fun savePendingOps(ops: List<PendingOp>) {
        this.ops = ops
    }
}
