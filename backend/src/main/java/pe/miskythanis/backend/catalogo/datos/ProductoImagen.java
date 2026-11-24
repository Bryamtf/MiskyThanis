package pe.miskythanis.backend.catalogo.datos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "producto_imagen")
public class ProductoImagen {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "producto_id", nullable = false)
	private Producto producto;

	/** URL original en Cloudinary; las versiones optimizadas se arman con el public_id. */
	@Column(nullable = false)
	private String url;

	@Column(name = "public_id", nullable = false)
	private String publicId;

	@Column(nullable = false)
	private int orden;

	protected ProductoImagen() {
	}

	ProductoImagen(Producto producto, String url, String publicId, int orden) {
		this.producto = producto;
		this.url = url;
		this.publicId = publicId;
		this.orden = orden;
	}

	void cambiarOrden(int orden) {
		this.orden = orden;
	}

	public Long getId() {
		return id;
	}

	public String getUrl() {
		return url;
	}

	public String getPublicId() {
		return publicId;
	}

	public int getOrden() {
		return orden;
	}

}
