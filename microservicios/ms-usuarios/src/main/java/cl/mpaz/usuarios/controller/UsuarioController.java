package cl.mpaz.usuarios.controller;

import cl.mpaz.usuarios.dto.LoginRequest;
import cl.mpaz.usuarios.dto.ProfileRequest;
import cl.mpaz.usuarios.dto.RegisterRequest;
import cl.mpaz.usuarios.dto.UserResponse;
import cl.mpaz.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER: define los endpoints que consume la app (Retrofit: UsuariosApi)
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    // POST /api/usuarios/register
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    // POST /api/usuarios/login
    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    // PUT /api/usuarios/perfil
    @PutMapping("/perfil")
    public UserResponse updateProfile(@Valid @RequestBody ProfileRequest request) {
        return service.updateProfile(request);
    }
}
