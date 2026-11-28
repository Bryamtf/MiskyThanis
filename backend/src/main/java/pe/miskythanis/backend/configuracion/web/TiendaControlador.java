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

	/**
	 * Público: el frontend lo usa para mostrar "Abierto" o "Abrimos mañana a las 9:00", el
	 * pedido mínimo y el WhatsApp de la tienda (null mientras el admin no lo configure).
	 */
	@GetMapping("/estado")
	EstadoTiendaRespuesta estado() {
		var estado = configuracion.estadoActual();
		var ajustes = configuracion.ajustes();
		var whatsapp = ajustes.whatsappTienda();
		return new EstadoTiendaRespuesta(
				estado.abierta(),
				estado.motivo(),
				estado.cierraA(),
				estado.proximaApertura(),
				ajustes.pedidoMinimo(),
				whatsapp == null || whatsapp.isBlank() ? null : whatsapp);
	}

	record EstadoTiendaRespuesta(
			boolean abierta,
			EstadoTienda.Motivo motivo,
			@Nulable OffsetDateTime cierraA,
			@Nulable OffsetDateTime proximaApertura,
			BigDecimal pedidoMinimo,
			@Nulable String whatsappTienda) {
	}

}
