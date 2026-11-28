package pe.miskythanis.backend.clientes.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.miskythanis.backend.clientes.AdminClientes;
import pe.miskythanis.backend.clientes.Clientes;
import pe.miskythanis.backend.clientes.VistasClientes.CambioTelefonoSolicitud;
import pe.miskythanis.backend.clientes.VistasClientes.ClienteDetalleAdmin;
import pe.miskythanis.backend.clientes.VistasClientes.EdicionClienteSolicitud;
import pe.miskythanis.backend.clientes.VistasClientes.ClienteResumenAdmin;
import pe.miskythanis.backend.clientes.VistasClientes.ContactoCuenta;
import pe.miskythanis.backend.clientes.VistasClientes.DireccionSolicitud;
import pe.miskythanis.backend.clientes.VistasClientes.OrdenClientes;
import pe.miskythanis.backend.comun.seguridad.ClaimsJwt;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.comun.web.Paginacion;

/**
 * {@code /me/...}: el cliente logueado. {@code /admin/clientes}: solo admin. Los pedidos
 * de un cliente se piden con {@code GET /admin/pedidos?clienteId=}.
 */
@RestController
class ClientesControlador {

	private final Clientes clientes;
	private final AdminClientes admin;

	ClientesControlador(Clientes clientes, AdminClientes admin) {
		this.clientes = clientes;
		this.admin = admin;
	}

	/** Para precargar el checkout: celular de la cuenta (no editable), nombre y dirección. */
	@GetMapping("/api/v1/me/contacto")
	ContactoCuenta contacto(@AuthenticationPrincipal Jwt jwt) {
		return clientes.contactoDe(ClaimsJwt.usuarioId(jwt));
	}

	@PutMapping("/api/v1/me/direccion")
	ContactoCuenta guardarDireccion(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody DireccionSolicitud solicitud) {
		return clientes.guardarDireccion(ClaimsJwt.usuarioId(jwt), solicitud);
	}

	// --- Admin --------------------------------------------------------------------

	/**
	 * @param orden    ULTIMO_PEDIDO (por defecto), GASTO, PEDIDOS o FRECUENCIA
	 * @param dormidos solo los que llevan más del doble de su frecuencia sin pedir
	 */
	@GetMapping("/api/v1/admin/clientes")
	Pagina<ClienteResumenAdmin> listar(@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "ULTIMO_PEDIDO") OrdenClientes orden,
			@RequestParam(defaultValue = "false") boolean dormidos,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return admin.listar(q, orden, dormidos, Paginacion.de(page, size));
	}

	@GetMapping("/api/v1/admin/clientes/{id}")
	ClienteDetalleAdmin detalle(@PathVariable Long id) {
		return admin.detalle(id);
	}

	@PutMapping("/api/v1/admin/clientes/{id}")
	ClienteDetalleAdmin editar(@PathVariable Long id, @Valid @RequestBody EdicionClienteSolicitud edicion) {
		return admin.editar(id, edicion);
	}

	@PutMapping("/api/v1/admin/clientes/{id}/telefono")
	ClienteDetalleAdmin cambiarTelefono(@PathVariable Long id,
			@Valid @RequestBody CambioTelefonoSolicitud solicitud) {
		return admin.cambiarTelefono(id, solicitud);
	}

}
