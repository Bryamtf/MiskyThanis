package pe.miskythanis.backend.notificaciones.envio;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.notificaciones.ColaCorreos;
import pe.miskythanis.backend.notificaciones.PlantillaCorreo;
import pe.miskythanis.backend.notificaciones.datos.CorreoPendiente;
import pe.miskythanis.backend.notificaciones.datos.CorreoPendienteRepositorio;
import tools.jackson.databind.json.JsonMapper;

/** Implementación de la cola sobre la tabla {@code correo_pendiente}. */
@Service
@EnableConfigurationProperties(PropiedadesCorreo.class)
class ColaCorreosBd implements ColaCorreos {

	private final CorreoPendienteRepositorio repositorio;
	private final JsonMapper json;
	private final Clock reloj;

	ColaCorreosBd(CorreoPendienteRepositorio repositorio, JsonMapper json, Clock reloj) {
		this.repositorio = repositorio;
		this.json = json;
		this.reloj = reloj;
	}

	@Override
	@Transactional
	public void encolar(String destinatario, PlantillaCorreo plantilla, Map<String, Object> datos) {
		repositorio.save(new CorreoPendiente(destinatario, plantilla, json.writeValueAsString(datos),
				OffsetDateTime.now(reloj)));
	}

}
