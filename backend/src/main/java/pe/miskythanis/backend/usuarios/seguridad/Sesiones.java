package pe.miskythanis.backend.usuarios.seguridad;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.usuarios.PerfilUsuario;
import pe.miskythanis.backend.usuarios.PropiedadesAuth;
import pe.miskythanis.backend.usuarios.SesionEmitida;
import pe.miskythanis.backend.usuarios.datos.TipoToken;
import pe.miskythanis.backend.usuarios.datos.TokenUsuario;
import pe.miskythanis.backend.usuarios.datos.TokenUsuarioRepositorio;
import pe.miskythanis.backend.usuarios.datos.Usuario;

/** Abre y cierra sesiones: emite el token de acceso (JWT) y el de renovación (cookie). */
@Component
public class Sesiones {

	private final JwtEncoder jwt;
	private final TokenUsuarioRepositorio tokens;
	private final PropiedadesAuth propiedades;
	private final Clock reloj;

	Sesiones(JwtEncoder jwt, TokenUsuarioRepositorio tokens, PropiedadesAuth propiedades, Clock reloj) {
		this.jwt = jwt;
		this.tokens = tokens;
		this.propiedades = propiedades;
		this.reloj = reloj;
	}

	/** Debe llamarse dentro de una transacción (guarda el token de renovación). */
	public SesionEmitida abrir(Usuario usuario) {
		var ahora = reloj.instant();
		var accesoExpira = ahora.plus(propiedades.duracionAcceso());
		var claims = JwtClaimsSet.builder()
				.issuer(ClaimsJwt.EMISOR)
				.subject(usuario.getId().toString())
				.issuedAt(ahora)
				.expiresAt(accesoExpira)
				.claim(ClaimsJwt.ROL, usuario.getRol().name())
				.claim(ClaimsJwt.EMAIL, usuario.getEmail())
				.build();
		var tokenAcceso = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();

		var ahoraOffset = OffsetDateTime.now(reloj);
		var renovacionExpira = ahoraOffset.plus(propiedades.duracionRefresh());
		var tokenRenovacion = TokensSeguros.generar();
		tokens.save(new TokenUsuario(usuario, TipoToken.REFRESH, TokensSeguros.hash(tokenRenovacion),
				renovacionExpira, ahoraOffset));

		return new SesionEmitida(tokenAcceso, accesoExpira.atOffset(ZoneOffset.UTC), tokenRenovacion,
				renovacionExpira, perfil(usuario));
	}

	/** Revoca todas las sesiones (tokens de renovación) del usuario. */
	public void cerrarTodas(Long usuarioId) {
		tokens.invalidarVigentes(usuarioId, TipoToken.REFRESH, OffsetDateTime.now(reloj));
	}

	public static PerfilUsuario perfil(Usuario usuario) {
		return new PerfilUsuario(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRol(),
				usuario.isEmailVerificado());
	}

}
