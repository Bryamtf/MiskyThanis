package pe.miskythanis.backend.notificaciones.envio;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Propiedades del envío de correos (prefijo {@code app.correo}).
 *
 * @param proveedor     {@code consola} (desarrollo: el correo se escribe en el log) o {@code resend}
 * @param remitente     por ejemplo {@code Misky Thani's <hola@dominio>}; el dominio debe estar verificado en Resend
 * @param resendApiKey  clave de la API de Resend (solo con proveedor resend)
 * @param maxIntentos   intentos antes de marcar el correo como FALLIDO
 * @param intervalo     cada cuánto se revisa la cola
 */
@ConfigurationProperties("app.correo")
public record PropiedadesCorreo(
		@DefaultValue("consola") String proveedor,
		@DefaultValue("Misky Thani's <no-responder@localhost>") String remitente,
		String resendApiKey,
		@DefaultValue("5") int maxIntentos,
		@DefaultValue("PT15S") Duration intervalo) {
}
