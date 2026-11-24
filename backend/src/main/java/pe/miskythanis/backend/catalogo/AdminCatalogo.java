package pe.miskythanis.backend.catalogo;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.catalogo.VistasAdmin.ImagenAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoResumenAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.VarianteAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.VarianteSolicitud;
import pe.miskythanis.backend.catalogo.datos.Categoria;
import pe.miskythanis.backend.catalogo.datos.CategoriaRepositorio;
import pe.miskythanis.backend.catalogo.datos.Presentacion;
import pe.miskythanis.backend.catalogo.datos.PresentacionRepositorio;
import pe.miskythanis.backend.catalogo.datos.Producto;
import pe.miskythanis.backend.catalogo.datos.ProductoRepositorio;
import pe.miskythanis.backend.catalogo.datos.Sabor;
import pe.miskythanis.backend.catalogo.datos.SaborRepositorio;
import pe.miskythanis.backend.catalogo.datos.Variante;
import pe.miskythanis.backend.catalogo.datos.VarianteRepositorio;
import pe.miskythanis.backend.catalogo.imagenes.AlmacenImagenes;
import pe.miskythanis.backend.catalogo.imagenes.CodigosImagenes;
import pe.miskythanis.backend.catalogo.imagenes.PropiedadesImagenes;
import pe.miskythanis.backend.catalogo.imagenes.TipoImagen;
import pe.miskythanis.backend.comun.Slugs;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.comun.web.Pagina;

/** Productos, variantes e imágenes desde el panel de admin. */
@Service
@Transactional
public class AdminCatalogo {

	private static final Logger log = LoggerFactory.getLogger(AdminCatalogo.class);
	private static final String PREFIJO_SKU = "YG";
	private static final int LARGO_MAXIMO_SKU = 60;

	private final ProductoRepositorio productos;
	private final VarianteRepositorio variantes;
	private final CategoriaRepositorio categorias;
	private final SaborRepositorio sabores;
	private final PresentacionRepositorio presentaciones;
	private final AlmacenImagenes almacen;
	private final PropiedadesImagenes propiedadesImagenes;
	private final ConversorCatalogo conversor;
	private final TransactionTemplate transaccion;
	private final Clock reloj;

	AdminCatalogo(ProductoRepositorio productos, VarianteRepositorio variantes, CategoriaRepositorio categorias,
			SaborRepositorio sabores, PresentacionRepositorio presentaciones, AlmacenImagenes almacen,
			PropiedadesImagenes propiedadesImagenes, ConversorCatalogo conversor, TransactionTemplate transaccion,
			Clock reloj) {
		this.productos = productos;
		this.variantes = variantes;
		this.categorias = categorias;
		this.sabores = sabores;
		this.presentaciones = presentaciones;
		this.almacen = almacen;
		this.propiedadesImagenes = propiedadesImagenes;
		this.conversor = conversor;
		this.transaccion = transaccion;
		this.reloj = reloj;
	}

	// --- Productos ----------------------------------------------------------------

	@Transactional(readOnly = true)
	public Pagina<ProductoResumenAdmin> listar(Long categoriaId, Boolean activo, String q, Pageable pagina) {
		var patron = StringUtils.hasText(q) ? "%" + q.trim().toLowerCase(Locale.ROOT) + "%" : null;
		return Pagina.de(productos.buscarAdmin(categoriaId, activo, patron, pagina), conversor::resumenAdmin);
	}

	@Transactional(readOnly = true)
	public ProductoAdmin obtener(Long id) {
		return conversor.productoAdmin(producto(id));
	}

	public ProductoAdmin crear(ProductoSolicitud s) {
		var nombre = s.nombre().trim();
		var slug = slugParaCrear(s.slug(), nombre);
		var producto = new Producto(categoriaReferida(s.categoriaId()), nombre, slug, texto(s.descripcion()),
				s.destacado(), ahora());
		return conversor.productoAdmin(productos.save(producto));
	}

	public ProductoAdmin editar(Long id, ProductoSolicitud s) {
		var producto = producto(id);
		var slug = producto.getSlug();
		if (StringUtils.hasText(s.slug()) && !s.slug().equals(slug)) {
			if (productos.existsBySlugAndIdNot(s.slug(), id)) {
				throw slugDuplicado();
			}
			slug = s.slug();
		}
		producto.editar(categoriaReferida(s.categoriaId()), s.nombre().trim(), slug, texto(s.descripcion()),
				s.destacado(), ahora());
		return conversor.productoAdmin(producto);
	}

	public ProductoAdmin activar(Long id, boolean activo) {
		var producto = producto(id);
		producto.cambiarActivo(activo, ahora());
		return conversor.productoAdmin(producto);
	}

	// --- Variantes ----------------------------------------------------------------

	public VarianteAdmin crearVariante(Long productoId, VarianteSolicitud s) {
		var producto = producto(productoId);
		var sabor = saborReferido(s.saborId());
		var presentacion = presentacionReferida(s.presentacionId());
		if (producto.tieneCombinacion(s.saborId(), s.presentacionId(), null)) {
			throw varianteDuplicada();
		}
		var sku = StringUtils.hasText(s.sku()) ? skuLibre(s.sku(), null) : skuGenerado(producto, sabor, presentacion);
		var variante = producto.agregarVariante(sabor, presentacion, sku, s.precio(), s.stockMinimo(), ahora());
		guardarVariante(variante);
		return conversor.varianteAdmin(variante);
	}

	/** Edita todo menos el stock, que solo cambia con movimientos. */
	public VarianteAdmin editarVariante(Long varianteId, VarianteSolicitud s) {
		var variante = variante(varianteId);
		var producto = variante.getProducto();
		var sabor = saborReferido(s.saborId());
		var presentacion = presentacionReferida(s.presentacionId());
		if (producto.tieneCombinacion(s.saborId(), s.presentacionId(), variante)) {
			throw varianteDuplicada();
		}
		var sku = !StringUtils.hasText(s.sku()) ? variante.getSku()
				: s.sku().equals(variante.getSku()) ? variante.getSku() : skuLibre(s.sku(), varianteId);
		variante.editar(sabor, presentacion, sku, s.precio(), s.stockMinimo(), ahora());
		guardarVariante(variante);
		return conversor.varianteAdmin(variante);
	}

	public VarianteAdmin activarVariante(Long varianteId, boolean activo) {
		var variante = variante(varianteId);
		variante.cambiarActivo(activo, ahora());
		return conversor.varianteAdmin(variante);
	}

	// --- Imágenes -----------------------------------------------------------------

	/**
	 * Sube la imagen a Cloudinary fuera de la transacción (puede tardar unos segundos) y
	 * luego la registra. Si el registro falla, la borra de Cloudinary.
	 */
	@Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
	public ImagenAdmin subirImagen(Long productoId, byte[] contenido) {
		if (TipoImagen.detectar(contenido).isEmpty()) {
			throw new ErrorNegocio(HttpStatus.UNSUPPORTED_MEDIA_TYPE, CodigosImagenes.ARCHIVO_NO_PERMITIDO,
					"Solo se aceptan imágenes JPG, PNG o WebP.");
		}
		transaccion.executeWithoutResult(estado -> exigirEspacioParaImagen(producto(productoId)));

		var subida = almacen.subir(contenido);
		try {
			return transaccion.execute(estado -> {
				var producto = producto(productoId);
				exigirEspacioParaImagen(producto);
				var imagen = producto.agregarImagen(subida.url(), subida.publicId());
				productos.flush();
				return new ImagenAdmin(imagen.getId(), conversor.imagen(imagen).url(), conversor.miniatura(imagen),
						imagen.getOrden());
			});
		} catch (RuntimeException e) {
			almacen.borrar(subida.publicId());
			throw e;
		}
	}

	/** La lista debe traer exactamente los ids de las imágenes actuales del producto. */
	public ProductoAdmin ordenarImagenes(Long productoId, java.util.List<Long> ids) {
		var producto = producto(productoId);
		var actuales = producto.getImagenes().stream().map(i -> i.getId()).collect(Collectors.toSet());
		if (ids.size() != actuales.size() || !new HashSet<>(ids).equals(actuales)) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosCatalogo.ORDEN_INVALIDO,
					"Envía todos los ids de las imágenes del producto, sin repetir.");
		}
		producto.ordenarImagenes(ids);
		return conversor.productoAdmin(producto);
	}

	/** Borra la imagen del producto y, después de confirmar en la base de datos, de Cloudinary. */
	@Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
	public void borrarImagen(Long productoId, Long imagenId) {
		var publicId = transaccion.execute(estado -> {
			var producto = producto(productoId);
			var imagen = producto.imagen(imagenId)
					.orElseThrow(() -> new RecursoNoEncontrado("La imagen no existe en este producto."));
			producto.quitarImagen(imagen);
			return imagen.getPublicId();
		});
		almacen.borrar(publicId);
	}

	// --- Apoyo --------------------------------------------------------------------

	private void exigirEspacioParaImagen(Producto producto) {
		var maximo = propiedadesImagenes.maxPorProducto();
		if (producto.getImagenes().size() >= maximo) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosImagenes.LIMITE_IMAGENES,
					"Cada producto admite hasta " + maximo + " imágenes. Borra una para subir otra.");
		}
	}

	private void guardarVariante(Variante variante) {
		try {
			variantes.saveAndFlush(variante);
		} catch (DataIntegrityViolationException e) {
			// Respaldo por si dos peticiones simultáneas pasan las validaciones previas.
			log.debug("Restricción violada al guardar variante", e);
			throw varianteDuplicada();
		}
	}

	private String slugParaCrear(String pedido, String nombre) {
		if (StringUtils.hasText(pedido)) {
			if (productos.existsBySlug(pedido)) {
				throw slugDuplicado();
			}
			return pedido;
		}
		return Slugs.unico(nombre, productos::existsBySlug);
	}

	private String skuLibre(String sku, Long varianteId) {
		var ocupado = varianteId == null ? variantes.existsBySku(sku) : variantes.existsBySkuAndIdNot(sku, varianteId);
		if (ocupado) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosCatalogo.SKU_DUPLICADO, "Ya existe una variante con ese SKU.");
		}
		return sku;
	}

	/** YG-GRIEGO-FRESA-1-L, recortado a 60 caracteres y con sufijo si ya existe. */
	private String skuGenerado(Producto producto, Sabor sabor, Presentacion presentacion) {
		var partes = new StringBuilder(PREFIJO_SKU).append('-').append(Slugs.de(producto.getNombre()));
		if (sabor != null) {
			partes.append('-').append(Slugs.de(sabor.getNombre()));
		}
		if (presentacion != null) {
			partes.append('-').append(Slugs.de(presentacion.getNombre()));
		}
		var base = partes.toString().toUpperCase(Locale.ROOT);
		if (base.length() > LARGO_MAXIMO_SKU - 4) {
			base = base.substring(0, LARGO_MAXIMO_SKU - 4).replaceAll("-+$", "");
		}
		var candidato = base;
		for (int i = 2; variantes.existsBySku(candidato); i++) {
			candidato = base + "-" + i;
		}
		return candidato;
	}

	private Producto producto(Long id) {
		return productos.findById(id).orElseThrow(() -> new RecursoNoEncontrado("El producto no existe."));
	}

	private Variante variante(Long id) {
		return variantes.findById(id).orElseThrow(() -> new RecursoNoEncontrado("La variante no existe."));
	}

	private Categoria categoriaReferida(Long id) {
		return categorias.findById(id).orElseThrow(() -> referenciaInvalida("La categoría elegida no existe."));
	}

	private Sabor saborReferido(Long id) {
		return id == null ? null
				: sabores.findById(id).orElseThrow(() -> referenciaInvalida("El sabor elegido no existe."));
	}

	private Presentacion presentacionReferida(Long id) {
		return id == null ? null
				: presentaciones.findById(id).orElseThrow(() -> referenciaInvalida("La presentación elegida no existe."));
	}

	private static ErrorNegocio referenciaInvalida(String detalle) {
		return new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosCatalogo.REFERENCIA_INVALIDA, detalle);
	}

	private static ErrorNegocio slugDuplicado() {
		return new ErrorNegocio(HttpStatus.CONFLICT, CodigosCatalogo.SLUG_DUPLICADO,
				"Ya existe un producto con ese slug (dirección web).");
	}

	private static ErrorNegocio varianteDuplicada() {
		return new ErrorNegocio(HttpStatus.CONFLICT, CodigosCatalogo.VARIANTE_DUPLICADA,
				"Este producto ya tiene una variante con ese sabor y esa presentación.");
	}

	private static String texto(String valor) {
		return StringUtils.hasText(valor) ? valor.trim() : null;
	}

	private OffsetDateTime ahora() {
		return OffsetDateTime.now(reloj);
	}

}
