package cl.sonidovivo.pedidos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla DETALLE_BOLETA: una fila por producto del pedido.
 * Guarda el nombre y el precio AL MOMENTO DE LA COMPRA (como una boleta): si después cambia
 * el precio del producto, el pedido histórico no cambia.
 */
@Entity
@Table(name = "detalle_boleta") // DETALLE_BOLETA en el modelo propuesto
public class DetallePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "boleta_id", nullable = false)
    private Pedido pedido;

    @Column(name = "producto_codigo", nullable = false, length = 20)
    private String productoCodigo;

    @Column(name = "producto_nombre", nullable = false, length = 100)
    private String productoNombre;

    @Column(name = "precio_unitario", nullable = false)
    private Integer precioUnitario;

    @Column(nullable = false)
    private Integer cantidad;

    public DetallePedido() {
    }

    public DetallePedido(String productoCodigo, String productoNombre, int precioUnitario, int cantidad) {
        this.productoCodigo = productoCodigo;
        this.productoNombre = productoNombre;
        this.precioUnitario = precioUnitario;
        this.cantidad = cantidad;
    }

    public int subtotal() {
        return precioUnitario * cantidad;
    }

    public Long getId() {
        return id;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public String getProductoCodigo() {
        return productoCodigo;
    }

    public String getProductoNombre() {
        return productoNombre;
    }

    public Integer getPrecioUnitario() {
        return precioUnitario;
    }

    public Integer getCantidad() {
        return cantidad;
    }
}
