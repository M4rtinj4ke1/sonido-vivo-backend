package cl.sonidovivo.usuarios;

import cl.sonidovivo.usuarios.dto.UsuarioDtos.UsuarioRequest;
import cl.sonidovivo.usuarios.exception.Excepciones;
import cl.sonidovivo.usuarios.model.Rol;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.RolRepository;
import cl.sonidovivo.usuarios.repository.UsuarioRepository;
import cl.sonidovivo.usuarios.security.Roles;
import cl.sonidovivo.usuarios.security.TokenService;
import cl.sonidovivo.usuarios.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsuarioServiceTest {

    private UsuarioRepository usuarios;
    private RolRepository roles;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UsuarioService service;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        roles = mock(RolRepository.class);
        service = new UsuarioService(usuarios, roles, encoder, mock(TokenService.class));
        when(roles.findByNombre(any())).thenAnswer(inv -> Optional.of(new Rol(inv.getArgument(0), "")));
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private UsuarioRequest request(String run, String correo, String clave, String rol) {
        return new UsuarioRequest(run, "Ana", "Pérez", correo, clave, "", "Región de Valparaíso", "Viña del Mar",
                "Calle 1", rol, true, null);
    }

    @Test
    void creaUsuarioConClaveHasheada() {
        Usuario creado = service.crearEntidad(request("15.678.234-3", "ana@duoc.cl", "clave1", Roles.CLIENTE));
        assertEquals("156782343", creado.getRun());
        assertNotEquals("clave1", creado.getClaveHash());
        assertTrue(encoder.matches("clave1", creado.getClaveHash()));
    }

    @Test
    void rechazaRunInvalido() {
        assertThrows(Excepciones.SolicitudInvalida.class,
                () -> service.crearEntidad(request("156782344", "ana@duoc.cl", "clave1", Roles.CLIENTE)));
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(usuarios.existsByCorreoIgnoreCase("ana@duoc.cl")).thenReturn(true);
        assertThrows(Excepciones.ReglaNegocio.class,
                () -> service.crearEntidad(request("156782343", "ana@duoc.cl", "clave1", Roles.CLIENTE)));
    }

    @Test
    void rechazaRolInexistente() {
        assertThrows(Excepciones.SolicitudInvalida.class,
                () -> service.crearEntidad(request("156782343", "ana@duoc.cl", "clave1", "SuperUsuario")));
    }

    @Test
    void adminNoPuedeEliminarse() {
        Usuario admin = new Usuario();
        admin.setRun("156782343");
        admin.setCorreo("admin@duoc.cl");
        admin.setRol(new Rol(Roles.ADMINISTRADOR, ""));
        when(usuarios.findByRun("156782343")).thenReturn(Optional.of(admin));
        assertThrows(Excepciones.ReglaNegocio.class, () -> service.eliminar("156782343", "admin@duoc.cl"));
    }
}
