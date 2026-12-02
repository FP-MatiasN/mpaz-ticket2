package cl.mpaz.tickets.service;

import cl.mpaz.tickets.dto.NewTicketRequest;
import cl.mpaz.tickets.dto.TicketUpdateRequest;
import cl.mpaz.tickets.exception.ApiException;
import cl.mpaz.tickets.model.Ticket;
import cl.mpaz.tickets.repository.TicketRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE: logica del negocio de los tickets
@Service
public class TicketService {

    private static final List<String> CATEGORIES = List.of("Infraestructura", "Mobiliario", "Tecnología");
    private static final List<String> PRIORITIES = List.of("Baja", "Media", "Alta");
    private static final List<String> STATUSES =
            List.of("Pendiente", "Revisado", "Asignado", "En proceso", "Solucionado", "Cerrado");

    private final TicketRepository repository;

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    // READ: sin "owner" devuelve todos; con "owner" solo los de ese usuario
    public List<Ticket> list(String owner) {
        if (owner == null || owner.isBlank()) {
            return repository.findAllByOrderByIdDesc();
        }
        return repository.findByOwnerOrderByIdDesc(owner.trim().toLowerCase());
    }

    public Ticket get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El ticket no existe."));
    }

    // CREATE: todo ticket nuevo parte en estado "Pendiente"
    public Ticket create(NewTicketRequest request) {
        if (!CATEGORIES.contains(request.category())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La categoría no es válida.");
        }
        if (!PRIORITIES.contains(request.priority())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La prioridad no es válida.");
        }
        Ticket ticket = new Ticket();
        ticket.setOwner(request.owner().trim().toLowerCase());
        ticket.setOwnerName(request.ownerName().trim());
        ticket.setCategory(request.category());
        ticket.setLocation(request.location().trim());
        ticket.setDescription(request.description().trim());
        ticket.setPriority(request.priority());
        ticket.setStatus("Pendiente");
        ticket.setComment("");
        ticket.setAttachmentName(valueOrEmpty(request.attachmentName()));
        ticket.setAttachmentUri(valueOrEmpty(request.attachmentUri()));
        ticket.setAttachmentType(valueOrEmpty(request.attachmentType()));
        return repository.save(ticket);
    }

    // UPDATE: cambia el estado y el comentario
    public Ticket update(Long id, TicketUpdateRequest request) {
        if (!STATUSES.contains(request.status())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El estado no es válido.");
        }
        Ticket ticket = get(id);
        ticket.setStatus(request.status());
        ticket.setComment(valueOrEmpty(request.comment()).trim());
        return repository.save(ticket);
    }

    // DELETE
    public void delete(Long id) {
        Ticket ticket = get(id);
        repository.delete(ticket);
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
