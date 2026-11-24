package pe.miskythanis.backend.usuarios;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.usuarios.datos.TipoToken;
import pe.miskythanis.backend.usuarios.datos.TokenUsuarioRepositorio;
import pe.miskythanis.backend.usuarios.datos.Usuario;
import pe.miskythanis.backend.usuarios.datos.UsuarioRepositorio;
import pe.miskythanis.backend.usuarios.seguridad.Sesiones;
import pe.miskythanis.backend.usuarios.seguridad.TokensSeguros;

/** Registro, inicio y cierre de sesión, y renovación del token. */
@Service
@Transactional
public class ServicioAutenticacion {

	private static final Logger log = LoggerFactory.getLogger(ServicioAutenticacion.class);

	/**
	 * Si un token de renovación ya usado vuelve a llegar dentro de este margen, se asume
	 * que son dos pestañas renovando a la vez y solo se rechaza. Pasado el margen se
	 * asume robo y se cierran todas las sesiones del usuario.
	 */
	private static final Duration GRACIA_REUSO = Duration.ofSeconds(30);

	private final UsuarioRepositorio usuarios;
	private final TokenUsuarioRepositorio tokens;
	private final PasswordEncoder passwords;
	private final Sesiones sesiones;
	private final CorreosDeCuenta correos;
	private final ApplicationEventPublisher eventos;
	private final PropiedadesAuth propiedades;
	private final Clock reloj;

	/** Hash real para comparar cuando el correo no existe, y que la respuesta tarde lo mismo. */
	private final String hashFicticio;

	ServicioAutenticacion(UsuarioRepositorio usuarios, TokenUsuarioRepositorio tokens, PasswordEncoder passwords,
			Sesiones sesiones, CorreosDeCuenta correos, ApplicationEventPublisher eventos,
			PropiedadesAuth propiedades, Clock reloj) {
		this.usuarios = usuarios;
		this.tokens = tokens;
		this.passwords = passwords;
		this.sesiones = sesiones;
		this.correos = correos;
		this.eventos = eventos;
		this.propiedades = propiedades;
		this.reloj = reloj;
		this.hashFicticio = passwords.encode(TokensSeguros.generar());
	}

	/** Crea una cuenta de cliente, envía el correo de verificación y deja la sesión abierta. */
	public SesionEmitida registrar(NuevaCuenta cuenta) {
		var email = Emails.normalizar(cuenta.email());
		if (usuarios.existsByEmail(email)) {
			throw emailYaRegistrado();
		}
		var usuario = new Usuario(cuenta.nombre().trim(), email, passwords.encode(cuenta.password()), Rol.CLIENTE,
				OffsetDateTime.now(reloj));
		try {
			usuarios.saveAndFlush(usuario);
		} catch (DataIntegrityViolationException e) {
			throw emailYaRegistrado(); // dos registros simultáneos con el mismo correo
		}
		correos.enviarVerificacion(usuario);
		eventos.publishEvent(new UsuarioRegistrado(usuario.getId(), usuario.getNombre(), email, cuenta.telefono()));
		return sesiones.abrir(usuario);
	}

	/**
	 * Inicia sesión. Los intentos fallidos se guardan aunque se lance el error, por eso
	 * no se revierte la transacción ante {@link ErrorNegocio}.
	 */
	@Transactional(noRollbackFor = ErrorNegocio.class)
	public SesionEmitida iniciarSesion(String emailIngresado, String password) {
		var ahora = OffsetDateTime.now(reloj);
		var usuario = usuarios.findByEmail(Emails.normalizar(emailIngresado)).orElse(null);
		if (usuario == null) {
			passwords.matches(password, hashFicticio);
			throw credencialesInvalidas();
		}
		if (usuario.estaBloqueado(ahora)) {
			throw cuentaBloqueada(usuario);
		}
		if (!passwords.matches(password, usuario.getPasswordHash())) {
			usuario.registrarLoginFallido(ahora, propiedades.maxIntentosLogin(), propiedades.duracionBloqueo());
			if (usuario.estaBloqueado(ahora)) {
				log.warn("Cuenta {} bloqueada temporalmente por intentos fallidos", usuario.getId());
				throw cuentaBloqueada(usuario);
			}
			throw credencialesInvalidas();
		}
		if (!usuario.isActivo()) {
			throw new ErrorNegocio(HttpStatus.FORBIDDEN, CodigosUsuarios.CUENTA_DESACTIVADA,
					"Tu cuenta está desactivada. Escríbenos por WhatsApp si crees que es un error.");
		}
		usuario.registrarLoginExitoso(ahora);
		return sesiones.abrir(usuario);
	}

	/** Cambia un token de renovación válido por una sesión nueva (rotación). */
	@Transactional(noRollbackFor = ErrorNegocio.class)
	public SesionEmitida renovar(String tokenRenovacion) {
		if (tokenRenovacion == null || tokenRenovacion.isBlank()) {
			throw sesionInvalida();
		}
		var token = tokens.findByTokenHashAndTipo(TokensSeguros.hash(tokenRenovacion), TipoToken.REFRESH)
				.orElseThrow(ServicioAutenticacion::sesionInvalida);
		var ahora = OffsetDateTime.now(reloj);
		var usuario = token.getUsuario();

		if (token.getUsadoEn() != null) {
			if (token.getUsadoEn().isBefore(ahora.minus(GRACIA_REUSO))) {
				log.warn("Token de renovación reutilizado para el usuario {}: se cierran todas sus sesiones",
						usuario.getId());
				sesiones.cerrarTodas(usuario.getId());
			}
			throw sesionInvalida();
		}
		if (token.expirado(ahora) || !usuario.isActivo()) {
			throw sesionInvalida();
		}
		token.marcarUsado(ahora);
		return sesiones.abrir(usuario);
	}

	/** Revoca el token de renovación de este dispositivo. No falla si ya no era válido. */
	public void cerrarSesion(String tokenRenovacion) {
		if (tokenRenovacion == null || tokenRenovacion.isBlank()) {
			return;
		}
		tokens.findByTokenHashAndTipo(TokensSeguros.hash(tokenRenovacion), TipoToken.REFRESH)
				.ifPresent(t -> t.marcarUsado(OffsetDateTime.now(reloj)));
	}

	private static ErrorNegocio emailYaRegistrado() {
		return new ErrorNegocio(HttpStatus.CONFLICT, CodigosUsuarios.EMAIL_YA_REGISTRADO,
				"Ya existe una cuenta con ese correo. Inicia sesión para continuar.");
	}

	private static ErrorNegocio credencialesInvalidas() {
		return new ErrorNegocio(HttpStatus.UNAUTHORIZED, CodigosUsuarios.CREDENCIALES_INVALIDAS,
				"El correo o la contraseña no son correctos.");
	}

	private static ErrorNegocio cuentaBloqueada(Usuario usuario) {
		return new ErrorNegocio(HttpStatus.LOCKED, CodigosUsuarios.CUENTA_BLOQUEADA,
				"Demasiados intentos fallidos. Vuelve a intentarlo en unos minutos o restablece tu contraseña.")
				.con("bloqueadaHasta", usuario.getBloqueadoHasta());
	}

	private static ErrorNegocio sesionInvalida() {
		return new ErrorNegocio(HttpStatus.UNAUTHORIZED, CodigosUsuarios.SESION_INVALIDA,
				"Tu sesión expiró. Vuelve a iniciar sesión.");
	}

}
