package cl.mpaz.usuarios.repository;

import cl.mpaz.usuarios.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// REPOSITORY: Spring Data crea solo las consultas SQL a partir del nombre de cada metodo
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);
}
