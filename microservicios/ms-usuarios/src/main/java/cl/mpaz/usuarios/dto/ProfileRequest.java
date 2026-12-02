package cl.mpaz.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

// password es opcional: si viene vacia, no se cambia la clave
public record ProfileRequest(
        @NotBlank(message = "El correo es obligatorio") String email,
        @NotBlank(message = "El nombre es obligatorio") String name,
        String password) {
}
