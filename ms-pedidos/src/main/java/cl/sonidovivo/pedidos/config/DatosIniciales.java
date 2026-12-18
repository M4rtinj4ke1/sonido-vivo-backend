package cl.sonidovivo.pedidos.config;

import cl.sonidovivo.pedidos.model.DetallePedido;
import cl.sonidovivo.pedidos.model.EstadosPedido;
import cl.sonidovivo.pedidos.model.Pedido;
import cl.sonidovivo.pedidos.repository.PedidoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/** Pedidos de ejemplo (los mismos del frontend) para que el panel y los reportes tengan datos. */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final PedidoRepository pedidos;

    public DatosIniciales(PedidoRepository pedidos) {
        this.pedidos = pedidos;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (pedidos.count() > 0) {
            asociarPedidosSinDueno();
            return;
        }
        crear(20260901L, "2026-09-01T12:30:00", "Pagada", "Entregado", "Webpay", null,
                "187654327", "Cliente", "Demo", "cliente@gmail.com",
                "Av. Siempre Viva 123", "", "Región de Valparaíso", "Viña del Mar", "",
                new DetallePedido("GE001", "Guitarra Eléctrica Stratocaster", 175992, 1),
                new DetallePedido("AC001", "Cuerdas Guitarra Eléctrica 09-42", 8990, 2));
        crear(20260912L, "2026-09-12T18:05:00", "Pagada", "Entregado", "Webpay", null,
                "203456786", "Camila", "Rojas Soto", "camila.rojas@gmail.com",
                "Los Aromos 455", "Depto 302", "Región Metropolitana de Santiago", "Ñuñoa", "Dejar en conserjería.",
                new DetallePedido("ES001", "Interfaz de Audio 2x2 USB", 143991, 1),
                new DetallePedido("ES002", "Auriculares de Estudio", 59990, 1),
                new DetallePedido("MI003", "Micrófono Condensador", 118992, 1));
        crear(20260920L, "2026-09-20T10:15:00", "Rechazada", null, "Webpay", "El medio de pago fue rechazado por el banco emisor.",
                "198765430", "Diego", "Muñoz", "diego.munoz@duoc.cl",
                "Calle Prat 89", "", "Región del Biobío", "Concepción", "",
                new DetallePedido("BT001", "Batería Acústica 5 piezas", 549990, 1));
        crear(20261002L, "2026-10-02T16:40:00", "Pagada", "Despachado", "Transferencia", null,
                "187654327", "Cliente", "Demo", "cliente@gmail.com",
                "Av. Siempre Viva 123", "", "Región de Valparaíso", "Viña del Mar", "Llamar antes de llegar.",
                new DetallePedido("PE002", "Pedal Reverb", 90993, 1),
                new DetallePedido("PE004", "Pedal Tuner Cromático", 89990, 1),
                new DetallePedido("AC007", "Cable Instrumento 3m", 15992, 3));
        crear(20261005L, "2026-10-05T11:20:00", "Pagada", "En preparación", "Webpay", null,
                "21456789K", "Valentina", "Pérez", "vale.perez@gmail.com",
                "Av. Alemania 1020", "", "Región de la Araucanía", "Temuco", "",
                new DetallePedido("TC001", "Teclado Digital 61 teclas", 152991, 1),
                new DetallePedido("AM001", "Amplificador Guitarra 15W", 109990, 1));
    }

    /**
     * Bases creadas con la versión anterior tenían pedidos de ejemplo sin RUN.
     * Se asocian a su cliente (los mismos que crea ms-usuarios) para que todo pedido tenga dueño.
     */
    private void asociarPedidosSinDueno() {
        Map<String, String> runPorCorreo = Map.of(
                "cliente@gmail.com", "187654327",
                "camila.rojas@gmail.com", "203456786",
                "diego.munoz@duoc.cl", "198765430",
                "vale.perez@gmail.com", "21456789K");
        pedidos.findByClienteRunIsNull().forEach(p -> {
            String run = runPorCorreo.get(p.getClienteCorreo().toLowerCase());
            if (run != null) p.setClienteRun(run);
        });
    }

    private void crear(Long numero, String fecha, String estado, String estadoEnvio, String medioPago, String motivo,
                       String run, String nombre, String apellidos, String correo,
                       String calle, String departamento, String region, String comuna, String indicaciones,
                       DetallePedido... detalles) {
        Pedido p = new Pedido();
        p.setNumero(numero);
        p.setFecha(LocalDateTime.parse(fecha));
        p.setEstado(estado);
        p.setEstadoEnvio(estadoEnvio);
        p.setMedioPago(medioPago);
        p.setMotivo(motivo);
        p.setTipoEntrega(EstadosPedido.DESPACHO);
        p.setClienteRun(run);
        p.setClienteNombre(nombre);
        p.setClienteApellidos(apellidos);
        p.setClienteCorreo(correo);
        p.setCalle(calle);
        p.setDepartamento(departamento);
        p.setRegion(region);
        p.setComuna(comuna);
        p.setIndicaciones(indicaciones);
        for (DetallePedido d : detalles) p.agregarDetalle(d);
        pedidos.save(p);
    }
}
