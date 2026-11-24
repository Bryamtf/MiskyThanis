package pe.miskythanis.backend.catalogo.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pe.miskythanis.backend.catalogo.CatalogoPublico;
import pe.miskythanis.backend.catalogo.VistasPublicas.CategoriaPublica;
import pe.miskythanis.backend.catalogo.VistasPublicas.Filtros;
import pe.miskythanis.backend.catalogo.VistasPublicas.ProductoDetalle;
import pe.miskythanis.backend.catalogo.VistasPublicas.ProductoTarjeta;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.comun.web.Paginacion;

/** Público: catálogo de la tienda. */
@RestController
@RequestMapping("/api/v1/catalogo")
class CatalogoControlador {

	private final CatalogoPublico catalogo;

	CatalogoControlador(CatalogoPublico catalogo) {
		this.catalogo = catalogo;
	}

	@GetMapping("/categorias")
	List<CategoriaPublica> categorias() {
		return catalogo.categorias();
	}

	@GetMapping("/filtros")
	Filtros filtros() {
		return catalogo.filtros();
	}

	/**
	 * @param categoria    slug de categoría
	 * @param sabor        slug de sabor
	 * @param presentacion id de presentación
	 */
	@GetMapping("/productos")
	Pagina<ProductoTarjeta> productos(
			@RequestParam(required = false) String categoria,
			@RequestParam(required = false) String sabor,
			@RequestParam(required = false) Long presentacion,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean destacado,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return catalogo.buscar(categoria, sabor, presentacion, q, destacado, Paginacion.de(page, size));
	}

	@GetMapping("/productos/{slug}")
	ProductoDetalle producto(@PathVariable String slug) {
		return catalogo.detalle(slug);
	}

}
