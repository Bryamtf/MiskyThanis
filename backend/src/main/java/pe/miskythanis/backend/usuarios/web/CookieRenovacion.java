package pe.miskythanis.backend.usuarios.web;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import pe.miskythanis.backend.usuarios.PropiedadesAuth;

/**
 * Cookie con el token de renovación. {@code HttpOnly} (JavaScript no la puede leer),
 * {@code SameSite=Strict} y limitada a las rutas {@code /api/v1/auth}: no viaja en
 * ninguna otra petición.
 */
@Component
class CookieRenovacion {

	static final String NOMBRE = "mt_refresh";
	private static final String RUTA = "/api/v1/auth";

	private final PropiedadesAuth propiedades;
	private final Clock reloj;

	CookieRenovacion(PropiedadesAuth propiedades, Clock reloj) {
		this.propiedades = propiedades;
		this.reloj = reloj;
	}

	String crear(String token, OffsetDateTime expira) {
		return base(token).maxAge(Duration.between(OffsetDateTime.now(reloj), expira)).build().toString();
	}

	String borrar() {
		return base("").maxAge(Duration.ZERO).build().toString();
	}

	private ResponseCookie.ResponseCookieBuilder base(String valor) {
		return ResponseCookie.from(NOMBRE, valor)
				.httpOnly(true)
				.secure(propiedades.cookieSegura())
				.sameSite("Strict")
				.path(RUTA);
	}

}
