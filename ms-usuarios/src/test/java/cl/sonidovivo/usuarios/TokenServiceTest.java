package cl.sonidovivo.usuarios;

import cl.sonidovivo.usuarios.exception.Excepciones;
import cl.sonidovivo.usuarios.model.RefreshToken;
import cl.sonidovivo.usuarios.model.Rol;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.RefreshTokenRepository;
import cl.sonidovivo.usuarios.security.JwtValidator;
import cl.sonidovivo.usuarios.security.Roles;
import cl.sonidovivo.usuarios.security.TokenService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenServiceTest {

    private final JwtValidator validator = new JwtValidator("clave-de-prueba-de-al-menos-32-caracteres-para-hmac");
    private RefreshTokenRepository repo;
    private TokenService service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        repo = mock(RefreshTokenRepository.class);
        service = new TokenService(validator, repo, 15, 7);
        usuario = new Usuario();
        usuario.setRun("156782343");
        usuario.setNombre("Ana");
        usuario.setCorreo("ana@duoc.cl");
        usuario.setRol(new Rol(Roles.CLIENTE, ""));
    }

    @Test
    void accessTokenLlevaRolYSeValidaConLaFirma() {
        Claims claims = validator.validar(service.generarAccess(usuario));
        assertEquals("ana@duoc.cl", claims.getSubject());
        assertEquals(Roles.CLIENTE, claims.get("rol", String.class));
        assertEquals(JwtValidator.TIPO_ACCESS, claims.get("tipo", String.class));
    }

    @Test
    void refreshTokenSeGuardaComoHashNoEnTextoPlano() {
        String token = service.crearRefresh(usuario);
        ArgumentCaptor<RefreshToken> guardado = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repo).save(guardado.capture());
        assertTrue(token.length() >= 64);
        assertTrue(guardado.getValue().getExpiraEn().isAfter(Instant.now()));
        assertNotEquals(token, org.springframework.test.util.ReflectionTestUtils.getField(guardado.getValue(), "tokenHash"));
    }

    @Test
    void consumirRefreshLoRevocaYDevuelveAlDueno() {
        RefreshToken guardado = new RefreshToken("hash", usuario, Instant.now().plusSeconds(3600));
        when(repo.buscarParaActualizar(anyString())).thenReturn(Optional.of(guardado));
        assertSame(usuario, service.consumirRefresh("token"));
        assertTrue(guardado.isRevocado()); // de un solo uso
    }

    @Test
    void reutilizarUnTokenRevocadoCierraTodasLasSesiones() {
        RefreshToken usado = new RefreshToken("hash", usuario, Instant.now().plusSeconds(3600));
        usado.revocar();
        when(repo.buscarParaActualizar(anyString())).thenReturn(Optional.of(usado));
        assertThrows(Excepciones.NoAutorizado.class, () -> service.consumirRefresh("token"));
        verify(repo).revocarTodos(any(Usuario.class));
    }

    @Test
    void tokenVencidoOInexistenteNoSirve() {
        when(repo.buscarParaActualizar(anyString())).thenReturn(Optional.empty());
        assertThrows(Excepciones.NoAutorizado.class, () -> service.consumirRefresh("no-existe"));
        RefreshToken vencido = new RefreshToken("hash", usuario, Instant.now().minusSeconds(1));
        when(repo.buscarParaActualizar(anyString())).thenReturn(Optional.of(vencido));
        assertThrows(Excepciones.NoAutorizado.class, () -> service.consumirRefresh("token"));
    }
}
