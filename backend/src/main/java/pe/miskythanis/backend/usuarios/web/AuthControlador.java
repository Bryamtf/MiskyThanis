package pe.miskythanis.backend.usuarios.web;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.usuarios.CodigosUsuarios;
import pe.miskythanis.backend.usuarios.NuevaCuenta;
import pe.miskythanis.backend.usuarios.ServicioAutenticacion;
import pe.miskythanis.backend.usuarios.ServicioCuenta;
import pe.miskythanis.backend.usuarios.SesionEmitida;
import pe.miskythanis.backend.usuarios.web.DtosAuth.EmailSolicitud;
import pe.miskythanis.backend.usuarios.web.DtosAuth.LoginSolicitud;
import pe.miskythanis.backend.usuarios.web.DtosAuth.RegistroSolicitud;
import pe.miskythanis.backend.usuarios.web.DtosAuth.RestablecerSolicitud;
import pe.miskythanis.backend.usuarios.web.DtosAuth.SesionRespuesta;
import pe.miskythanis.backend.usuarios.web.DtosAuth.TokenSolicitud;

/** Rutas públicas de autenticación. Turnstile y límites de peticiones llegan en la etapa 5. */
@RestController
@RequestMapping("/api/v1/auth")
class AuthControlador {

	private final ServicioAutenticacion autenticacion;
	private final ServicioCuenta cuentas;
	private final CookieRenovacion cookie;
	private final PropiedadesApp app;

	AuthControlador(ServicioAutenticacion autenticacion, ServicioCuenta cuentas, CookieRenovacion cookie,
			PropiedadesApp app) {
		this.autenticacion = autenticacion;
		this.cuentas = cuentas;
		this.cookie = cookie;
		this.app = app;
	}

	@PostMapping("/registro")
	ResponseEntity<SesionRespuesta> registro(@Valid @RequestBody RegistroSolicitud solicitud) {
		var sesion = autenticacion.registrar(new NuevaCuenta(solicitud.nombre(), solicitud.email(),
				solicitud.password(), solicitud.telefono()));
		return conSesion(HttpStatus.CREATED, sesion);
	}

	@PostMapping("/login")
	ResponseEntity<SesionRespuesta> login(@Valid @RequestBody LoginSolicitud solicitud) {
		return conSesion(HttpStatus.OK, autenticacion.iniciarSesion(solicitud.email(), solicitud.password()));
	}

	/** Usa la cookie, así que exige que la petición venga del dominio de la tienda (anti-CSRF). */
	@PostMapping("/refresh")
	ResponseEntity<SesionRespuesta> refresh(
			@CookieValue(name = CookieRenovacion.NOMBRE, required = false) String token,
			@RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origen) {
		exigirOrigenDeLaTienda(origen);
		return conSesion(HttpStatus.OK, autenticacion.renovar(token));
	}

	@PostMapping("/logout")
	ResponseEntity<Void> logout(
			@CookieValue(name = CookieRenovacion.NOMBRE, required = false) String token,
			@RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origen) {
		exigirOrigenDeLaTienda(origen);
		autenticacion.cerrarSesion(token);
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.borrar()).build();
	}

	@PostMapping("/verificar-email")
	ResponseEntity<Void> verificarEmail(@Valid @RequestBody TokenSolicitud solicitud) {
		cuentas.verificarEmail(solicitud.token());
		return ResponseEntity.noContent().build();
	}

	/** Responde 202 siempre, exista o no la cuenta. */
	@PostMapping("/reenviar-verificacion")
	ResponseEntity<Void> reenviarVerificacion(@Valid @RequestBody EmailSolicitud solicitud) {
		cuentas.reenviarVerificacion(solicitud.email());
		return ResponseEntity.accepted().build();
	}

	/** Responde 202 siempre, exista o no la cuenta. */
	@PostMapping("/olvide-password")
	ResponseEntity<Void> olvidePassword(@Valid @RequestBody EmailSolicitud solicitud) {
		cuentas.solicitarRestablecimiento(solicitud.email());
		return ResponseEntity.accepted().build();
	}

	@PostMapping("/restablecer-password")
	ResponseEntity<Void> restablecerPassword(@Valid @RequestBody RestablecerSolicitud solicitud) {
		cuentas.restablecerPassword(solicitud.token(), solicitud.password());
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.borrar()).build();
	}

	private ResponseEntity<SesionRespuesta> conSesion(HttpStatus estado, SesionEmitida sesion) {
		return ResponseEntity.status(estado)
				.header(HttpHeaders.SET_COOKIE, cookie.crear(sesion.tokenRenovacion(), sesion.renovacionExpira()))
				.body(SesionRespuesta.de(sesion));
	}

	private void exigirOrigenDeLaTienda(String origen) {
		if (!app.origenPermitido(origen)) {
			throw new ErrorNegocio(HttpStatus.FORBIDDEN, CodigosUsuarios.ORIGEN_NO_PERMITIDO,
					"La petición no viene de la tienda.");
		}
	}

}
