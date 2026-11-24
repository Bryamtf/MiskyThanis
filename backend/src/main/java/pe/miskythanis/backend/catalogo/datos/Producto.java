package pe.miskythanis.backend.catalogo.datos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "producto")
public class Producto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "categoria_id", nullable = false)
	private Categoria categoria;

	@Column(nullable = false)
	private String nombre;

	@Column(nullable = false)
	private String slug;

	private String descripcion;

	@Column(nullable = false)
	private boolean destacado;

	@Column(nullable = false)
	private boolean activo;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime actualizadoEn;

	@OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("orden ASC, id ASC")
	private List<ProductoImagen> imagenes = new ArrayList<>();

	@OneToMany(mappedBy = "producto", cascade = CascadeType.PERSIST)
	@OrderBy("id ASC")
	private List<Variante> variantes = new ArrayList<>();

	protected Producto() {
	}

	public Producto(Categoria categoria, String nombre, String slug, String descripcion, boolean destacado,
			OffsetDateTime ahora) {
		this.categoria = categoria;
		this.nombre = nombre;
		this.slug = slug;
		this.descripcion = descripcion;
		this.destacado = destacado;
		this.activo = true;
		this.creadoEn = ahora;
		this.actualizadoEn = ahora;
	}

	public void editar(Categoria categoria, String nombre, String slug, String descripcion, boolean destacado,
			OffsetDateTime ahora) {
		this.categoria = categoria;
		this.nombre = nombre;
		this.slug = slug;
		this.descripcion = descripcion;
		this.destacado = destacado;
		this.actualizadoEn = ahora;
	}

	public void cambiarActivo(boolean activo, OffsetDateTime ahora) {
		this.activo = activo;
		this.actualizadoEn = ahora;
	}

	/** El producto y su categoría están activos (sus variantes se revisan aparte). */
	public boolean estaVisible() {
		return activo && categoria.isActivo();
	}

	// --- Imágenes -------------------------------------------------------------

	public ProductoImagen agregarImagen(String url, String publicId) {
		var orden = imagenes.stream().mapToInt(ProductoImagen::getOrden).max().orElse(-1) + 1;
		var imagen = new ProductoImagen(this, url, publicId, orden);
		imagenes.add(imagen);
		return imagen;
	}

	public Optional<ProductoImagen> imagen(Long imagenId) {
		return imagenes.stream().filter(i -> i.getId().equals(imagenId)).findFirst();
	}

	public void quitarImagen(ProductoImagen imagen) {
		imagenes.remove(imagen);
	}

	/** Reordena según la lista de ids recibida (debe contener exactamente las imágenes del producto). */
	public void ordenarImagenes(List<Long> idsEnOrden) {
		for (int i = 0; i < idsEnOrden.size(); i++) {
			var id = idsEnOrden.get(i);
			int orden = i;
			imagen(id).ifPresent(img -> img.cambiarOrden(orden));
		}
		imagenes.sort(Comparator.comparingInt(ProductoImagen::getOrden));
	}

	public Optional<ProductoImagen> imagenPrincipal() {
		return imagenes.stream().min(Comparator.comparingInt(ProductoImagen::getOrden));
	}

	// --- Variantes ------------------------------------------------------------

	public Variante agregarVariante(Sabor sabor, Presentacion presentacion, String sku, BigDecimal precio,
			int stockMinimo, OffsetDateTime ahora) {
		var variante = new Variante(this, sabor, presentacion, sku, precio, stockMinimo, ahora);
		variantes.add(variante);
		return variante;
	}

	/** ¿Otra variante (distinta de {@code excepto}) ya usa esta combinación de sabor y presentación? */
	public boolean tieneCombinacion(Long saborId, Long presentacionId, Variante excepto) {
		return variantes.stream()
				.filter(v -> v != excepto)
				.anyMatch(v -> v.mismaCombinacion(saborId, presentacionId));
	}

	public List<Variante> variantesVendibles() {
		return variantes.stream().filter(Variante::esVendible).toList();
	}

	public Long getId() {
		return id;
	}

	public Categoria getCategoria() {
		return categoria;
	}

	public String getNombre() {
		return nombre;
	}

	public String getSlug() {
		return slug;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public boolean isDestacado() {
		return destacado;
	}

	public boolean isActivo() {
		return activo;
	}

	public OffsetDateTime getCreadoEn() {
		return creadoEn;
	}

	public List<ProductoImagen> getImagenes() {
		return imagenes;
	}

	public List<Variante> getVariantes() {
		return variantes;
	}

}
