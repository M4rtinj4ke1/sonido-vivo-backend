package cl.sonidovivo.pedidos.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabla BOLETA (en el código: Pedido). El cliente se referencia por RUN/correo porque los usuarios viven en otro
 * microservicio (ms-usuarios, con su propia base de datos). Nombre y dirección se guardan
 * como datos de entrega de ESTE pedido.
 */
@Entity
// Nombre de la tabla según el modelo propuesto en la pauta (BOLETA).
// cliente_run es la relación USUARIO -> BOLETA: identifica al cliente dueño del pedido.
@Table(name = "boleta", indexes = @Index(name = "idx_boleta_cliente_run", columnList = "cliente_run"))
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long numero;

    @Column(nullable = false)
    private LocalDateTime fecha;

    /** Pagada o Rechazada */
    @Column(nullable = false, length = 20)
    private String estado;

    /** En preparación -> Despachado -> Entregado (solo pedidos pagados) */
    @Column(name = "estado_envio", length = 20)
    private String estadoEnvio;

    @Column(name = "medio_pago", nullable = false, length = 20)
    private String medioPago;

    @Column(length = 300)
    private String motivo;

    @Column(name = "tipo_entrega", nullable = false, length = 30)
    private String tipoEntrega;

    /** RUN del cliente dueño del pedido (usuario de ms-usuarios). No cambia aunque el cliente edite su correo. */
    @Column(name = "cliente_run", nullable = false, length = 9)
    private String clienteRun;

    @Column(name = "cliente_correo", nullable = false, length = 100)
    private String clienteCorreo;

    @Column(name = "cliente_nombre", nullable = false, length = 50)
    private String clienteNombre;

    @Column(name = "cliente_apellidos", nullable = false, length = 100)
    private String clienteApellidos;

    @Column(length = 150)
    private String calle;

    @Column(length = 50)
    private String departamento;

    @Column(length = 80)
    private String region;

    @Column(length = 80)
    private String comuna;

    @Column(length = 300)
    private String indicaciones;

    @Column(nullable = false)
    private Integer total = 0;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DetallePedido> detalles = new ArrayList<>();

    public void agregarDetalle(DetallePedido detalle) {
        detalle.setPedido(this);
        detalles.add(detalle);
        total = detalles.stream().mapToInt(DetallePedido::subtotal).sum();
    }

    public int unidades() {
        return detalles.stream().mapToInt(DetallePedido::getCantidad).sum();
    }

    public boolean esPagado() {
        return EstadosPedido.PAGADA.equals(estado);
    }

    public Long getId() { return id; }
    public Long getNumero() { return numero; }
    public void setNumero(Long numero) { this.numero = numero; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getEstadoEnvio() { return estadoEnvio; }
    public void setEstadoEnvio(String estadoEnvio) { this.estadoEnvio = estadoEnvio; }
    public String getMedioPago() { return medioPago; }
    public void setMedioPago(String medioPago) { this.medioPago = medioPago; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(String tipoEntrega) { this.tipoEntrega = tipoEntrega; }
    public String getClienteRun() { return clienteRun; }
    public void setClienteRun(String clienteRun) { this.clienteRun = clienteRun; }
    public String getClienteCorreo() { return clienteCorreo; }
    public void setClienteCorreo(String clienteCorreo) { this.clienteCorreo = clienteCorreo; }
    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }
    public String getClienteApellidos() { return clienteApellidos; }
    public void setClienteApellidos(String clienteApellidos) { this.clienteApellidos = clienteApellidos; }
    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }
    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    public Integer getTotal() { return total; }
    public List<DetallePedido> getDetalles() { return detalles; }
}
