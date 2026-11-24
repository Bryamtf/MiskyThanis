package pe.miskythanis.backend.usuarios;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.stereotype.Component;

import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.notificaciones.ColaCorreos;
import pe.miskythanis.backend.notificaciones.PlantillaCorreo;
import pe.miskythanis.backend.usuarios.datos.TipoToken;
import pe.miskythanis.backend.usuarios.datos.TokenUsuario;
import pe.miskythanis.backend.usuarios.datos.TokenUsuarioRepositorio;
import pe.miskythanis.backend.usuarios.datos.Usuario;
import pe.miskythanis.backend.usuarios.seguridad.TokensSeguros;

/**
 * Crea los tokens de los enlaces que llegan por correo y deja el correo en la cola.
 * Cada enlace nuevo invalida los anteriores del mismo tipo.
 */
@Component
class CorreosDeCuenta {

	private final TokenUsuarioRepositorio tokens;
	private final ColaCorreos correos;
	private final PropiedadesAuth auth;
	private final PropiedadesApp app;
	private final Clock reloj;

	CorreosDeCuenta(TokenUsuarioRepositorio tokens, ColaCorreos correos, PropiedadesAuth auth, PropiedadesApp app,
			Clock reloj) {
		this.tokens = tokens;
		this.correos = correos;
		this.auth = auth;
		this.app = app;
		this.reloj = reloj;
	}

	void enviarVerificacion(Usuario usuario) {
		var token = nuevoToken(usuario, TipoToken.VERIFICACION_EMAIL, auth.duracionVerificacion());
		correos.encolar(usuario.getEmail(), PlantillaCorreo.VERIFICACION_EMAIL, Map.of(
				"nombre", usuario.getNombre(),
				"enlace", app.enlaceFrontend("/verificar-email?token=" + token),
				"horasValidez", auth.duracionVerificacion().toHours()));
	}

	void enviarRestablecimiento(Usuario usuario) {
		var token = nuevoToken(usuario, TipoToken.RESET_PASSWORD, auth.duracionReset());
		correos.encolar(usuario.getEmail(), PlantillaCorreo.RESET_PASSWORD, Map.of(
				"nombre", usuario.getNombre(),
				"enlace", app.enlaceFrontend("/restablecer-password?token=" + token),
				"minutosValidez", auth.duracionReset().toMinutes()));
	}

	private String nuevoToken(Usuario usuario, TipoToken tipo, java.time.Duration vigencia) {
		var ahora = OffsetDateTime.now(reloj);
		tokens.invalidarVigentes(usuario.getId(), tipo, ahora);
		var token = TokensSeguros.generar();
		tokens.save(new TokenUsuario(usuario, tipo, TokensSeguros.hash(token), ahora.plus(vigencia), ahora));
		return token;
	}

}
