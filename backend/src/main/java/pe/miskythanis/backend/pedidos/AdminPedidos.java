package pe.miskythanis.backend.pedidos;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.clientes.Clientes;
import pe.miskythanis.backend.clientes.VistasClientes.DatosContacto;
import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.comun.web.Paginacion;
import pe.miskythanis.backend.configuracion.Distritos;
import pe.miskythanis.backend.pedidos.VistasPedidos.AccionPedido;
import pe.miskythanis.backend.pedidos.VistasPedidos.AccionStock;
import pe.miskythanis.backend.pedidos.VistasPedidos.CancelacionAdminSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.FiltroPedidos;
import pe.miskythanis.backend.pedidos.VistasPedidos.HistorialVista;
import pe.miskythanis.backend.pedidos.VistasPedidos.ItemAdmin;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoDetalleAdmin;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoResumenAdmin;
import pe.miskythanis.backend.pedidos.datos.Pedido;
import pe.miskythanis.backend.pedidos.datos.PedidoHistorial;
import pe.miskythanis.backend.pedidos.datos.PedidoHistorialRepositorio;
import pe.miskythanis.backend.pedidos.datos.PedidoRepositorio;
import pe.miskythanis.backend.stock.Inventario;

/** Gestión de pedidos desde el panel. Cada cambio de estado bloquea el pedido y deja historial. */
@Service
@Transactional
public class AdminPedidos {

	private final PedidoRepositorio pedidos;
	private final PedidoHistorialRepositorio historial;
	private final Inventario inventario;
	private final Clientes clientes;
	private final Distritos distritos;
	private final TextosPedido textos;
	private final PropiedadesApp app;
	private final Clock reloj;

	AdminPedidos(PedidoRepositorio pedidos, PedidoHistorialRepositorio historial, Inventario inventario,
			Clientes clientes, Distritos distritos, TextosPedido textos, PropiedadesApp app, Clock reloj) {
		this.pedidos = pedidos;
		this.historial = historial;
		this.inventario = inventario;
		this.clientes = clientes;
		this.distritos = distritos;
		this.textos = textos;
		this.app = app;
		this.reloj = reloj;
	}

	// --- Consultas ----------------------------------------------------------------

	/**
	 * Lista con filtros. Los pendientes salen del más antiguo al más nuevo (hay que
	 * atenderlos en orden); los demás, del más nuevo al más antiguo.
	 */
	@Transactional(readOnly = true)
	public Pagina<PedidoResumenAdmin> listar(FiltroPedidos filtro, int page, int size) {
		var orden = filtro.estado() == EstadoPedido.PENDIENTE
				? Sort.by("creadoEn").ascending().and(Sort.by("id").ascending())
				: Sort.by("creadoEn").descending().and(Sort.by("id").descending());
		var resultado = pedidos.findAll(especificacion(filtro), Paginacion.de(page, size, orden));
		var lista = resultado.getContent();

		var nombresDistrito = distritos.nombres(lista.stream().map(Pedido::getDistritoId).distinct().toList());
		var pendientes = lista.stream().filter(p -> p.getEstado() == EstadoPedido.PENDIENTE).toList();
		var stock = inventario.stockActual(pendientes.stream()
				.flatMap(p -> p.cantidades().keySet().stream()).distinct().toList());
		var uniones = clientes.unionesPendientes(pendientes.stream().map(Pedido::getClienteId).distinct().toList());

		return Pagina.de(resultado, p -> new PedidoResumenAdmin(p.getId(), p.getCodigo(), p.getEstado(),
				p.getClienteId(), p.getNombreContacto(), p.getTelefonoContacto(), nombresDistrito.get(p.getDistritoId()),
				p.getTotal(), p.unidades(), p.getUsuarioId() != null,
				p.getEstado() == EstadoPedido.PENDIENTE ? alcanza(p, stock) : null,
				uniraHistorial(p, uniones), p.getCreadoEn()));
	}

	@Transactional(readOnly = true)
	public PedidoDetalleAdmin detalle(Long id) {
		return detalle(buscar(id));
	}

	// --- Cambios de estado --------------------------------------------------------

	/**
	 * Vuelve a validar y descuenta el stock. Si no alcanza, no se confirma: el admin
	 * cancela con "Sin stock" y coordina por WhatsApp. Confirmar prueba que el WhatsApp
	 * llegó desde ese celular, así que aquí se puede unir el historial de invitado.
	 */
	public PedidoDetalleAdmin confirmar(Long id, Long adminId) {
		var pedido = bloquear(id);
		var ahora = OffsetDateTime.now(reloj);
		pedido.confirmar(ahora); // primero la transición: falla si no estaba pendiente
		inventario.descontarParaPedido(pedido.getId(), pedido.cantidades(), adminId);
		var unido = clientes.alConfirmarPedido(pedido.getClienteId(), pedido.getUsuarioId(),
				new DatosContacto(pedido.getTelefonoContacto(), pedido.getNombreContacto(), pedido.getDistritoId(),
						pedido.getDireccion(), pedido.getReferencia()));
		registrar(pedido, EstadoPedido.PENDIENTE, adminId,
				unido ? "Se unió el historial de invitado a la cuenta" : null, ahora);
		return detalle(pedido);
	}

	public PedidoDetalleAdmin marcarEnCamino(Long id, Long adminId) {
		var pedido = bloquear(id);
		var ahora = OffsetDateTime.now(reloj);
		pedido.marcarEnCamino(ahora);
		registrar(pedido, EstadoPedido.CONFIRMADO, adminId, null, ahora);
		return detalle(pedido);
	}

	public PedidoDetalleAdmin entregar(Long id, Long adminId) {
		var pedido = bloquear(id);
		var ahora = OffsetDateTime.now(reloj);
		pedido.entregar(ahora);
		registrar(pedido, EstadoPedido.EN_CAMINO, adminId, null, ahora);
		return detalle(pedido);
	}

	/**
	 * Desde {@code PENDIENTE} el stock no se toca; desde {@code CONFIRMADO} se devuelve;
	 * desde {@code EN_CAMINO} el admin elige si vuelve ({@code DEVOLVER}) o se perdió ({@code MERMA}).
	 */
	public PedidoDetalleAdmin cancelar(Long id, CancelacionAdminSolicitud solicitud, Long adminId) {
		var pedido = bloquear(id);
		var anterior = pedido.getEstado();
		var motivo = solicitud.motivo().trim();
		var ahora = OffsetDateTime.now(reloj);

		var accion = switch (anterior) {
			case CONFIRMADO -> AccionStock.DEVOLVER;
			case EN_CAMINO -> {
				if (solicitud.accionStock() == null) {
					throw new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosPedidos.ACCION_STOCK_REQUERIDA,
							"El pedido ya salió: indica si el producto vuelve al stock o se perdió.");
				}
				yield solicitud.accionStock();
			}
			default -> null; // PENDIENTE (sin stock descontado); los finales los rechaza cancelar()
		};
		pedido.cancelar(motivo, CanceladoPor.ADMIN, ahora);

		String nota = motivo;
		if (accion == AccionStock.DEVOLVER) {
			inventario.devolverDePedido(pedido.getId(), pedido.cantidades(), adminId);
			nota = motivo + " · stock devuelto";
		} else if (accion == AccionStock.MERMA) {
			inventario.registrarPerdidaDePedido(pedido.getId(), pedido.cantidades(), adminId,
					"Pedido " + pedido.getCodigo() + " cancelado en camino: " + motivo);
			nota = motivo + " · registrado como merma";
		}
		registrar(pedido, anterior, adminId, nota, ahora);
		return detalle(pedido);
	}

	// --- Apoyo --------------------------------------------------------------------

	private PedidoDetalleAdmin detalle(Pedido p) {
		var pendiente = p.getEstado() == EstadoPedido.PENDIENTE;
		var stock = pendiente ? inventario.stockActual(p.cantidades().keySet()) : Map.<Long, Integer>of();
		var items = p.getItems().stream().map(i -> {
			Integer actual = pendiente ? stock.getOrDefault(i.getVarianteId(), 0) : null;
			return new ItemAdmin(i.getVarianteId(), i.getNombreProducto(), i.getDescripcionVariante(),
					i.getPrecioUnitario(), i.getCantidad(), i.getSubtotal(), actual,
					!pendiente || actual >= i.getCantidad());
		}).toList();
		var uniones = pendiente ? clientes.unionesPendientes(List.of(p.getClienteId())) : Map.<Long, Long>of();
		var eventos = historial.findByPedidoIdOrderByCreadoEnAscIdAsc(p.getId()).stream()
				.map(h -> new HistorialVista(h.getEstadoAnterior(), h.getEstadoNuevo(), h.getUsuarioId(), h.getNota(),
						h.getCreadoEn()))
				.toList();

		return new PedidoDetalleAdmin(p.getId(), p.getCodigo(), p.getEstado(), p.getClienteId(), p.getUsuarioId(),
				p.getNombreContacto(), p.getTelefonoContacto(), p.getEmailContacto(), p.getDistritoId(),
				distritos.nombre(p.getDistritoId()), p.getDireccion(), p.getReferencia(), p.getNota(), items,
				p.getSubtotal(), p.getTotal(), p.getIpOrigen(), p.getCreadoEn(), p.getConfirmadoEn(), p.getEnCaminoEn(),
				p.getEntregadoEn(), p.getCanceladoEn(), p.getCanceladoPor(), p.getMotivoCancelacion(),
				pendiente ? items.stream().allMatch(ItemAdmin::alcanza) : null, uniraHistorial(p, uniones),
				acciones(p.getEstado()), textos.whatsappCliente(p), textos.seguimientoUrl(p), eventos);
	}

	private static List<AccionPedido> acciones(EstadoPedido estado) {
		return switch (estado) {
			case PENDIENTE -> List.of(AccionPedido.CONFIRMAR, AccionPedido.CANCELAR);
			case CONFIRMADO -> List.of(AccionPedido.EN_CAMINO, AccionPedido.CANCELAR);
			case EN_CAMINO -> List.of(AccionPedido.ENTREGAR, AccionPedido.CANCELAR);
			case ENTREGADO, CANCELADO -> List.of();
		};
	}

	private static boolean alcanza(Pedido p, Map<Long, Integer> stock) {
		return p.cantidades().entrySet().stream()
				.allMatch(e -> stock.getOrDefault(e.getKey(), 0) >= e.getValue());
	}

	/** Pendiente hecho con la sesión de la cuenta que espera unirse a este cliente. */
	private static boolean uniraHistorial(Pedido p, Map<Long, Long> uniones) {
		return p.getEstado() == EstadoPedido.PENDIENTE && p.getUsuarioId() != null
				&& p.getUsuarioId().equals(uniones.get(p.getClienteId()));
	}

	private void registrar(Pedido pedido, EstadoPedido anterior, Long adminId, String nota, OffsetDateTime ahora) {
		historial.save(new PedidoHistorial(pedido.getId(), anterior, pedido.getEstado(), adminId, nota, ahora));
	}

	private Specification<Pedido> especificacion(FiltroPedidos f) {
		var condiciones = new ArrayList<Specification<Pedido>>();
		if (f.estado() != null) {
			condiciones.add((r, q, cb) -> cb.equal(r.get("estado"), f.estado()));
		}
		if (f.clienteId() != null) {
			condiciones.add((r, q, cb) -> cb.equal(r.get("clienteId"), f.clienteId()));
		}
		var zona = app.zona();
		if (f.desde() != null) {
			var inicio = f.desde().atStartOfDay(zona).toOffsetDateTime();
			condiciones.add((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("creadoEn"), inicio));
		}
		if (f.hasta() != null) {
			var fin = f.hasta().plusDays(1).atStartOfDay(zona).toOffsetDateTime();
			condiciones.add((r, q, cb) -> cb.lessThan(r.get("creadoEn"), fin));
		}
		if (StringUtils.hasText(f.q())) {
			var texto = "%" + f.q().trim().toLowerCase(Locale.ROOT) + "%";
			condiciones.add((r, q, cb) -> cb.or(
					cb.like(cb.lower(r.get("codigo")), texto),
					cb.like(r.get("telefonoContacto"), texto),
					cb.like(cb.lower(r.get("nombreContacto")), texto)));
		}
		return Specification.allOf(condiciones);
	}

	private Pedido buscar(Long id) {
		return pedidos.findById(id).orElseThrow(AdminPedidos::noExiste);
	}

	private Pedido bloquear(Long id) {
		return pedidos.bloquear(id).orElseThrow(AdminPedidos::noExiste);
	}

	private static RecursoNoEncontrado noExiste() {
		return new RecursoNoEncontrado("El pedido no existe.");
	}

}
