package pe.miskythanis.backend.catalogo.datos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.miskythanis.backend.catalogo.Disponibilidad;

/**
 * Lo que realmente se vende. El catálogo es dueño de todo menos del stock: la columna
 * {@code stock} es de solo lectura aquí y la cambia únicamente el módulo {@code stock}
 * registrando movimientos.
 */
@Entity
@Table(name = "variante")
public class Variante {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "producto_id", nullable = false)
	private Producto producto;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "sabor_id")
	private Sabor sabor;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "presentacion_id")
	private Presentacion presentacion;

	@Column(nullable = false)
	private String sku;

	@Column(nullable = false)
	private BigDecimal precio;

	/** Solo lectura: nace en 0 (valor por defecto de la tabla) y lo mueve el módulo stock. */
	@Column(insertable = false, updatable = false)
	private int stock;

	@Column(name = "stock_minimo", nullable = false)
	private int stockMinimo;

	@Column(nullable = false)
	private boolean activo;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime actualizadoEn;

	protected Variante() {
	}

	Variante(Producto producto, Sabor sabor, Presentacion presentacion, String sku, BigDecimal precio,
			int stockMinimo, OffsetDateTime ahora) {
		this.producto = producto;
		this.sabor = sabor;
		this.presentacion = presentacion;
		this.sku = sku;
		this.precio = precio;
		this.stockMinimo = stockMinimo;
		this.activo = true;
		this.creadoEn = ahora;
		this.actualizadoEn = ahora;
	}

	public void editar(Sabor sabor, Presentacion presentacion, String sku, BigDecimal precio, int stockMinimo,
			OffsetDateTime ahora) {
		this.sabor = sabor;
		this.presentacion = presentacion;
		this.sku = sku;
		this.precio = precio;
		this.stockMinimo = stockMinimo;
		this.actualizadoEn = ahora;
	}

	public void cambiarActivo(boolean activo, OffsetDateTime ahora) {
		this.activo = activo;
		this.actualizadoEn = ahora;
	}

	/** ¿Se puede vender? Producto, categoría, variante, sabor y presentación deben estar activos. */
	public boolean esVendible() {
		return activo && producto.estaVisible()
				&& (sabor == null || sabor.isActivo())
				&& (presentacion == null || presentacion.isActivo());
	}

	public Disponibilidad disponibilidad() {
		return Disponibilidad.de(stock, stockMinimo);
	}

	/** "Fresa · 1 L", "Fresa", "1 L" o "" si no tiene sabor ni presentación. */
	public String descripcion() {
		var partes = new ArrayList<String>(2);
		if (sabor != null) {
			partes.add(sabor.getNombre());
		}
		if (presentacion != null) {
			partes.add(presentacion.getNombre());
		}
		return String.join(" · ", partes);
	}

	/** Misma combinación de sabor y presentación (ids, contando "sin sabor" o "sin presentación"). */
	boolean mismaCombinacion(Long saborId, Long presentacionId) {
		return Objects.equals(sabor == null ? null : sabor.getId(), saborId)
				&& Objects.equals(presentacion == null ? null : presentacion.getId(), presentacionId);
	}

	public Long getId() {
		return id;
	}

	public Producto getProducto() {
		return producto;
	}

	public Sabor getSabor() {
		return sabor;
	}

	public Presentacion getPresentacion() {
		return presentacion;
	}

	public String getSku() {
		return sku;
	}

	public BigDecimal getPrecio() {
		return precio;
	}

	public int getStock() {
		return stock;
	}

	public int getStockMinimo() {
		return stockMinimo;
	}

	public boolean isActivo() {
		return activo;
	}

}
