package cl.sonidovivo.productos.repository;

import cl.sonidovivo.productos.dto.CategoriaDTO;
import cl.sonidovivo.productos.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    Optional<Categoria> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    /** Categorías con la cantidad de productos de cada una (LEFT JOIN para incluir las vacías). */
    @Query("select new cl.sonidovivo.productos.dto.CategoriaDTO(c.id, c.nombre, count(p.id)) "
            + "from Categoria c left join Producto p on p.categoria = c "
            + "group by c.id, c.nombre order by c.id")
    List<CategoriaDTO> listarConCantidad();
}
