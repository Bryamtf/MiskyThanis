package pe.miskythanis.backend.pedidos.datos;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.miskythanis.backend.pedidos.EstadoPedido;

/** Un cambio de estado del pedido. Inmutable. */
@Entity
@Table(name = "pedido_historial")
public class PedidoHistorial {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "pedido_id", nullable = false, updatable = false)
	private Long pedidoId;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_anterior", updatable = false)
	private EstadoPedido estadoAnterior;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_nuevo", nullable = false, updatable = false)
	private EstadoPedido estadoNuevo;

	@Column(name = "usuario_id", updatable = false)
	private Long usuarioId;

	@Column(updatable = false)
	private String nota;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	protected PedidoHistorial() {
	}

	public PedidoHistorial(Long pedidoId, EstadoPedido estadoAnterior, EstadoPedido estadoNuevo, Long usuarioId,
			String nota, OffsetDateTime ahora) {
		this.pedidoId = pedidoId;
		this.estadoAnterior = estadoAnterior;
		this.estadoNuevo = estadoNuevo;
		this.usuarioId = usuarioId;
		this.nota = nota;
		this.creadoEn = ahora;
	}

	public Long getId() {
		return id;
	}

	public Long getPedidoId() {
		return pedidoId;
	}

	public EstadoPedido getEstadoAnterior() {
		return estadoAnterior;
	}

	public EstadoPedido getEstadoNuevo() {
		return estadoNuevo;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getNota() {
		return nota;
	}

	public OffsetDateTime getCreadoEn() {
		return creadoEn;
	}

}
