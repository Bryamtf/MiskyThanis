package pe.miskythanis.backend.configuracion.web;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.miskythanis.backend.configuracion.ConfiguracionTienda;
import pe.miskythanis.backend.configuracion.EstadoTienda;
import pe.miskythanis.backend.comun.web.Nulable;

@RestController
@RequestMapping("/api/v1/tienda")
class TiendaControlador {

	private final ConfiguracionTienda configuracion;

	TiendaControlador(ConfiguracionTienda configuracion) {
		this.configuracion = configuracion;
	}

	/** Público: el frontend lo usa para mostrar "Abierto" o "Abrimos mañana a las 9:00". */
	@GetMapping("/estado")
	EstadoTiendaRespuesta estado() {
		var estado = configuracion.estadoActual();
		return new EstadoTiendaRespuesta(
				estado.abierta(),
				estado.motivo(),
				estado.cierraA(),
				estado.proximaApertura(),
				configuracion.ajustes().pedidoMinimo());
	}

	record EstadoTiendaRespuesta(
			boolean abierta,
			EstadoTienda.Motivo motivo,
			@Nulable OffsetDateTime cierraA,
			@Nulable OffsetDateTime proximaApertura,
			BigDecimal pedidoMinimo) {
	}

}
