package pe.miskythanis.backend.notificaciones.envio;

import java.util.List;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/** Producción: envía por la API HTTP de Resend (https://resend.com/docs/api-reference/emails/send-email). */
@Component
@ConditionalOnProperty(name = "app.correo.proveedor", havingValue = "resend")
class EnviadorCorreoResend implements EnviadorCorreo {

	private final RestClient cliente;
	private final String remitente;

	EnviadorCorreoResend(RestClient.Builder builder, PropiedadesCorreo propiedades) {
		if (!StringUtils.hasText(propiedades.resendApiKey())) {
			throw new IllegalStateException("Falta app.correo.resend-api-key (variable RESEND_API_KEY)");
		}
		var fabrica = new SimpleClientHttpRequestFactory();
		fabrica.setConnectTimeout(5_000);
		fabrica.setReadTimeout(10_000);

		this.remitente = propiedades.remitente();
		this.cliente = builder
				.baseUrl("https://api.resend.com")
				.requestFactory(fabrica)
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + propiedades.resendApiKey())
				.build();
	}

	@Override
	public void enviar(long idCorreo, String destinatario, CorreoRenderizado correo) {
		cliente.post()
				.uri("/emails")
				.header("Idempotency-Key", "correo-" + idCorreo)
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of(
						"from", remitente,
						"to", List.of(destinatario),
						"subject", correo.asunto(),
						"html", correo.html(),
						"text", correo.texto()))
				.retrieve()
				.toBodilessEntity();
	}

}
