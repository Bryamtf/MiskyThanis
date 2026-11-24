package pe.miskythanis.backend.stock.datos;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.miskythanis.backend.stock.TipoMovimiento;

/** Un cambio de stock. Inmutable: nunca se edita ni se borra. */
@Entity
@Table(name = "movimiento_stock")
public class MovimientoStock {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "variante_id", nullable = false, updatable = false)
	private Long varianteId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private TipoMovimiento tipo;

	@Column(nullable = false, updatable = false)
	private int cantidad;

	@Column(name = "stock_resultante", nullable = false, updatable = false)
	private int stockResultante;

	@Column(name = "pedido_id", updatable = false)
	private Long pedidoId;

	@Column(name = "usuario_id", updatable = false)
	private Long usuarioId;

	@Column(updatable = false)
	private String nota;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	protected MovimientoStock() {
	}

	public MovimientoStock(Long varianteId, TipoMovimiento tipo, int cantidad, int stockResultante, Long pedidoId,
			Long usuarioId, String nota, OffsetDateTime ahora) {
		this.varianteId = varianteId;
		this.tipo = tipo;
		this.cantidad = cantidad;
		this.stockResultante = stockResultante;
		this.pedidoId = pedidoId;
		this.usuarioId = usuarioId;
		this.nota = nota;
		this.creadoEn = ahora;
	}

	public Long getId() {
		return id;
	}

	public Long getVarianteId() {
		return varianteId;
	}

	public TipoMovimiento getTipo() {
		return tipo;
	}

	public int getCantidad() {
		return cantidad;
	}

	public int getStockResultante() {
		return stockResultante;
	}

	public Long getPedidoId() {
		return pedidoId;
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
