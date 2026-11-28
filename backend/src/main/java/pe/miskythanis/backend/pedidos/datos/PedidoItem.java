package pe.miskythanis.backend.pedidos.datos;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Una línea del pedido. Nombre y precio son copias del momento del pedido. */
@Entity
@Table(name = "pedido_item")
public class PedidoItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "pedido_id", nullable = false, updatable = false)
	private Pedido pedido;

	@Column(name = "variante_id", nullable = false, updatable = false)
	private Long varianteId;

	@Column(name = "nombre_producto", nullable = false, updatable = false)
	private String nombreProducto;

	@Column(name = "descripcion_variante", nullable = false, updatable = false)
	private String descripcionVariante;

	@Column(name = "precio_unitario", nullable = false, updatable = false)
	private BigDecimal precioUnitario;

	@Column(nullable = false, updatable = false)
	private int cantidad;

	@Column(nullable = false, updatable = false)
	private BigDecimal subtotal;

	protected PedidoItem() {
	}

	PedidoItem(Pedido pedido, Long varianteId, String nombreProducto, String descripcionVariante,
			BigDecimal precioUnitario, int cantidad, BigDecimal subtotal) {
		this.pedido = pedido;
		this.varianteId = varianteId;
		this.nombreProducto = nombreProducto;
		this.descripcionVariante = descripcionVariante == null ? "" : descripcionVariante;
		this.precioUnitario = precioUnitario;
		this.cantidad = cantidad;
		this.subtotal = subtotal;
	}

	/** "Yogurt Griego (Fresa · 1 L)" o solo "Yogurt Griego" si la variante no tiene descripción. */
	public String nombreCompleto() {
		return descripcionVariante.isBlank() ? nombreProducto : nombreProducto + " (" + descripcionVariante + ")";
	}

	public Long getId() {
		return id;
	}

	public Long getVarianteId() {
		return varianteId;
	}

	public String getNombreProducto() {
		return nombreProducto;
	}

	public String getDescripcionVariante() {
		return descripcionVariante;
	}

	public BigDecimal getPrecioUnitario() {
		return precioUnitario;
	}

	public int getCantidad() {
		return cantidad;
	}

	public BigDecimal getSubtotal() {
		return subtotal;
	}

}
