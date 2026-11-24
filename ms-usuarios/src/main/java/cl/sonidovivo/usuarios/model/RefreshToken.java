package cl.sonidovivo.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tabla REFRESH_TOKEN. El refresh token NO es un JWT: es un valor aleatorio de 48 bytes.
 * En la base de datos solo se guarda su hash SHA-256 (si alguien roba la BD, no puede usar los tokens).
 * Cada token sirve UNA vez: al renovar se revoca y se entrega uno nuevo (rotación).
 * Al cerrar sesión o desactivar al usuario se revocan.
 */
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @Column(nullable = false)
    private boolean revocado;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected RefreshToken() {
    }

    public RefreshToken(String tokenHash, Usuario usuario, Instant expiraEn) {
        this.tokenHash = tokenHash;
        this.usuario = usuario;
        this.expiraEn = expiraEn;
        this.creadoEn = Instant.now();
    }

    /** Sirve si no fue revocado y no ha vencido. */
    public boolean esValido() {
        return !revocado && expiraEn.isAfter(Instant.now());
    }

    public void revocar() {
        this.revocado = true;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public boolean isRevocado() {
        return revocado;
    }

    public Instant getExpiraEn() {
        return expiraEn;
    }
}
