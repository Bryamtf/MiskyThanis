package pe.miskythanis.backend.usuarios;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.usuarios.datos.TipoToken;
import pe.miskythanis.backend.usuarios.datos.TokenUsuario;
import pe.miskythanis.backend.usuarios.datos.TokenUsuarioRepositorio;
import pe.miskythanis.backend.usuarios.datos.Usuario;
import pe.miskythanis.backend.usuarios.datos.UsuarioRepositorio;
import pe.miskythanis.backend.usuarios.seguridad.Sesiones;
import pe.miskythanis.backend.usuarios.seguridad.TokensSeguros;

/** Datos de la cuenta, verificación de correo y contraseña. */
@Service
@Transactional
public class ServicioCuenta {

	private final UsuarioRepositorio usuarios;
	private final TokenUsuarioRepositorio tokens;
	private final PasswordEncoder passwords;
	private final Sesiones sesiones;
	private final CorreosDeCuenta correos;
	private final ApplicationEventPublisher eventos;
	private final Clock reloj;

	ServicioCuenta(UsuarioRepositorio usuarios, TokenUsuarioRepositorio tokens, PasswordEncoder passwords,
			Sesiones sesiones, CorreosDeCuenta correos, ApplicationEventPublisher eventos, Clock reloj) {
		this.usuarios = usuarios;
		this.tokens = tokens;
		this.passwords = passwords;
		this.sesiones = sesiones;
		this.correos = correos;
		this.eventos = eventos;
		this.reloj = reloj;
	}

	@Transactional(readOnly = true)
	public PerfilUsuario perfil(Long usuarioId) {
		return Sesiones.perfil(buscar(usuarioId));
	}

	/** Correos de los administradores activos, para avisarles de cada pedido nuevo. */
	@Transactional(readOnly = true)
	public java.util.List<String> correosDeAdministradores() {
		return usuarios.correosDeAdministradores();
	}

	public PerfilUsuario cambiarNombre(Long usuarioId, String nombre) {
		var usuario = buscar(usuarioId);
		usuario.cambiarNombre(nombre.trim(), OffsetDateTime.now(reloj));
		eventos.publishEvent(new NombreCambiado(usuarioId, usuario.getNombre()));
		return Sesiones.perfil(usuario);
	}

	/**
	 * Cambia la contraseña conociendo la actual. Cierra las demás sesiones y devuelve
	 * una sesión nueva para este dispositivo.
	 */
	public SesionEmitida cambiarPassword(Long usuarioId, String actual, String nueva) {
		var usuario = buscar(usuarioId);
		if (!passwords.matches(actual, usuario.getPasswordHash())) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosUsuarios.PASSWORD_ACTUAL_INCORRECTA,
					"La contraseña actual no es correcta.");
		}
		usuario.cambiarPassword(passwords.encode(nueva), OffsetDateTime.now(reloj));
		sesiones.cerrarTodas(usuarioId);
		return sesiones.abrir(usuario);
	}

	public void verificarEmail(String token) {
		var registro = tokenVigente(token, TipoToken.VERIFICACION_EMAIL);
		var ahora = OffsetDateTime.now(reloj);
		registro.marcarUsado(ahora);
		registro.getUsuario().marcarEmailVerificado(ahora);
	}

	/** Siempre termina sin error, exista o no el correo, para no revelar qué correos tienen cuenta. */
	public void reenviarVerificacion(String email) {
		usuarios.findByEmail(Emails.normalizar(email))
				.filter(u -> u.isActivo() && !u.isEmailVerificado())
				.ifPresent(correos::enviarVerificacion);
	}

	/** Siempre termina sin error, exista o no el correo. */
	public void solicitarRestablecimiento(String email) {
		usuarios.findByEmail(Emails.normalizar(email))
				.filter(Usuario::isActivo)
				.ifPresent(correos::enviarRestablecimiento);
	}

	/**
	 * Restablece la contraseña con el enlace del correo. Como prueba que el usuario es
	 * dueño del correo, también lo marca como verificado. Cierra todas las sesiones.
	 */
	public void restablecerPassword(String token, String nueva) {
		var registro = tokenVigente(token, TipoToken.RESET_PASSWORD);
		var usuario = registro.getUsuario();
		var ahora = OffsetDateTime.now(reloj);
		registro.marcarUsado(ahora);
		usuario.cambiarPassword(passwords.encode(nueva), ahora);
		usuario.marcarEmailVerificado(ahora);
		sesiones.cerrarTodas(usuario.getId());
	}

	private TokenUsuario tokenVigente(String token, TipoToken tipo) {
		var ahora = OffsetDateTime.now(reloj);
		return tokens.findByTokenHashAndTipo(TokensSeguros.hash(token), tipo)
				.filter(t -> t.vigente(ahora) && t.getUsuario().isActivo())
				.orElseThrow(() -> new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosUsuarios.TOKEN_INVALIDO,
						"El enlace no es válido o ya venció. Pide uno nuevo."));
	}

	private Usuario buscar(Long usuarioId) {
		return usuarios.findById(usuarioId)
				.orElseThrow(() -> new RecursoNoEncontrado("La cuenta no existe."));
	}

}
