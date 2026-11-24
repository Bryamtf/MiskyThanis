package pe.miskythanis.backend.catalogo;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.catalogo.VistasAdmin.CategoriaAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.CategoriaSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.PresentacionAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.PresentacionSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.SaborAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.SaborSolicitud;
import pe.miskythanis.backend.catalogo.datos.Categoria;
import pe.miskythanis.backend.catalogo.datos.CategoriaRepositorio;
import pe.miskythanis.backend.catalogo.datos.Presentacion;
import pe.miskythanis.backend.catalogo.datos.PresentacionRepositorio;
import pe.miskythanis.backend.catalogo.datos.Sabor;
import pe.miskythanis.backend.catalogo.datos.SaborRepositorio;
import pe.miskythanis.backend.comun.Slugs;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;

/**
 * Categorías, sabores y presentaciones (solo admin). Nada se borra: se desactiva.
 * Al renombrar, el slug se regenera del nombre nuevo.
 */
@Service
@Transactional
public class ListasMaestras {

	private final CategoriaRepositorio categorias;
	private final SaborRepositorio sabores;
	private final PresentacionRepositorio presentaciones;
	private final ConversorCatalogo conversor;

	ListasMaestras(CategoriaRepositorio categorias, SaborRepositorio sabores, PresentacionRepositorio presentaciones,
			ConversorCatalogo conversor) {
		this.categorias = categorias;
		this.sabores = sabores;
		this.presentaciones = presentaciones;
		this.conversor = conversor;
	}

	// --- Categorías ---------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<CategoriaAdmin> categorias() {
		return categorias.findAllByOrderByOrdenAscNombreAsc().stream().map(conversor::categoriaAdmin).toList();
	}

	public CategoriaAdmin crearCategoria(CategoriaSolicitud s) {
		var nombre = s.nombre().trim();
		if (categorias.existsByNombreIgnoreCase(nombre)) {
			throw nombreDuplicado("una categoría");
		}
		var categoria = new Categoria(nombre, Slugs.unico(nombre, categorias::existsBySlug), orden(s.orden()));
		return conversor.categoriaAdmin(categorias.save(categoria));
	}

	public CategoriaAdmin editarCategoria(Long id, CategoriaSolicitud s) {
		var categoria = categoria(id);
		var nombre = s.nombre().trim();
		if (categorias.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
			throw nombreDuplicado("una categoría");
		}
		var slug = Slugs.de(nombre).equals(categoria.getSlug()) ? categoria.getSlug()
				: Slugs.unico(nombre, categorias::existsBySlug);
		categoria.editar(nombre, slug, orden(s.orden()));
		return conversor.categoriaAdmin(categoria);
	}

	public CategoriaAdmin activarCategoria(Long id, boolean activo) {
		var categoria = categoria(id);
		categoria.cambiarActivo(activo);
		return conversor.categoriaAdmin(categoria);
	}

	// --- Sabores ------------------------------------------------------------------

	@Transactional(readOnly = true)
	public List<SaborAdmin> sabores() {
		return sabores.findAllByOrderByNombreAsc().stream().map(conversor::saborAdmin).toList();
	}

	public SaborAdmin crearSabor(SaborSolicitud s) {
		var nombre = s.nombre().trim();
		if (sabores.existsByNombreIgnoreCase(nombre)) {
			throw nombreDuplicado("un sabor");
		}
		return conversor.saborAdmin(sabores.save(new Sabor(nombre, Slugs.unico(nombre, sabores::existsBySlug))));
	}

	public SaborAdmin editarSabor(Long id, SaborSolicitud s) {
		var sabor = sabor(id);
		var nombre = s.nombre().trim();
		if (sabores.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
			throw nombreDuplicado("un sabor");
		}
		var slug = Slugs.de(nombre).equals(sabor.getSlug()) ? sabor.getSlug()
				: Slugs.unico(nombre, sabores::existsBySlug);
		sabor.editar(nombre, slug);
		return conversor.saborAdmin(sabor);
	}

	public SaborAdmin activarSabor(Long id, boolean activo) {
		var sabor = sabor(id);
		sabor.cambiarActivo(activo);
		return conversor.saborAdmin(sabor);
	}

	// --- Presentaciones -----------------------------------------------------------

	@Transactional(readOnly = true)
	public List<PresentacionAdmin> presentaciones() {
		return presentaciones.findAllByOrderByOrdenAscNombreAsc().stream().map(conversor::presentacionAdmin).toList();
	}

	public PresentacionAdmin crearPresentacion(PresentacionSolicitud s) {
		var nombre = s.nombre().trim();
		if (presentaciones.existsByNombreIgnoreCase(nombre)) {
			throw nombreDuplicado("una presentación");
		}
		return conversor.presentacionAdmin(presentaciones.save(new Presentacion(nombre, orden(s.orden()))));
	}

	public PresentacionAdmin editarPresentacion(Long id, PresentacionSolicitud s) {
		var presentacion = presentacion(id);
		var nombre = s.nombre().trim();
		if (presentaciones.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
			throw nombreDuplicado("una presentación");
		}
		presentacion.editar(nombre, orden(s.orden()));
		return conversor.presentacionAdmin(presentacion);
	}

	public PresentacionAdmin activarPresentacion(Long id, boolean activo) {
		var presentacion = presentacion(id);
		presentacion.cambiarActivo(activo);
		return conversor.presentacionAdmin(presentacion);
	}

	// --- Apoyo --------------------------------------------------------------------

	private Categoria categoria(Long id) {
		return categorias.findById(id).orElseThrow(() -> new RecursoNoEncontrado("La categoría no existe."));
	}

	private Sabor sabor(Long id) {
		return sabores.findById(id).orElseThrow(() -> new RecursoNoEncontrado("El sabor no existe."));
	}

	private Presentacion presentacion(Long id) {
		return presentaciones.findById(id).orElseThrow(() -> new RecursoNoEncontrado("La presentación no existe."));
	}

	private static int orden(Integer orden) {
		return orden == null ? 0 : orden;
	}

	private static ErrorNegocio nombreDuplicado(String que) {
		return new ErrorNegocio(HttpStatus.CONFLICT, CodigosCatalogo.NOMBRE_DUPLICADO,
				"Ya existe " + que + " con ese nombre.");
	}

}
