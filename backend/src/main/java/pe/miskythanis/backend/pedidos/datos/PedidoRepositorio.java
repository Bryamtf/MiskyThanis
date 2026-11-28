package pe.miskythanis.backend.pedidos.datos;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import pe.miskythanis.backend.pedidos.EstadoPedido;

public interface PedidoRepositorio extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

	/** Número para el código visible ({@code YG-000042}). */
	@Query(value = "select nextval('pedido_codigo_seq')", nativeQuery = true)
	long siguienteNumero();

	Optional<Pedido> findByTokenSeguimiento(String token);

	Optional<Pedido> findByCodigo(String codigo);

	Optional<Pedido> findByCodigoAndTelefonoContacto(String codigo, String telefono);

	/** Bloquea el pedido mientras cambia de estado: dos pestañas del admin no lo procesan a la vez. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Pedido p where p.id = :id")
	Optional<Pedido> bloquear(Long id);

	/** Pendientes creados antes del límite (para cancelarlos por expiración). */
	@Query("select p.id from Pedido p where p.estado = :estado and p.creadoEn < :limite order by p.creadoEn")
	List<Long> idsCreadosAntesDe(EstadoPedido estado, OffsetDateTime limite);

	/** Mis pedidos sin cliente enlazado: solo los hechos con la sesión. */
	Page<Pedido> findByUsuarioIdOrderByCreadoEnDescIdDesc(Long usuarioId, Pageable pagina);

	/** Mis pedidos con cliente enlazado: los de la sesión y los de invitado que el admin ya confirmó. */
	@Query(value = """
			select p from Pedido p
			where p.usuarioId = :usuarioId
			   or (p.clienteId = :clienteId and p.confirmadoEn is not null)
			order by p.creadoEn desc, p.id desc""",
			countQuery = """
			select count(p) from Pedido p
			where p.usuarioId = :usuarioId
			   or (p.clienteId = :clienteId and p.confirmadoEn is not null)""")
	Page<Pedido> deCuenta(Long usuarioId, Long clienteId, Pageable pagina);

	/** Unión de clientes: los pedidos del cliente de origen pasan al de destino. */
	// Sin clearAutomatically: quien publica el evento (clientes) sigue usando sus entidades.
	@Modifying(flushAutomatically = true)
	@Query("update Pedido p set p.clienteId = :destino where p.clienteId = :origen")
	int moverDeCliente(Long origen, Long destino);

}
