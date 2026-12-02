package cl.mpaz.usuarios.service;

import cl.mpaz.usuarios.dto.LoginRequest;
import cl.mpaz.usuarios.dto.ProfileRequest;
import cl.mpaz.usuarios.dto.RegisterRequest;
import cl.mpaz.usuarios.dto.UserResponse;
import cl.mpaz.usuarios.exception.ApiException;
import cl.mpaz.usuarios.model.Usuario;
import cl.mpaz.usuarios.repository.UsuarioRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// SERVICE: aqui esta la logica del negocio (el controller solo recibe y responde)
@Service
public class UsuarioService {

    private static final List<String> ROLES = List.of("Funcionario", "Encargado TI", "Auxiliar");

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    // REGISTRO: valida, cifra la clave y guarda el usuario en la base de datos
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (!ROLES.contains(request.role())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El rol no es válido.");
        }
        if (repository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ese correo ya está registrado.");
        }
        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setName(request.name().trim());
        usuario.setRole(request.role());
        usuario.setPasswordHash(encoder.encode(request.password()));
        return UserResponse.from(repository.save(usuario));
    }

    // LOGIN: busca por correo y compara la clave con el hash guardado
    public UserResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        Usuario usuario = repository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."));
        if (!encoder.matches(request.password(), usuario.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
        }
        return UserResponse.from(usuario);
    }

    // PERFIL: cambia el nombre y, si viene una clave nueva, tambien la clave
    public UserResponse updateProfile(ProfileRequest request) {
        Usuario usuario = repository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        usuario.setName(request.name().trim());
        String nueva = request.password();
        if (nueva != null && !nueva.isBlank()) {
            if (nueva.length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 6 caracteres");
            }
            usuario.setPasswordHash(encoder.encode(nueva));
        }
        return UserResponse.from(repository.save(usuario));
    }
}
