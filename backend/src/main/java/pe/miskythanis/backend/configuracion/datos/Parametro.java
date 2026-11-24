package pe.miskythanis.backend.configuracion.datos;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una fila de la tabla {@code configuracion}. */
@Entity
@Table(name = "configuracion")
public class Parametro {

	@Id
	private String clave;

	@Column(nullable = false)
	private String valor;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime actualizadoEn;

	protected Parametro() {
	}

	public Parametro(String clave, String valor, OffsetDateTime actualizadoEn) {
		this.clave = clave;
		this.valor = valor;
		this.actualizadoEn = actualizadoEn;
	}

	public void cambiarValor(String nuevoValor, OffsetDateTime ahora) {
		this.valor = nuevoValor;
		this.actualizadoEn = ahora;
	}

	public String getClave() {
		return clave;
	}

	public String getValor() {
		return valor;
	}

	public OffsetDateTime getActualizadoEn() {
		return actualizadoEn;
	}

}
