package pe.miskythanis.backend.clientes;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.clientes.VistasClientes.ClienteInfo;
import pe.miskythanis.backend.clientes.VistasClientes.ContactoCuenta;
import pe.miskythanis.backend.clientes.VistasClientes.DatosContacto;
import pe.miskythanis.backend.clientes.VistasClientes.DireccionSolicitud;
import pe.miskythanis.backend.clientes.datos.Cliente;
import pe.miskythanis.backend.clientes.datos.ClienteRepositorio;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.configuracion.Distritos;

/**
 * API pública del módulo de clientes. Aplica las reglas de identidad: un pedido de
 * invitado nunca modifica los datos de un cliente, y un historial solo se une a una
 * cuenta cuando el admin confirma un pedido hecho con esa sesión.
 */
@Service
@Transactional
public class Clientes {

	private final ClienteRepositorio repositorio;
	private final Distritos distritos;
	private final Clock reloj;

	Clientes(ClienteRepositorio repositorio, Distritos distritos, Clock reloj) {
		this.repositorio = repositorio;
		this.distritos = distritos;
		this.reloj = reloj;
	}

	// --- Para pedidos ---------------------------------------------------------------

	/**
	 * Cliente de un pedido hecho sin cuenta enlazada, buscado por celular. Si no existe se
	 * crea con los datos del pedido; si ya existe, sus datos no se tocan.
	 *
	 * @return el id del cliente
	 */
	public Long paraPedido(DatosContacto datos) {
		repositorio.crearSiNoExiste(datos.telefono(), datos.nombre(), datos.distritoId(),
				vacioANull(datos.direccion()), vacioANull(datos.referencia()), OffsetDateTime.now(reloj));
		return repositorio.findByTelefono(datos.telefono())
				.map(Cliente::getId)
				.orElseThrow(() -> new IllegalStateException("No se pudo crear el cliente " + datos.telefono()));
	}

	/** El cliente enlazado a la cuenta, o el invitado que espera unirse a ella. */
	@Transactional(readOnly = true)
	public Optional<ClienteInfo> deCuenta(Long usuarioId) {
		return repositorio.deCuenta(usuarioId).map(Clientes::info);
	}

	/** Solo el cliente ya enlazado a la cuenta (no el que espera la unión). */
	@Transactional(readOnly = true)
	public Optional<Long> enlazadoA(Long usuarioId) {
		return repositorio.findByUsuarioId(usuarioId).map(Cliente::getId);
	}

	@Transactional(readOnly = true)
	public ClienteInfo buscar(Long id) {
		return repositorio.findById(id).map(Clientes::info)
				.orElseThrow(() -> new RecursoNoEncontrado("El cliente no existe."));
	}

	/** Para los pedidos indicados: clienteId → cuenta que espera la unión (solo los que tienen una). */
	@Transactional(readOnly = true)
	public Map<Long, Long> unionesPendientes(Collection<Long> clienteIds) {
		if (clienteIds.isEmpty()) {
			return Map.of();
		}
		return repositorio.findByIdIn(clienteIds).stream()
				.filter(c -> c.getUsuarioPendienteId() != null)
				.collect(Collectors.toMap(Cliente::getId, Cliente::getUsuarioPendienteId));
	}

	public void registrarPedido(Long clienteId, OffsetDateTime cuando) {
		repositorio.findById(clienteId).ifPresent(c -> c.registrarPedido(cuando));
	}

	/**
	 * El admin confirmó un pedido: eso prueba que el WhatsApp llegó desde ese celular.
	 * <ul>
	 * <li>Si el pedido se hizo con la sesión de la cuenta que espera la unión, se enlaza la
	 * cuenta y el historial de invitado pasa a ser suyo.</li>
	 * <li>Si el cliente es invitado y el pedido también, se actualizan sus datos con los
	 * del pedido.</li>
	 * <li>Si es el pedido del dueño y aún no tiene dirección guardada, se toma la del pedido.</li>
	 * </ul>
	 *
	 * @return {@code true} si se unió el historial a una cuenta
	 */
	public boolean alConfirmarPedido(Long clienteId, Long usuarioIdDelPedido, DatosContacto datos) {
		var cliente = repositorio.bloquear(clienteId)
				.orElseThrow(() -> new IllegalStateException("El cliente " + clienteId + " no existe"));
		var ahora = OffsetDateTime.now(reloj);
		if (usuarioIdDelPedido != null && usuarioIdDelPedido.equals(cliente.getUsuarioPendienteId())) {
			cliente.enlazarCuenta(usuarioIdDelPedido, ahora);
			return true;
		}
		if (cliente.esInvitado() && usuarioIdDelPedido == null) {
			cliente.actualizarDatos(datos.nombre(), datos.distritoId(),
					StringUtils.hasText(datos.direccion()) ? datos.direccion().trim() : cliente.getDireccion(),
					StringUtils.hasText(datos.referencia()) ? datos.referencia().trim() : cliente.getReferencia(),
					ahora);
		} else if (!cliente.esInvitado() && cliente.getUsuarioId().equals(usuarioIdDelPedido)
				&& cliente.getDistritoId() == null) {
			// El dueño todavía no guardó su dirección: se toma la de su primer pedido confirmado.
			cliente.actualizarDireccion(datos.distritoId(), vacioANull(datos.direccion()),
					vacioANull(datos.referencia()), ahora);
		}
		return false;
	}

	// --- Para el usuario logueado ---------------------------------------------------

	@Transactional(readOnly = true)
	public ContactoCuenta contactoDe(Long usuarioId) {
		return repositorio.deCuenta(usuarioId)
				.map(this::contacto)
				.orElseGet(() -> new ContactoCuenta(null, null, null, null, null, null, false));
	}

	/** El dueño cambia su dirección. Solo con el cliente ya enlazado: el invitado aún no es suyo. */
	public ContactoCuenta guardarDireccion(Long usuarioId, DireccionSolicitud solicitud) {
		var cliente = repositorio.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new ErrorNegocio(HttpStatus.CONFLICT, CodigosClientes.CLIENTE_NO_ENLAZADO,
						"Podrás guardar tu dirección cuando confirmemos tu primer pedido."));
		distritos.exigirActivo(solicitud.distritoId());
		cliente.actualizarDireccion(solicitud.distritoId(), vacioANull(solicitud.direccion()),
				vacioANull(solicitud.referencia()), OffsetDateTime.now(reloj));
		return contacto(cliente);
	}

	// --- Apoyo --------------------------------------------------------------------

	private ContactoCuenta contacto(Cliente c) {
		// Mientras la unión está pendiente, los datos del invitado no son de esta cuenta: solo el celular.
		if (c.esInvitado()) {
			return new ContactoCuenta(c.getTelefono(), null, null, null, null, null, true);
		}
		return new ContactoCuenta(c.getTelefono(), c.getNombre(), c.getDistritoId(), distritos.nombre(c.getDistritoId()),
				c.getDireccion(), c.getReferencia(), false);
	}

	static ClienteInfo info(Cliente c) {
		return new ClienteInfo(c.getId(), c.getTelefono(), c.getNombre(), c.getUsuarioId(), c.getUsuarioPendienteId(),
				c.getDistritoId(), c.getDireccion(), c.getReferencia());
	}

	static String vacioANull(String texto) {
		return StringUtils.hasText(texto) ? texto.trim() : null;
	}

}
