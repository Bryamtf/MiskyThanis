package pe.miskythanis.backend.usuarios.seguridad;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.usuarios.PropiedadesAuth;

/**
 * Firma y validación de los tokens de acceso con HMAC-SHA256 y una clave secreta.
 * El mismo backend emite y valida, así que no hace falta un par de claves.
 */
@Configuration
@EnableConfigurationProperties(PropiedadesAuth.class)
class ConfigJwt {

	private static final int BYTES_MINIMOS = 32;

	private final SecretKey clave;

	ConfigJwt(PropiedadesAuth propiedades) {
		if (!StringUtils.hasText(propiedades.jwtSecreto())) {
			throw new IllegalStateException("Falta app.auth.jwt-secreto (variable JWT_SECRETO)");
		}
		var bytes = Base64.getDecoder().decode(propiedades.jwtSecreto().trim());
		if (bytes.length < BYTES_MINIMOS) {
			throw new IllegalStateException("app.auth.jwt-secreto debe tener al menos " + BYTES_MINIMOS
					+ " bytes en Base64 (genera uno con: openssl rand -base64 48)");
		}
		this.clave = new SecretKeySpec(bytes, "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder() {
		return NimbusJwtEncoder.withSecretKey(clave).algorithm(MacAlgorithm.HS256).build();
	}

	@Bean
	JwtDecoder jwtDecoder() {
		var decodificador = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
		decodificador.setJwtValidator(JwtValidators.createDefaultWithIssuer(ClaimsJwt.EMISOR));
		return decodificador;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}
