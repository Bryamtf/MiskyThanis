package pe.miskythanis.backend.catalogo.datos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tamaño o envase: "500 ml", "1 L", "Vaso". */
@Entity
@Table(name = "presentacion")
public class Presentacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nombre;

	@Column(nullable = false)
	private int orden;

	@Column(nullable = false)
	private boolean activo;

	protected Presentacion() {
	}

	public Presentacion(String nombre, int orden) {
		this.nombre = nombre;
		this.orden = orden;
		this.activo = true;
	}

	public void editar(String nombre, int orden) {
		this.nombre = nombre;
		this.orden = orden;
	}

	public void cambiarActivo(boolean activo) {
		this.activo = activo;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public int getOrden() {
		return orden;
	}

	public boolean isActivo() {
		return activo;
	}

}
