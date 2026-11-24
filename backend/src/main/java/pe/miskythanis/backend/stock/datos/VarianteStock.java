package pe.miskythanis.backend.stock.datos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Vista del módulo stock sobre la tabla {@code variante}: solo puede cambiar
 * {@code stock}. El resto de la variante es del catálogo y aquí es de solo lectura.
 * {@code version} hace que dos cambios simultáneos no se pisen.
 */
@Entity(name = "VarianteStock")
@Table(name = "variante")
public class VarianteStock {

	@Id
	private Long id;

	@Column(nullable = false)
	private int stock;

	@Column(name = "stock_minimo", insertable = false, updatable = false)
	private int stockMinimo;

	@Column(insertable = false, updatable = false)
	private boolean activo;

	@Version
	private long version;

	protected VarianteStock() {
	}

	/** Aplica una variación; quien llama ya validó que el resultado no sea negativo. */
	public int aplicar(int cantidad) {
		var resultado = stock + cantidad;
		if (resultado < 0) {
			throw new IllegalStateException("El stock de la variante " + id + " quedaría negativo");
		}
		stock = resultado;
		return stock;
	}

	public Long getId() {
		return id;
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
