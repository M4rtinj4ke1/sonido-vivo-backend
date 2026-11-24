package cl.sonidovivo.productos.service;

import cl.sonidovivo.productos.dto.CategoriaDTO;
import cl.sonidovivo.productos.exception.Excepciones;
import cl.sonidovivo.productos.model.Categoria;
import cl.sonidovivo.productos.repository.CategoriaRepository;
import cl.sonidovivo.productos.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reglas: nombre único; no se puede eliminar una categoría que tiene productos. */
@Service
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDTO> listar() {
        return categorias.listarConCantidad();
    }

    @Transactional
    public CategoriaDTO crear(String nombre) {
        String limpio = nombre.trim();
        if (categorias.existsByNombreIgnoreCase(limpio)) {
            throw new Excepciones.ReglaNegocio("Ya existe una categoría con ese nombre.");
        }
        Categoria c = categorias.save(new Categoria(limpio));
        return new CategoriaDTO(c.getId(), c.getNombre(), 0L);
    }

    /** Al renombrar, los productos siguen asociados (la relación es por id, no por nombre). */
    @Transactional
    public CategoriaDTO renombrar(Long id, String nombre) {
        Categoria c = buscar(id);
        String limpio = nombre.trim();
        categorias.findByNombreIgnoreCase(limpio)
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new Excepciones.ReglaNegocio("Ya existe una categoría con ese nombre.");
                });
        c.setNombre(limpio);
        return new CategoriaDTO(c.getId(), c.getNombre(), productos.countByCategoriaId(id));
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria c = buscar(id);
        if (productos.countByCategoriaId(id) > 0) {
            throw new Excepciones.ReglaNegocio("No se puede eliminar una categoría que tiene productos.");
        }
        categorias.delete(c);
    }

    private Categoria buscar(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new Excepciones.RecursoNoEncontrado("Categoría no encontrada."));
    }
}
