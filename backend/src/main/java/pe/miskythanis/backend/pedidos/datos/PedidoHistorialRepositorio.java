package pe.miskythanis.backend.pedidos.datos;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoHistorialRepositorio extends JpaRepository<PedidoHistorial, Long> {

	List<PedidoHistorial> findByPedidoIdOrderByCreadoEnAscIdAsc(Long pedidoId);

}
