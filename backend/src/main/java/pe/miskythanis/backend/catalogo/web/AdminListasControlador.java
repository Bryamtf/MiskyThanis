package pe.miskythanis.backend.catalogo.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.catalogo.ListasMaestras;
import pe.miskythanis.backend.catalogo.VistasAdmin.ActivoSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.CategoriaAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.CategoriaSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.PresentacionAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.PresentacionSolicitud;
import pe.miskythanis.backend.catalogo.VistasAdmin.SaborAdmin;
import pe.miskythanis.backend.catalogo.VistasAdmin.SaborSolicitud;

/** Admin: categorías, sabores y presentaciones. Se listan todas, también las inactivas. */
@RestController
@RequestMapping("/api/v1/admin")
class AdminListasControlador {

	private final ListasMaestras listas;

	AdminListasControlador(ListasMaestras listas) {
		this.listas = listas;
	}

	// --- Categorías ---------------------------------------------------------------

	@GetMapping("/categorias")
	List<CategoriaAdmin> categorias() {
		return listas.categorias();
	}

	@PostMapping("/categorias")
	@ResponseStatus(HttpStatus.CREATED)
	CategoriaAdmin crearCategoria(@Valid @RequestBody CategoriaSolicitud solicitud) {
		return listas.crearCategoria(solicitud);
	}

	@PutMapping("/categorias/{id}")
	CategoriaAdmin editarCategoria(@PathVariable Long id, @Valid @RequestBody CategoriaSolicitud solicitud) {
		return listas.editarCategoria(id, solicitud);
	}

	@PatchMapping("/categorias/{id}/activo")
	CategoriaAdmin activarCategoria(@PathVariable Long id, @Valid @RequestBody ActivoSolicitud solicitud) {
		return listas.activarCategoria(id, solicitud.activo());
	}

	// --- Sabores ------------------------------------------------------------------

	@GetMapping("/sabores")
	List<SaborAdmin> sabores() {
		return listas.sabores();
	}

	@PostMapping("/sabores")
	@ResponseStatus(HttpStatus.CREATED)
	SaborAdmin crearSabor(@Valid @RequestBody SaborSolicitud solicitud) {
		return listas.crearSabor(solicitud);
	}

	@PutMapping("/sabores/{id}")
	SaborAdmin editarSabor(@PathVariable Long id, @Valid @RequestBody SaborSolicitud solicitud) {
		return listas.editarSabor(id, solicitud);
	}

	@PatchMapping("/sabores/{id}/activo")
	SaborAdmin activarSabor(@PathVariable Long id, @Valid @RequestBody ActivoSolicitud solicitud) {
		return listas.activarSabor(id, solicitud.activo());
	}

	// --- Presentaciones -----------------------------------------------------------

	@GetMapping("/presentaciones")
	List<PresentacionAdmin> presentaciones() {
		return listas.presentaciones();
	}

	@PostMapping("/presentaciones")
	@ResponseStatus(HttpStatus.CREATED)
	PresentacionAdmin crearPresentacion(@Valid @RequestBody PresentacionSolicitud solicitud) {
		return listas.crearPresentacion(solicitud);
	}

	@PutMapping("/presentaciones/{id}")
	PresentacionAdmin editarPresentacion(@PathVariable Long id, @Valid @RequestBody PresentacionSolicitud solicitud) {
		return listas.editarPresentacion(id, solicitud);
	}

	@PatchMapping("/presentaciones/{id}/activo")
	PresentacionAdmin activarPresentacion(@PathVariable Long id, @Valid @RequestBody ActivoSolicitud solicitud) {
		return listas.activarPresentacion(id, solicitud.activo());
	}

}
