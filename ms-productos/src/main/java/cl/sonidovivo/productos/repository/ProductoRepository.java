package cl.sonidovivo.productos.repository;

import cl.sonidovivo.productos.model.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    long countByCategoriaId(Long categoriaId);

    @Query("select p from Producto p join fetch p.categoria order by p.codigo")
    List<Producto> listarTodos();

    /**
     * Bloqueo pesimista (SELECT ... FOR UPDATE): mientras se descuenta el stock de una compra,
     * otra compra de los mismos productos espera. Así dos clientes no pueden comprar la última unidad.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.codigo in :codigos")
    List<Producto> bloquearPorCodigos(@Param("codigos") Collection<String> codigos);
}
