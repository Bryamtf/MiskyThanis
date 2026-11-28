package pe.miskythanis.backend.configuracion.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.configuracion.Distritos;
import pe.miskythanis.backend.configuracion.Distritos.ActivoSolicitud;
import pe.miskythanis.backend.configuracion.Distritos.DistritoSolicitud;
import pe.miskythanis.backend.configuracion.Distritos.DistritoVista;

/** {@code GET /distritos} es público; lo demás es solo admin ({@code /admin/**}). */
@RestController
class DistritosControlador {

	private final Distritos distritos;

	DistritosControlador(Distritos distritos) {
		this.distritos = distritos;
	}

	/** Solo los activos: la lista del checkout. */
	@GetMapping("/api/v1/distritos")
	List<DistritoVista> activos() {
		return distritos.activos();
	}

	@GetMapping("/api/v1/admin/distritos")
	List<DistritoVista> todos() {
		return distritos.todos();
	}

	@PostMapping("/api/v1/admin/distritos")
	@ResponseStatus(HttpStatus.CREATED)
	DistritoVista crear(@Valid @RequestBody DistritoSolicitud solicitud) {
		return distritos.crear(solicitud);
	}

	@PutMapping("/api/v1/admin/distritos/{id}")
	DistritoVista renombrar(@PathVariable Long id, @Valid @RequestBody DistritoSolicitud solicitud) {
		return distritos.renombrar(id, solicitud);
	}

	@PatchMapping("/api/v1/admin/distritos/{id}/activo")
	DistritoVista cambiarActivo(@PathVariable Long id, @Valid @RequestBody ActivoSolicitud solicitud) {
		return distritos.cambiarActivo(id, solicitud.activo());
	}

}
