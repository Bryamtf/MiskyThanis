package pe.miskythanis.backend.comun.antispam;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import pe.miskythanis.backend.comun.error.CodigosError;
import pe.miskythanis.backend.comun.error.ErrorNegocio;

/**
 * Trampas para bots, sin servicios externos (reemplazan a Turnstile):
 * <ul>
 * <li><b>Campo trampa:</b> el formulario tiene un campo oculto que una persona no ve. Si
 * llega lleno en {@value #ENCABEZADO_TRAMPA}, lo llenó un bot.</li>
 * <li><b>Tiempo mínimo:</b> el frontend pide un token al abrir el formulario
 * ({@code GET /antispam/formulario}) y lo manda en {@value #ENCABEZADO_TOKEN}. El token
 * lleva la hora firmada por el backend, así que no se puede falsificar. Si el formulario
 * se envía antes del tiempo mínimo, no lo llenó una persona.</li>
 * </ul>
 * El rechazo es siempre el mismo {@code SOLICITUD_RECHAZADA}: no le dice al bot qué lo delató.
 */
@Component
public class FormularioAntispam {

	public static final String ENCABEZADO_TOKEN = "X-Formulario";
	public static final String ENCABEZADO_TRAMPA = "X-Sitio-Web";

	private static final Logger log = LoggerFactory.getLogger(FormularioAntispam.class);
	private static final String ALGORITMO = "HmacSHA256";

	private final PropiedadesAntispam propiedades;
	private final Clock reloj;
	private final SecretKeySpec clave;

	FormularioAntispam(PropiedadesAntispam propiedades, Clock reloj) {
		this.propiedades = propiedades;
		this.reloj = reloj;
		if (propiedades.activo() && (propiedades.secreto() == null || propiedades.secreto().length() < 32)) {
			throw new IllegalStateException("app.antispam.secreto debe tener al menos 32 caracteres");
		}
		var secreto = propiedades.secreto() == null ? "sin-secreto-antispam-desactivado" : propiedades.secreto();
		this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), ALGORITMO);
	}

	/** Token del formulario: {@code <milisegundos>.<firma>}. */
	public record TokenFormulario(String token, OffsetDateTime expiraEn) {
	}

	public TokenFormulario emitir() {
		var ahora = Instant.now(reloj);
		var momento = Long.toString(ahora.toEpochMilli());
		return new TokenFormulario(momento + "." + firmar(momento),
				ahora.plus(propiedades.vigenciaFormulario()).atOffset(ZoneOffset.UTC));
	}

	/** Solo el campo trampa: para el login, que el gestor de contraseñas llena y envía al instante. */
	public void verificarTrampa(HttpServletRequest peticion) {
		if (propiedades.activo() && StringUtils.hasText(peticion.getHeader(ENCABEZADO_TRAMPA))) {
			throw rechazar("campo trampa lleno", peticion);
		}
	}

	/** Campo trampa y tiempo mínimo con el token del formulario. */
	public void verificarFormulario(HttpServletRequest peticion) {
		if (!propiedades.activo()) {
			return;
		}
		verificarTrampa(peticion);
		var token = peticion.getHeader(ENCABEZADO_TOKEN);
		var punto = token == null ? -1 : token.indexOf('.');
		if (punto <= 0) {
			throw rechazar("sin token de formulario", peticion);
		}
		var momento = token.substring(0, punto);
		if (!MessageDigest.isEqual(firmar(momento).getBytes(StandardCharsets.UTF_8),
				token.substring(punto + 1).getBytes(StandardCharsets.UTF_8))) {
			throw rechazar("firma inválida", peticion);
		}
		long emitido;
		try {
			emitido = Long.parseLong(momento);
		} catch (NumberFormatException e) {
			throw rechazar("token mal formado", peticion);
		}
		var edad = Instant.now(reloj).toEpochMilli() - emitido;
		if (edad < propiedades.tiempoMinimo().toMillis()) {
			throw rechazar("enviado demasiado rápido (" + edad + " ms)", peticion);
		}
		if (edad > propiedades.vigenciaFormulario().toMillis()) {
			throw rechazar("token vencido", peticion);
		}
	}

	private String firmar(String momento) {
		try {
			var mac = Mac.getInstance(ALGORITMO);
			mac.init(clave);
			return Base64.getUrlEncoder().withoutPadding()
					.encodeToString(mac.doFinal(momento.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException | InvalidKeyException e) {
			throw new IllegalStateException("No se pudo firmar el token del formulario", e);
		}
	}

	private static ErrorNegocio rechazar(String razon, HttpServletRequest peticion) {
		log.info("Formulario rechazado por anti-spam ({}) en {} desde {}", razon, peticion.getRequestURI(),
				peticion.getRemoteAddr());
		return new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosError.SOLICITUD_RECHAZADA,
				"No pudimos procesar el formulario. Recarga la página e inténtalo de nuevo.");
	}

}
