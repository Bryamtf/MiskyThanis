package pe.miskythanis.backend.catalogo.web;

import java.io.IOException;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import pe.miskythanis.backend.catalogo.AdminCatalogo;
import pe.miskythanis.backend.catalogo.VistasAdmin.ActivoSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.ImagenAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.OrdenImagenesSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoResumenAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.ProductoSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.VarianteAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.VarianteSolicitud;
import pe.miskythanis.backend.catalogo.imagenes.CodigosImagenes;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.comun.web.Paginacion;

/** Admin: productos, sus variantes y sus imágenes. */
@RestController
@RequestMapping("/api/v1/admin")
class AdminProductosControlador {

	private final AdminCatalogo catalogo;

	AdminProductosControlador(AdminCatalogo catalogo) {
		this.catalogo = catalogo;
	}

	// --- Productos ----------------------------------------------------------------

	@GetMapping("/productos")
	Pagina<ProductoResumenAdmin> listar(
			@RequestParam(required = false) Long categoriaId,
			@RequestParam(required = false) Boolean activo,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return catalogo.listar(categoriaId, activo, q, Paginacion.de(page, size, Sort.by("nombre", "id")));
	}

	@GetMapping("/productos/{id}")
	ProductoAdmin obtener(@PathVariable Long id) {
		return catalogo.obtener(id);
	}

	@PostMapping("/productos")
	@ResponseStatus(HttpStatus.CREATED)
	ProductoAdmin crear(@Valid @RequestBody ProductoSolicitud solicitud) {
		return catalogo.crear(solicitud);
	}

	@PutMapping("/productos/{id}")
	ProductoAdmin editar(@PathVariable Long id, @Valid @RequestBody ProductoSolicitud solicitud) {
		return catalogo.editar(id, solicitud);
	}

	@PatchMapping("/productos/{id}/activo")
	ProductoAdmin activar(@PathVariable Long id, @Valid @RequestBody ActivoSolicitud solicitud) {
		return catalogo.activar(id, solicitud.activo());
	}

	// --- Imágenes -----------------------------------------------------------------

	/** Formulario multipart con el campo {@code archivo} (JPG, PNG o WebP de hasta 5 MB). */
	@PostMapping(value = "/productos/{id}/imagenes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	ImagenAdmin subirImagen(@PathVariable Long id, @RequestPart("archivo") MultipartFile archivo) throws IOException {
		if (archivo.isEmpty()) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosImagenes.ARCHIVO_NO_PERMITIDO, "El archivo está vacío.");
		}
		return catalogo.subirImagen(id, archivo.getBytes());
	}

	@PutMapping("/productos/{id}/imagenes/orden")
	ProductoAdmin ordenarImagenes(@PathVariable Long id, @Valid @RequestBody OrdenImagenesSolicitud solicitud) {
		return catalogo.ordenarImagenes(id, solicitud.ids());
	}

	@DeleteMapping("/productos/{id}/imagenes/{imagenId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrarImagen(@PathVariable Long id, @PathVariable Long imagenId) {
		catalogo.borrarImagen(id, imagenId);
	}

	// --- Variantes ----------------------------------------------------------------

	@PostMapping("/productos/{id}/variantes")
	@ResponseStatus(HttpStatus.CREATED)
	VarianteAdmin crearVariante(@PathVariable Long id, @Valid @RequestBody VarianteSolicitud solicitud) {
		return catalogo.crearVariante(id, solicitud);
	}

	/** No permite cambiar el stock: para eso está POST /admin/variantes/{id}/stock. */
	@PutMapping("/variantes/{id}")
	VarianteAdmin editarVariante(@PathVariable Long id, @Valid @RequestBody VarianteSolicitud solicitud) {
		return catalogo.editarVariante(id, solicitud);
	}

	@PatchMapping("/variantes/{id}/activo")
	VarianteAdmin activarVariante(@PathVariable Long id, @Valid @RequestBody ActivoSolicitud solicitud) {
		return catalogo.activarVariante(id, solicitud.activo());
	}

}
