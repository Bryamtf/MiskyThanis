package pe.miskythanis.backend.catalogo.datos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sabor")
public class Sabor {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nombre;

	@Column(nullable = false)
	private String slug;

	@Column(nullable = false)
	private boolean activo;

	protected Sabor() {
	}

	public Sabor(String nombre, String slug) {
		this.nombre = nombre;
		this.slug = slug;
		this.activo = true;
	}

	public void editar(String nombre, String slug) {
		this.nombre = nombre;
		this.slug = slug;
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

	public String getSlug() {
		return slug;
	}

	public boolean isActivo() {
		return activo;
	}

}
