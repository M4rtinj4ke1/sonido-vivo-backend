package cl.sonidovivo.usuarios.repository;

import cl.sonidovivo.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    Optional<Usuario> findByRun(String run);

    boolean existsByRun(String run);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByRolNombreAndActivoTrue(String rol);
}
