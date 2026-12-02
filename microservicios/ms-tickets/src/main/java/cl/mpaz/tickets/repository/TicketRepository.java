package cl.mpaz.tickets.repository;

import cl.mpaz.tickets.model.Ticket;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// REPOSITORY: Spring Data crea las consultas SQL a partir del nombre del metodo
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // todos los tickets, del mas nuevo al mas antiguo (para el personal)
    List<Ticket> findAllByOrderByIdDesc();

    // solo los tickets de un usuario (para el funcionario)
    List<Ticket> findByOwnerOrderByIdDesc(String owner);
}
