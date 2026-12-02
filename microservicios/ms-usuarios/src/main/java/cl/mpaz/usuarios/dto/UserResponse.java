package cl.mpaz.usuarios.dto;

import cl.mpaz.usuarios.model.Usuario;

// lo que se devuelve a la app: nunca incluye la clave
public record UserResponse(String email, String name, String role) {
    public static UserResponse from(Usuario u) {
        return new UserResponse(u.getEmail(), u.getName(), u.getRole());
    }
}
