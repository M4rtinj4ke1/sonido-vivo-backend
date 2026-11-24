package cl.sonidovivo.pedidos.repository;

import cl.sonidovivo.pedidos.model.Pedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    /** @EntityGraph trae los detalles en la misma consulta (evita el problema N+1). */
    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findAllByOrderByFechaDesc();

    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findByClienteCorreoIgnoreCaseOrderByFechaDesc(String correo);

    @EntityGraph(attributePaths = "detalles")
    List<Pedido> findByFechaBetweenOrderByFechaDesc(LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = "detalles")
    Optional<Pedido> findByNumero(Long numero);
}
