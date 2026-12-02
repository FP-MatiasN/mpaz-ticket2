package cl.mpaz.tickets.controller;

import cl.mpaz.tickets.dto.NewTicketRequest;
import cl.mpaz.tickets.dto.TicketUpdateRequest;
import cl.mpaz.tickets.model.Ticket;
import cl.mpaz.tickets.service.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER: endpoints del CRUD de tickets (Retrofit: TicketsApi)
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    // GET /api/tickets  o  GET /api/tickets?owner=correo
    @GetMapping
    public List<Ticket> list(@RequestParam(required = false) String owner) {
        return service.list(owner);
    }

    // GET /api/tickets/1001
    @GetMapping("/{id}")
    public Ticket get(@PathVariable Long id) {
        return service.get(id);
    }

    // POST /api/tickets
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Ticket create(@Valid @RequestBody NewTicketRequest request) {
        return service.create(request);
    }

    // PUT /api/tickets/1001
    @PutMapping("/{id}")
    public Ticket update(@PathVariable Long id, @Valid @RequestBody TicketUpdateRequest request) {
        return service.update(id, request);
    }

    // DELETE /api/tickets/1001
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
