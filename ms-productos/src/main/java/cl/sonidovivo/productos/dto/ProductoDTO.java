package cl.sonidovivo.productos.dto;

import cl.sonidovivo.productos.model.Producto;

/** Producto tal como lo recibe el frontend (la categoría va por nombre). */
public record ProductoDTO(String codigo, String nombre, String marca, String categoria, int precio, int descuento,
                          int precioFinal, int stock, int stockCritico, boolean critico, String descripcion,
                          String imagen) {

    public static ProductoDTO de(Producto p) {
        return new ProductoDTO(p.getCodigo(), p.getNombre(), p.getMarca() == null ? "" : p.getMarca(),
                p.getCategoria().getNombre(), p.getPrecio(), p.getDescuento(), p.precioFinal(), p.getStock(),
                p.getStockCritico(), p.esCritico(), p.getDescripcion() == null ? "" : p.getDescripcion(),
                p.getImagen() == null ? "" : p.getImagen());
    }
}
