package cl.rmstore.products.repository;

import cl.rmstore.products.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByRol(Usuario.Rol rol);
    boolean existsByRun(String run);
}
