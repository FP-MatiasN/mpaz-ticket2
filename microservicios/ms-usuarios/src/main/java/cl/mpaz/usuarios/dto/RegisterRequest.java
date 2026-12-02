package cl.mpaz.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// datos que envia la app al registrarse (con sus validaciones)
public record RegisterRequest(
        @NotBlank(message = "El nombre es obligatorio") String name,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no es válido") String email,
        @NotBlank(message = "El rol es obligatorio") String role,
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password) {
}
