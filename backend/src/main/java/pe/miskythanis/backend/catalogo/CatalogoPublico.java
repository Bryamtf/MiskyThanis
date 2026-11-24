package pe.miskythanis.backend.catalogo;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.catalogo.VistasPublicas.CategoriaPublica;
import pe.miskythanis.backend.catalogo.VistasPublicas.Filtros;
import pe.miskythanis.backend.catalogo.VistasPublicas.ProductoDetalle;
import pe.miskythanis.backend.catalogo.VistasPublicas.ProductoTarjeta;
import pe.miskythanis.backend.catalogo.datos.CategoriaRepositorio;
import pe.miskythanis.backend.catalogo.datos.Producto;
import pe.miskythanis.backend.catalogo.datos.ProductoRepositorio;
import pe.miskythanis.backend.catalogo.datos.VarianteRepositorio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.comun.web.Pagina;

/** Lo que ve cualquier visitante de la tienda: solo lo activo y con algo a la venta. */
@Service
@Transactional(readOnly = true)
public class CatalogoPublico {

	private static final int LARGO_MAXIMO_BUSQUEDA = 60;

	private final ProductoRepositorio productos;
	private final VarianteRepositorio variantes;
	private final CategoriaRepositorio categorias;
	private final ConversorCatalogo conversor;

	CatalogoPublico(ProductoRepositorio productos, VarianteRepositorio variantes, CategoriaRepositorio categorias,
			ConversorCatalogo conversor) {
		this.productos = productos;
		this.variantes = variantes;
		this.categorias = categorias;
		this.conversor = conversor;
	}

	public List<CategoriaPublica> categorias() {
		return categorias.findByActivoTrueOrderByOrdenAscNombreAsc().stream()
				.map(conversor::categoriaPublica).toList();
	}

	public Filtros filtros() {
		return new Filtros(
				categorias(),
				variantes.saboresEnVenta().stream().map(conversor::saborPublico).toList(),
				variantes.presentacionesEnVenta().stream().map(conversor::presentacionPublica).toList());
	}

	/**
	 * @param categoria    slug de la categoría
	 * @param sabor        slug del sabor
	 * @param presentacion id de la presentación
	 * @param q            texto a buscar en nombre y descripción, sin importar tildes ni mayúsculas
	 * @param pagina       sin orden: el orden es fijo (destacados primero, luego por nombre)
	 */
	public Pagina<ProductoTarjeta> buscar(String categoria, String sabor, Long presentacion, String q,
			Boolean destacado, Pageable pagina) {
		var ids = productos.buscarVisibles(vacioANulo(categoria), vacioANulo(sabor), presentacion, patron(q),
				destacado, pagina);

		// Se cargan los productos de la página y se devuelven en el mismo orden que los ids.
		var porId = productos.findByIdIn(ids.getContent()).stream()
				.collect(Collectors.toMap(Producto::getId, Function.identity()));
		var tarjetas = ids.getContent().stream()
				.map(porId::get)
				.filter(p -> p != null && !p.variantesVendibles().isEmpty())
				.map(conversor::tarjeta)
				.toList();
		return Pagina.de(new PageImpl<>(tarjetas, ids.getPageable(), ids.getTotalElements()));
	}

	public ProductoDetalle detalle(String slug) {
		return productos.findBySlug(slug)
				.filter(p -> p.estaVisible() && !p.variantesVendibles().isEmpty())
				.map(conversor::detalle)
				.orElseThrow(() -> new RecursoNoEncontrado("Este producto no existe o ya no está a la venta."));
	}

	/** "Limón 50%" → "%limon 50\%%": minúsculas, sin tildes y con los comodines de LIKE escapados. */
	static String patron(String q) {
		if (!StringUtils.hasText(q)) {
			return null;
		}
		var texto = q.trim();
		if (texto.length() > LARGO_MAXIMO_BUSQUEDA) {
			texto = texto.substring(0, LARGO_MAXIMO_BUSQUEDA);
		}
		texto = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
		texto = texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		return "%" + texto + "%";
	}

	private static String vacioANulo(String valor) {
		return StringUtils.hasText(valor) ? valor.trim() : null;
	}

}
