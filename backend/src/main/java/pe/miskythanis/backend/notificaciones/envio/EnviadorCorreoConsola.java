package pe.miskythanis.backend.notificaciones.envio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Desarrollo: no envía nada, escribe el correo en el log (incluido el enlace). */
@Component
@ConditionalOnProperty(name = "app.correo.proveedor", havingValue = "consola", matchIfMissing = true)
class EnviadorCorreoConsola implements EnviadorCorreo {

	private static final Logger log = LoggerFactory.getLogger(EnviadorCorreoConsola.class);

	@Override
	public void enviar(long idCorreo, String destinatario, CorreoRenderizado correo) {
		log.info("""

				========== CORREO #{} (no enviado: proveedor consola) ==========
				Para:   {}
				Asunto: {}

				{}
				================================================================""",
				idCorreo, destinatario, correo.asunto(), correo.texto());
	}

}
