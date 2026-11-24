package cl.sonidovivo.usuarios.config;

import cl.sonidovivo.usuarios.model.Rol;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.RolRepository;
import cl.sonidovivo.usuarios.repository.UsuarioRepository;
import cl.sonidovivo.usuarios.security.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los roles y los usuarios de prueba la primera vez que se levanta el servicio
 * (si las tablas ya tienen datos, no hace nada).
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final RolRepository roles;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public DatosIniciales(RolRepository roles, UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.roles = roles;
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roles.count() == 0) {
            roles.save(new Rol(Roles.ADMINISTRADOR, "Acceso total al sistema"));
            roles.save(new Rol(Roles.VENDEDOR, "Visualiza productos y órdenes (solo lectura)"));
            roles.save(new Rol(Roles.CLIENTE, "Compra en la tienda y ve sus propios pedidos"));
        }
        if (usuarios.count() == 0) {
            crear("156782343", "Administrador", "Sistema", "admin@duoc.cl", "admin1",
                    "Casa Matriz Sonido Vivo", Roles.ADMINISTRADOR);
            crear("172345670", "Vendedor", "Tienda", "vendedor@duoc.cl", "venta1",
                    "Tienda Sonido Vivo", Roles.VENDEDOR);
            crear("187654327", "Cliente", "Demo", "cliente@gmail.com", "cliente1",
                    "Av. Siempre Viva 123", Roles.CLIENTE);
            log.info("Usuarios de prueba creados: admin@duoc.cl / vendedor@duoc.cl / cliente@gmail.com");
        }
    }

    private void crear(String run, String nombre, String apellidos, String correo, String clave, String direccion,
                       String rol) {
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setCorreo(correo);
        u.setClaveHash(encoder.encode(clave));
        u.setTelefono("");
        u.setRegion("Región de Valparaíso");
        u.setComuna("Viña del Mar");
        u.setDireccion(direccion);
        u.setActivo(true);
        u.setRol(roles.findByNombre(rol).orElseThrow());
        usuarios.save(u);
    }
}
