package cl.sonidovivo.usuarios.service;

import cl.sonidovivo.usuarios.dto.UsuarioDTO;
import cl.sonidovivo.usuarios.dto.UsuarioDtos.PerfilRequest;
import cl.sonidovivo.usuarios.dto.UsuarioDtos.UsuarioRequest;
import cl.sonidovivo.usuarios.exception.Excepciones;
import cl.sonidovivo.usuarios.model.Rol;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.RolRepository;
import cl.sonidovivo.usuarios.repository.UsuarioRepository;
import cl.sonidovivo.usuarios.security.Roles;
import cl.sonidovivo.usuarios.security.TokenService;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Lógica de negocio de usuarios:
 * - RUN válido (dígito verificador) y único; correo único y de dominio permitido.
 * - Clave entre 4 y 10 caracteres, guardada con BCrypt.
 * - Un administrador no puede desactivarse, eliminarse ni quitarse el rol a sí mismo.
 * - Siempre debe quedar al menos un Administrador activo.
 * - Al desactivar un usuario o cambiarle el rol se revocan sus refresh tokens (se cierra su sesión).
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder encoder,
                          TokenService tokens) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarios.findAll(Sort.by("nombre", "apellidos")).stream().map(UsuarioDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO obtener(String run) {
        return UsuarioDTO.de(buscarPorRun(run));
    }

    @Transactional(readOnly = true)
    public UsuarioDTO obtenerPorCorreo(String correo) {
        return UsuarioDTO.de(buscarPorCorreo(correo));
    }

    @Transactional
    public UsuarioDTO crear(UsuarioRequest req) {
        return UsuarioDTO.de(crearEntidad(req));
    }

    /** Usado por el panel (POST /usuarios) y por el registro público. */
    @Transactional
    public Usuario crearEntidad(UsuarioRequest req) {
        String run = RunUtil.limpiar(req.run());
        if (run.isEmpty()) throw new Excepciones.SolicitudInvalida("El RUN es requerido.");
        if (!RunUtil.esValido(run)) throw new Excepciones.SolicitudInvalida("El RUN ingresado no es válido.");
        validarClave(req.clave(), true);
        String correo = validarCorreo(req.correo());
        if (usuarios.existsByRun(run)) throw new Excepciones.ReglaNegocio("Ya existe un usuario con ese RUN.");
        if (usuarios.existsByCorreoIgnoreCase(correo)) throw new Excepciones.ReglaNegocio("Ya existe un usuario con ese correo.");

        Usuario u = new Usuario();
        u.setRun(run);
        u.setCorreo(correo);
        u.setClaveHash(encoder.encode(req.clave()));
        u.setRol(buscarRol(req.tipoUsuario()));
        u.setActivo(req.activo() == null || req.activo());
        copiarDatos(u, req.nombre(), req.apellidos(), req.telefono(), req.region(), req.comuna(), req.direccion());
        u.setFechaNacimiento(req.fechaNacimiento());
        return usuarios.save(u);
    }

    @Transactional
    public UsuarioDTO actualizar(String run, UsuarioRequest req, String correoActor) {
        Usuario u = buscarPorRun(run);
        String correo = validarCorreo(req.correo());
        usuarios.findByCorreoIgnoreCase(correo)
                .filter(otro -> !otro.getId().equals(u.getId()))
                .ifPresent(otro -> {
                    throw new Excepciones.ReglaNegocio("Ya existe un usuario con ese correo.");
                });

        Rol nuevoRol = buscarRol(req.tipoUsuario());
        boolean nuevoActivo = req.activo() == null ? u.isActivo() : req.activo();
        boolean esElMismo = u.getCorreo().equalsIgnoreCase(correoActor);
        if (esElMismo && (!nuevoRol.getNombre().equals(u.getRol().getNombre()) || !nuevoActivo)) {
            throw new Excepciones.ReglaNegocio("No puedes cambiar tu propio rol ni desactivar tu propia cuenta.");
        }
        if (dejaDeSerAdminActivo(u, nuevoRol.getNombre(), nuevoActivo)) asegurarOtroAdmin();

        if (req.clave() != null && !req.clave().isBlank()) {
            validarClave(req.clave(), true);
            u.setClaveHash(encoder.encode(req.clave()));
        }
        // Si se desactiva o cambia de rol, sus sesiones abiertas se cierran
        if (!nuevoActivo || !nuevoRol.getNombre().equals(u.getRol().getNombre())) tokens.revocarTodos(u);
        u.setCorreo(correo);
        u.setRol(nuevoRol);
        u.setActivo(nuevoActivo);
        copiarDatos(u, req.nombre(), req.apellidos(), req.telefono(), req.region(), req.comuna(), req.direccion());
        u.setFechaNacimiento(req.fechaNacimiento());
        return UsuarioDTO.de(u);
    }

    /** Activar / desactivar (el caso pide "desactivar" usuarios sin borrar su historial). */
    @Transactional
    public UsuarioDTO cambiarEstado(String run, boolean activo, String correoActor) {
        Usuario u = buscarPorRun(run);
        if (!activo && u.getCorreo().equalsIgnoreCase(correoActor)) {
            throw new Excepciones.ReglaNegocio("No puedes desactivar tu propia cuenta.");
        }
        if (dejaDeSerAdminActivo(u, u.getRol().getNombre(), activo)) asegurarOtroAdmin();
        if (!activo) tokens.revocarTodos(u); // cierra sus sesiones abiertas
        u.setActivo(activo);
        return UsuarioDTO.de(u);
    }

    @Transactional
    public void eliminar(String run, String correoActor) {
        Usuario u = buscarPorRun(run);
        if (u.getCorreo().equalsIgnoreCase(correoActor)) {
            throw new Excepciones.ReglaNegocio("No puedes eliminar tu propia cuenta.");
        }
        if (dejaDeSerAdminActivo(u, null, false)) asegurarOtroAdmin();
        tokens.eliminarDeUsuario(u);
        usuarios.delete(u);
    }

    /** Perfil propio: el rol, el RUN y el correo no se pueden cambiar desde aquí. */
    @Transactional
    public UsuarioDTO actualizarPerfil(String correo, PerfilRequest req) {
        Usuario u = buscarPorCorreo(correo);
        if (req.clave() != null && !req.clave().isBlank()) {
            validarClave(req.clave(), true);
            u.setClaveHash(encoder.encode(req.clave()));
        }
        copiarDatos(u, req.nombre(), req.apellidos(), req.telefono(), req.region(), req.comuna(), req.direccion());
        return UsuarioDTO.de(u);
    }

    // ---------------------------------------------------------------- auxiliares

    private Usuario buscarPorRun(String run) {
        return usuarios.findByRun(RunUtil.limpiar(run))
                .orElseThrow(() -> new Excepciones.RecursoNoEncontrado("Usuario no encontrado."));
    }

    private Usuario buscarPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new Excepciones.RecursoNoEncontrado("Usuario no encontrado."));
    }

    private Rol buscarRol(String nombre) {
        if (!Roles.TODOS.contains(nombre)) {
            throw new Excepciones.SolicitudInvalida("Tipo de usuario no válido. Usa: " + String.join(", ", Roles.TODOS) + ".");
        }
        return roles.findByNombre(nombre)
                .orElseThrow(() -> new Excepciones.RecursoNoEncontrado("El rol " + nombre + " no existe."));
    }

    private String validarCorreo(String correo) {
        String limpio = correo == null ? "" : correo.trim().toLowerCase();
        if (!RunUtil.dominioPermitido(limpio)) {
            throw new Excepciones.SolicitudInvalida("Solo se aceptan correos @duoc.cl, @profesor.duoc.cl o @gmail.com.");
        }
        return limpio;
    }

    private void validarClave(String clave, boolean requerida) {
        if (clave == null || clave.isBlank()) {
            if (requerida) throw new Excepciones.SolicitudInvalida("La contraseña es requerida.");
            return;
        }
        if (clave.length() < 4 || clave.length() > 10) {
            throw new Excepciones.SolicitudInvalida("La contraseña debe tener entre 4 y 10 caracteres.");
        }
    }

    /** true si el usuario hoy es Administrador activo y con el cambio dejaría de serlo. */
    private boolean dejaDeSerAdminActivo(Usuario u, String nuevoRol, boolean nuevoActivo) {
        boolean hoyEsAdminActivo = Roles.ADMINISTRADOR.equals(u.getRol().getNombre()) && u.isActivo();
        boolean despuesEsAdminActivo = Roles.ADMINISTRADOR.equals(nuevoRol) && nuevoActivo;
        return hoyEsAdminActivo && !despuesEsAdminActivo;
    }

    private void asegurarOtroAdmin() {
        if (usuarios.countByRolNombreAndActivoTrue(Roles.ADMINISTRADOR) <= 1) {
            throw new Excepciones.ReglaNegocio("Debe quedar al menos un Administrador activo en el sistema.");
        }
    }

    private void copiarDatos(Usuario u, String nombre, String apellidos, String telefono, String region,
                             String comuna, String direccion) {
        u.setNombre(nombre.trim());
        u.setApellidos(apellidos.trim());
        u.setTelefono(telefono == null ? "" : telefono.trim());
        u.setRegion(region);
        u.setComuna(comuna);
        u.setDireccion(direccion.trim());
    }
}
