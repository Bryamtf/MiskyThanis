package pe.miskythanis.backend.comun.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

/** Contrato del token de acceso, compartido entre quien lo emite (usuarios) y quien lo valida. */
public final class ClaimsJwt {

	/** Quién emite los tokens. */
	public static final String EMISOR = "misky-thanis";

	/** Rol del usuario: {@code ADMIN} o {@code CLIENTE}. */
	public static final String ROL = "rol";

	/** Correo del usuario (solo informativo; la identidad es el {@code sub}). */
	public static final String EMAIL = "email";

	private ClaimsJwt() {
	}

	/** Id del usuario autenticado (el {@code sub} del token). */
	public static Long usuarioId(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}

	/** Id del usuario autenticado, o {@code null} si la petición es anónima. */
	public static Long usuarioIdOpcional(Authentication autenticacion) {
		if (autenticacion != null && autenticacion.getPrincipal() instanceof Jwt jwt) {
			return usuarioId(jwt);
		}
		return null;
	}

}
