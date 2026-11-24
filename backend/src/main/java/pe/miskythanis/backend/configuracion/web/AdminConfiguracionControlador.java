package pe.miskythanis.backend.configuracion.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.configuracion.AjustesTienda;
import pe.miskythanis.backend.configuracion.ConfiguracionTienda;

/** Solo admin (la regla está en SeguridadConfig: /api/v1/admin/**). */
@RestController
@RequestMapping("/api/v1/admin/configuracion")
class AdminConfiguracionControlador {

	private final ConfiguracionTienda configuracion;

	AdminConfiguracionControlador(ConfiguracionTienda configuracion) {
		this.configuracion = configuracion;
	}

	@GetMapping
	AjustesTienda obtener() {
		return configuracion.ajustes();
	}

	@PutMapping
	AjustesTienda actualizar(@Valid @RequestBody AjustesTienda ajustes) {
		return configuracion.actualizar(ajustes);
	}

}
