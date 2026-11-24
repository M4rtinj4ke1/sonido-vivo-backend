package cl.sonidovivo.productos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** DTOs de entrada del catálogo. */
public final class ProductoDtos {

    private ProductoDtos() {
    }

    /** Crear (POST) o editar (PUT) un producto. En PUT el código viene en la URL y no se cambia. */
    public record ProductoRequest(
            @Size(min = 3, max = 20, message = "El código debe tener entre 3 y 20 caracteres.") String codigo,
            @NotBlank(message = "El nombre es requerido.") @Size(max = 100, message = "Máximo 100 caracteres.") String nombre,
            @Size(max = 60) String marca,
            @NotBlank(message = "Selecciona una categoría.") String categoria,
            @NotNull(message = "El precio es requerido.") @Min(value = 0, message = "El precio no puede ser negativo.") Integer precio,
            @NotNull(message = "El stock es requerido.") @Min(value = 0, message = "Debe ser un entero mayor o igual a 0.") Integer stock,
            @Min(value = 0, message = "Debe ser un entero mayor o igual a 0.") Integer stockCritico,
            @Min(value = 0, message = "El descuento va de 0 a 90%.") @Max(value = 90, message = "El descuento va de 0 a 90%.") Integer descuento,
            @Size(max = 500, message = "Máximo 500 caracteres.") String descripcion,
            @Size(max = 500, message = "Máximo 500 caracteres.") String imagen) {
    }

    /** Solo el stock (Administrador). */
    public record StockRequest(
            @NotNull(message = "El stock es requerido.") @Min(value = 0, message = "El stock debe ser un número entero mayor o igual a 0.") Integer stock) {
    }

    public record CategoriaRequest(
            @NotBlank(message = "El nombre es requerido.") @Size(max = 60, message = "Máximo 60 caracteres.") String nombre) {
    }

    // ---------- Uso interno (ms-pedidos -> ms-productos) ----------

    public record ItemCantidad(
            @NotBlank(message = "El código es requerido.") String codigo,
            @NotNull @Min(value = 1, message = "La cantidad mínima es 1.") Integer cantidad) {
    }

    public record ItemsRequest(@NotEmpty(message = "El pedido no tiene productos.") List<@Valid ItemCantidad> items) {
    }

    /** Ítem con el precio oficial (con descuento) calculado por el backend, no por el navegador. */
    public record ItemCotizado(String codigo, String nombre, int precioUnitario, int cantidad) {
    }
}
