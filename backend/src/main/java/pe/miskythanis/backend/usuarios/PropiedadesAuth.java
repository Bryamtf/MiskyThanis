package pe.miskythanis.backend.usuarios;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Propiedades de autenticación (prefijo {@code app.auth}).
 *
 * @param jwtSecreto           clave HMAC en Base64, de al menos 32 bytes (variable JWT_SECRETO en producción)
 * @param duracionAcceso       vida del token de acceso
 * @param duracionRefresh      vida del token de renovación (la cookie)
 * @param duracionVerificacion vida del enlace para verificar el correo
 * @param duracionReset        vida del enlace para restablecer la contraseña
 * @param maxIntentosLogin     intentos fallidos seguidos antes del bloqueo temporal
 * @param duracionBloqueo      cuánto dura el bloqueo temporal
 * @param cookieSegura         {@code Secure} en la cookie; false solo en desarrollo (http://localhost)
 * @param admin                datos del administrador que se crea al arrancar si no existe ninguno
 */
@ConfigurationProperties("app.auth")
public record PropiedadesAuth(
		String jwtSecreto,
		@DefaultValue("PT15M") Duration duracionAcceso,
		@DefaultValue("P30D") Duration duracionRefresh,
		@DefaultValue("PT24H") Duration duracionVerificacion,
		@DefaultValue("PT30M") Duration duracionReset,
		@DefaultValue("5") int maxIntentosLogin,
		@DefaultValue("PT15M") Duration duracionBloqueo,
		@DefaultValue("true") boolean cookieSegura,
		@DefaultValue Admin admin) {

	public record Admin(String nombre, String email, String password) {
	}

}
