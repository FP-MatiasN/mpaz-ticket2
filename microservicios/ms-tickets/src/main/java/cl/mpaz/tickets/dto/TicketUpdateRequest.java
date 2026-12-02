package cl.mpaz.tickets.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// cambio de estado + comentario de seguimiento (lo usa el personal)
public record TicketUpdateRequest(
        @NotBlank(message = "El estado es obligatorio") String status,
        @Size(max = 500, message = "El comentario no puede superar los 500 caracteres") String comment) {
}
