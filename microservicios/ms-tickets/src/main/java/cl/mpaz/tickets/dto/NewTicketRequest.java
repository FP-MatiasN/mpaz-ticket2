package cl.mpaz.tickets.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// datos que envia la app al crear un ticket / reserva (con sus validaciones)
public record NewTicketRequest(
        @NotBlank(message = "El correo del solicitante es obligatorio") String owner,
        @NotBlank(message = "El nombre del solicitante es obligatorio") String ownerName,
        @NotBlank(message = "La categoría es obligatoria") String category,
        @NotBlank(message = "La ubicación es obligatoria") String location,
        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres") String description,
        @NotBlank(message = "La prioridad es obligatoria") String priority,
        // ---- datos de la reserva ----
        @NotBlank(message = "El espacio de la escuela es obligatorio") String space,
        @Min(value = 1, message = "El número de sala debe estar entre 1 y 50")
        @Max(value = 50, message = "El número de sala debe estar entre 1 y 50") Integer room,
        @NotBlank(message = "La fecha de reserva es obligatoria") String reservationDate,
        @NotNull(message = "El módulo horario es obligatorio")
        @Min(value = 1, message = "El módulo horario debe estar entre 1 y 8")
        @Max(value = 8, message = "El módulo horario debe estar entre 1 y 8") Integer moduleNumber,
        String attachmentName,
        String attachmentUri,
        String attachmentType) {
}
