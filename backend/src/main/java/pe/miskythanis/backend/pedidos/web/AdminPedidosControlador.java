package pe.miskythanis.backend.pedidos.web;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.pedidos.AdminPedidos;
import pe.miskythanis.backend.pedidos.EstadoPedido;
import pe.miskythanis.backend.pedidos.VistasPedidos.CancelacionAdminSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.FiltroPedidos;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoDetalleAdmin;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoResumenAdmin;

/** Solo admin (la regla está en SeguridadConfig: /api/v1/admin/**). */
@RestController
@RequestMapping("/api/v1/admin/pedidos")
class AdminPedidosControlador {

	private final AdminPedidos admin;

	AdminPedidosControlador(AdminPedidos admin) {
		this.admin = admin;
	}

	/**
	 * @param desde día inicial en hora de Lima ({@code 2026-11-28}), incluido
	 * @param hasta día final en hora de Lima, incluido
	 * @param q     código, celular o nombre
	 */
	@GetMapping
	Pagina<PedidoResumenAdmin> listar(
			@RequestParam(required = false) EstadoPedido estado,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Long clienteId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return admin.listar(new FiltroPedidos(estado, desde, hasta, q, clienteId), page, size);
	}

	@GetMapping("/{id}")
	PedidoDetalleAdmin detalle(@PathVariable Long id) {
		return admin.detalle(id);
	}

	@PostMapping("/{id}/confirmar")
	PedidoDetalleAdmin confirmar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return admin.confirmar(id, ClaimsJwt.usuarioId(jwt));
	}

	@PostMapping("/{id}/en-camino")
	PedidoDetalleAdmin enCamino(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return admin.marcarEnCamino(id, ClaimsJwt.usuarioId(jwt));
	}

	@PostMapping("/{id}/entregar")
	PedidoDetalleAdmin entregar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return admin.entregar(id, ClaimsJwt.usuarioId(jwt));
	}

	@PostMapping("/{id}/cancelar")
	PedidoDetalleAdmin cancelar(@PathVariable Long id, @Valid @RequestBody CancelacionAdminSolicitud solicitud,
			@AuthenticationPrincipal Jwt jwt) {
		return admin.cancelar(id, solicitud, ClaimsJwt.usuarioId(jwt));
	}

}
