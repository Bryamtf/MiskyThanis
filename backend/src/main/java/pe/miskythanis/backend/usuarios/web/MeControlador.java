package pe.miskythanis.backend.usuarios.web;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.usuarios.CookieRenovacion;
import pe.miskythanis.backend.usuarios.PerfilUsuario;
import pe.miskythanis.backend.usuarios.ServicioCuenta;
import pe.miskythanis.backend.usuarios.web.DtosAuth.CambiarNombreSolicitud;
import pe.miskythanis.backend.usuarios.web.DtosAuth.CambiarPasswordSolicitud;
import pe.miskythanis.backend.usuarios.SesionRespuesta;

/**
 * Cuenta del usuario logueado (cliente o admin). Los pedidos ({@code /me/pedidos}) están en el
 * módulo de pedidos; el contacto y la dirección ({@code /me/contacto}, {@code /me/direccion}), en clientes.
 */
@RestController
@RequestMapping("/api/v1/me")
class MeControlador {

	private final ServicioCuenta cuentas;
	private final CookieRenovacion cookie;

	MeControlador(ServicioCuenta cuentas, CookieRenovacion cookie) {
		this.cuentas = cuentas;
		this.cookie = cookie;
	}

	@GetMapping
	PerfilUsuario perfil(@AuthenticationPrincipal Jwt jwt) {
		return cuentas.perfil(ClaimsJwt.usuarioId(jwt));
	}

	/** Solo el nombre: el correo y el celular los cambia el admin en la fase 1. */
	@PatchMapping
	PerfilUsuario cambiarNombre(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CambiarNombreSolicitud solicitud) {
		return cuentas.cambiarNombre(ClaimsJwt.usuarioId(jwt), solicitud.nombre());
	}

	/** Cierra las demás sesiones y entrega una nueva para este dispositivo. */
	@PutMapping("/password")
	ResponseEntity<SesionRespuesta> cambiarPassword(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody CambiarPasswordSolicitud solicitud) {
		var sesion = cuentas.cambiarPassword(ClaimsJwt.usuarioId(jwt), solicitud.actual(), solicitud.nueva());
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, cookie.crear(sesion))
				.body(SesionRespuesta.de(sesion));
	}

}
