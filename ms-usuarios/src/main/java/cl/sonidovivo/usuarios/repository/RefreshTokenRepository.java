package cl.sonidovivo.usuarios.repository;

import cl.sonidovivo.usuarios.model.RefreshToken;
import cl.sonidovivo.usuarios.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /** Bloquea la fila: si llegan dos renovaciones con el mismo token, solo la primera funciona. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RefreshToken r where r.tokenHash = :hash")
    Optional<RefreshToken> buscarParaActualizar(@Param("hash") String hash);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Revoca todas las sesiones de un usuario (al desactivarlo). */
    @Modifying
    @Query("update RefreshToken r set r.revocado = true where r.usuario = :usuario and r.revocado = false")
    int revocarTodos(@Param("usuario") Usuario usuario);

    /** Se usa antes de eliminar un usuario (la FK no permite borrarlo con tokens asociados). */
    @Modifying
    @Query("delete from RefreshToken r where r.usuario = :usuario")
    void eliminarDeUsuario(@Param("usuario") Usuario usuario);
}
