package cl.mpaz.tickets.repository;

import cl.mpaz.tickets.model.Ticket;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// REPOSITORY: Spring Data crea las consultas SQL a partir del nombre del metodo
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // todos los tickets, del mas nuevo al mas antiguo (para el personal)
    List<Ticket> findAllByOrderByIdDesc();

    // solo los tickets de un usuario (para el funcionario)
    List<Ticket> findByOwnerOrderByIdDesc(String owner);

    // true si ya existe una reserva ABIERTA para ese espacio, sala, fecha y modulo
    // (si "room" viene null Spring genera "room IS NULL")
    boolean existsBySpaceAndRoomAndReservationDateAndModuleNumberAndStatusNotIn(
            String space, Integer room, String reservationDate, Integer moduleNumber, Collection<String> closedStatuses);
}
