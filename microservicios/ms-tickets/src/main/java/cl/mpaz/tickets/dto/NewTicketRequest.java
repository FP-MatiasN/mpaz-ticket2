package cl.mpaz.tickets.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// datos que envia la app al crear un ticket (con sus validaciones)
public record NewTicketRequest(
        @NotBlank(message = "El correo del solicitante es obligatorio") String owner,
        @NotBlank(message = "El nombre del solicitante es obligatorio") String ownerName,
        @NotBlank(message = "La categoría es obligatoria") String category,
        @NotBlank(message = "La ubicación es obligatoria") String location,
        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres") String description,
        @NotBlank(message = "La prioridad es obligatoria") String priority,
        String attachmentName,
        String attachmentUri,
        String attachmentType) {
}
