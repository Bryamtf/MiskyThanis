package pe.miskythanis.backend.pedidos.web;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.comun.web.Paginacion;
import pe.miskythanis.backend.pedidos.MisPedidos;
import pe.miskythanis.backend.pedidos.ServicioPedidos;
import pe.miskythanis.backend.pedidos.VistasPedidos.CancelacionClienteSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.CarritoSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.CarritoValidado;
import pe.miskythanis.backend.pedidos.VistasPedidos.ConsultaRespuesta;
import pe.miskythanis.backend.pedidos.VistasPedidos.ConsultaSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.MiPedidoDetalle;
import pe.miskythanis.backend.pedidos.VistasPedidos.MiPedidoResumen;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoCreado;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.SeguimientoVista;
import pe.miskythanis.backend.usuarios.CookieRenovacion;

/**
 * Rutas de la tienda. Son públicas, pero si llega un token de acceso válido el pedido
 * queda hecho "con sesión". Turnstile y los límites de peticiones llegan en la etapa 5.
 */
@RestController
class PedidosControlador {

	private final ServicioPedidos servicio;
	private final MisPedidos misPedidos;
	private final CookieRenovacion cookie;

	PedidosControlador(ServicioPedidos servicio, MisPedidos misPedidos, CookieRenovacion cookie) {
		this.servicio = servicio;
		this.misPedidos = misPedidos;
		this.cookie = cookie;
	}

	/** Precios, disponibilidad, pedido mínimo y tienda abierta, sin crear nada. */
	@PostMapping("/api/v1/carrito/validar")
	CarritoValidado validarCarrito(@Valid @RequestBody CarritoSolicitud solicitud) {
		return servicio.validarCarrito(solicitud.items());
	}

	/**
	 * Crea el pedido. Si se marcó "Crear mi cuenta", la respuesta trae {@code sesion} y la
	 * cookie de renovación, igual que {@code /auth/registro}.
	 */
	@PostMapping("/api/v1/pedidos")
	ResponseEntity<PedidoCreado> crear(@Valid @RequestBody PedidoSolicitud solicitud, Authentication autenticacion,
			HttpServletRequest peticion) {
		var resultado = servicio.crear(solicitud, ClaimsJwt.usuarioIdOpcional(autenticacion),
				peticion.getRemoteAddr());
		var respuesta = ResponseEntity.status(HttpStatus.CREATED);
		if (resultado.sesion() != null) {
			respuesta.header(HttpHeaders.SET_COOKIE, cookie.crear(resultado.sesion()));
		}
		return respuesta.body(resultado.pedido());
	}

	@GetMapping("/api/v1/pedidos/seguimiento/{token}")
	SeguimientoVista seguimiento(@PathVariable String token) {
		return servicio.seguimiento(token);
	}

	/** Solo mientras está pendiente; después se cancela coordinando por WhatsApp. */
	@PostMapping("/api/v1/pedidos/seguimiento/{token}/cancelar")
	SeguimientoVista cancelar(@PathVariable String token,
			@Valid @RequestBody(required = false) CancelacionClienteSolicitud solicitud) {
		return servicio.cancelarPorCliente(token, solicitud == null ? null : solicitud.motivo());
	}

	@PostMapping("/api/v1/pedidos/consultar")
	ConsultaRespuesta consultar(@Valid @RequestBody ConsultaSolicitud solicitud) {
		return servicio.consultar(solicitud.codigo(), solicitud.telefono());
	}

	// --- Mis pedidos (con sesión) ---------------------------------------------------

	@GetMapping("/api/v1/me/pedidos")
	Pagina<MiPedidoResumen> misPedidos(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return misPedidos.listar(ClaimsJwt.usuarioId(jwt), Paginacion.de(page, size));
	}

	@GetMapping("/api/v1/me/pedidos/{codigo}")
	MiPedidoDetalle miPedido(@AuthenticationPrincipal Jwt jwt, @PathVariable String codigo) {
		return misPedidos.detalle(ClaimsJwt.usuarioId(jwt), codigo);
	}

}
