package pe.miskythanis.backend.notificaciones.envio;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import pe.miskythanis.backend.notificaciones.datos.CorreoPendiente;
import pe.miskythanis.backend.notificaciones.datos.CorreoPendienteRepositorio;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Vacía la cola de correos. Cada correo se procesa en su propia transacción: si el
 * proveedor falla, se registra el error y se reintenta más tarde sin afectar a los demás.
 */
@Component
class ProcesadorCorreos {

	private static final Logger log = LoggerFactory.getLogger(ProcesadorCorreos.class);
	private static final int MAXIMO_POR_RONDA = 20;
	private static final TypeReference<Map<String, Object>> MAPA = new TypeReference<>() {
	};

	private final CorreoPendienteRepositorio repositorio;
	private final PlantillasCorreo plantillas;
	private final EnviadorCorreo enviador;
	private final PropiedadesCorreo propiedades;
	private final TransactionTemplate transaccion;
	private final JsonMapper json;
	private final Clock reloj;

	ProcesadorCorreos(CorreoPendienteRepositorio repositorio, PlantillasCorreo plantillas, EnviadorCorreo enviador,
			PropiedadesCorreo propiedades, TransactionTemplate transaccion, JsonMapper json, Clock reloj) {
		this.repositorio = repositorio;
		this.plantillas = plantillas;
		this.enviador = enviador;
		this.propiedades = propiedades;
		this.transaccion = transaccion;
		this.json = json;
		this.reloj = reloj;
	}

	@Scheduled(fixedDelayString = "${app.correo.intervalo:PT15S}", initialDelayString = "PT10S")
	void procesarCola() {
		for (int i = 0; i < MAXIMO_POR_RONDA; i++) {
			Boolean habiaCorreo = transaccion.execute(estado -> enviarSiguiente());
			if (!Boolean.TRUE.equals(habiaCorreo)) {
				return;
			}
		}
	}

	private boolean enviarSiguiente() {
		var ahora = OffsetDateTime.now(reloj);
		var pendiente = repositorio.siguienteParaEnviar(ahora);
		if (pendiente.isEmpty()) {
			return false;
		}
		var correo = pendiente.get();
		try {
			var renderizado = plantillas.renderizar(correo.getPlantilla(), json.readValue(correo.getDatos(), MAPA));
			enviador.enviar(correo.getId(), correo.getDestinatario(), renderizado);
			correo.marcarEnviado(ahora);
			log.info("Correo #{} ({}) enviado", correo.getId(), correo.getPlantilla());
		} catch (RuntimeException e) {
			correo.registrarFallo(e.getClass().getSimpleName() + ": " + e.getMessage(), ahora,
					propiedades.maxIntentos());
			if (correo.getEstado() == CorreoPendiente.Estado.FALLIDO) {
				log.error("Correo #{} ({}) FALLIDO tras {} intentos", correo.getId(), correo.getPlantilla(),
						correo.getIntentos(), e);
			} else {
				log.warn("Correo #{} ({}) no se pudo enviar (intento {}); se reintentará: {}", correo.getId(),
						correo.getPlantilla(), correo.getIntentos(), e.getMessage());
			}
		}
		return true;
	}

}
