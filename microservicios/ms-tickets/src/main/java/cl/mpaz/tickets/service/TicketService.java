package cl.mpaz.tickets.service;

import cl.mpaz.tickets.dto.NewTicketRequest;
import cl.mpaz.tickets.dto.TicketUpdateRequest;
import cl.mpaz.tickets.exception.ApiException;
import cl.mpaz.tickets.model.Ticket;
import cl.mpaz.tickets.repository.TicketRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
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

    // espacios de la escuela que se pueden reservar (la app usa la misma lista)
    private static final List<String> SPACES = List.of("Sala de clases", "Laboratorio de computación", "Biblioteca",
            "Gimnasio", "Patio", "Sala de profesores", "Oficina administrativa");
    // solo estos espacios tienen salas numeradas del 1 al 50
    private static final List<String> NUMBERED_SPACES = List.of("Sala de clases", "Laboratorio de computación");
    // una reserva "libera" el espacio cuando ya esta solucionada o cerrada
    private static final List<String> CLOSED_STATUSES = List.of("Solucionado", "Cerrado");
    private static final ZoneId CHILE = ZoneId.of("America/Santiago");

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
        if (!SPACES.contains(request.space())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El espacio de la escuela no es válido.");
        }
        // salas numeradas: se exige el numero; en los demas espacios se ignora
        Integer room = null;
        if (NUMBERED_SPACES.contains(request.space())) {
            if (request.room() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Selecciona el número de sala (1 a 50).");
            }
            room = request.room();
        }
        LocalDate date = parseDate(request.reservationDate());
        if (date.isBefore(LocalDate.now(CHILE))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de reserva no puede ser anterior a hoy.");
        }
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Solo se puede reservar de lunes a viernes.");
        }
        // evita reservar dos veces el mismo espacio, sala, dia y modulo (409 = conflicto)
        if (repository.existsBySpaceAndRoomAndReservationDateAndModuleNumberAndStatusNotIn(
                request.space(), room, date.toString(), request.moduleNumber(), CLOSED_STATUSES)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ese espacio ya está reservado para esa fecha y módulo horario.");
        }
        Ticket ticket = new Ticket();
        ticket.setOwner(request.owner().trim().toLowerCase());
        ticket.setOwnerName(request.ownerName().trim());
        ticket.setCategory(request.category());
        ticket.setLocation(request.location().trim());
        ticket.setDescription(request.description().trim());
        ticket.setPriority(request.priority());
        ticket.setSpace(request.space());
        ticket.setRoom(room);
        ticket.setReservationDate(date.toString());
        ticket.setModuleNumber(request.moduleNumber());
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

    // convierte "AAAA-MM-DD" en fecha; si el formato es otro responde 400
    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de reserva no es válida (use AAAA-MM-DD).");
        }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
