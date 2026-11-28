package pe.miskythanis.backend.clientes;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.clientes.VistasClientes.CambioTelefonoSolicitud;
import pe.miskythanis.backend.clientes.VistasClientes.ClienteDetalleAdmin;
import pe.miskythanis.backend.clientes.VistasClientes.EdicionClienteSolicitud;
import pe.miskythanis.backend.clientes.VistasClientes.ClienteResumenAdmin;
import pe.miskythanis.backend.clientes.VistasClientes.OrdenClientes;
import pe.miskythanis.backend.clientes.datos.Cliente;
import pe.miskythanis.backend.clientes.datos.ClienteRepositorio;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.comun.web.Pagina;
import pe.miskythanis.backend.configuracion.Distritos;
import pe.miskythanis.backend.usuarios.ServicioCuenta;

/** Clientes desde el panel, con sus métricas de compra (vista {@code v_metricas_cliente}). */
@Service
@Transactional
public class AdminClientes {

	private final ClienteRepositorio repositorio;
	private final Distritos distritos;
	private final ServicioCuenta cuentas;
	private final ApplicationEventPublisher eventos;
	private final ConsultaClientes consulta;
	private final Clock reloj;

	AdminClientes(ClienteRepositorio repositorio, Distritos distritos, ServicioCuenta cuentas,
			ApplicationEventPublisher eventos, ConsultaClientes consulta, Clock reloj) {
		this.repositorio = repositorio;
		this.distritos = distritos;
		this.cuentas = cuentas;
		this.eventos = eventos;
		this.consulta = consulta;
		this.reloj = reloj;
	}

	/**
	 * Lista con métricas, filtrada por celular o nombre.
	 *
	 * @param soloDormidos solo los que llevan más del doble de su frecuencia sin pedir
	 */
	@Transactional(readOnly = true)
	public Pagina<ClienteResumenAdmin> listar(String q, OrdenClientes orden, boolean soloDormidos, Pageable pagina) {
		var filtro = StringUtils.hasText(q) ? q.trim() : "";
		var filas = consulta.buscar(filtro, orden == null ? OrdenClientes.ULTIMO_PEDIDO : orden, soloDormidos,
				pagina.getPageNumber(), pagina.getPageSize());
		var total = consulta.contar(filtro, soloDormidos);
		var nombres = distritos.nombres(filas.stream().map(ConsultaClientes.Fila::distritoId)
				.filter(Objects::nonNull).distinct().toList());
		var contenido = filas.stream().map(f -> new ClienteResumenAdmin(f.id(), f.telefono(), f.nombre(),
				nombres.get(f.distritoId()), f.usuarioId() != null, f.usuarioPendienteId() != null, f.ultimoPedidoEn(),
				f.creadoEn(), f.metricas())).toList();
		var totalPaginas = (int) ((total + pagina.getPageSize() - 1) / pagina.getPageSize());
		return new Pagina<>(contenido, pagina.getPageNumber(), pagina.getPageSize(), total, totalPaginas);
	}

	@Transactional(readOnly = true)
	public ClienteDetalleAdmin detalle(Long id) {
		return detalle(buscar(id));
	}

	/** El admin puede corregir los datos de cualquier cliente, tenga cuenta o no. */
	public ClienteDetalleAdmin editar(Long id, EdicionClienteSolicitud edicion) {
		var cliente = buscar(id);
		if (edicion.distritoId() != null && !edicion.distritoId().equals(cliente.getDistritoId())) {
			distritos.exigirActivo(edicion.distritoId());
		}
		cliente.actualizarDatos(edicion.nombre().trim(), edicion.distritoId(), Clientes.vacioANull(edicion.direccion()),
				Clientes.vacioANull(edicion.referencia()), OffsetDateTime.now(reloj));
		return detalle(cliente);
	}

	/**
	 * Cambia el celular. Si el nuevo ya es de otro cliente, solo se acepta con
	 * {@code unir = true}: los pedidos del otro pasan a este, el otro se elimina y, si
	 * tenía cuenta, este cliente queda con ella. Dos cuentas distintas no se pueden unir.
	 */
	public ClienteDetalleAdmin cambiarTelefono(Long id, CambioTelefonoSolicitud solicitud) {
		var cliente = repositorio.bloquear(id).orElseThrow(AdminClientes::noExiste);
		var telefono = solicitud.telefono();
		var ahora = OffsetDateTime.now(reloj);
		if (telefono.equals(cliente.getTelefono())) {
			return detalle(cliente);
		}

		var otro = repositorio.findByTelefono(telefono).orElse(null);
		if (otro == null) {
			cliente.cambiarTelefono(telefono, ahora);
			return detalle(cliente);
		}
		if (!Boolean.TRUE.equals(solicitud.unir())) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosClientes.TELEFONO_EN_USO,
					"Ese celular ya es de otro cliente. Puedes unir los dos historiales.")
					.con("clienteId", otro.getId())
					.con("nombre", otro.getNombre());
		}
		otro = repositorio.bloquear(otro.getId()).orElseThrow(AdminClientes::noExiste);

		var cuentas = new HashSet<Long>();
		Stream.of(cliente.getUsuarioId(), cliente.getUsuarioPendienteId(), otro.getUsuarioId(),
				otro.getUsuarioPendienteId()).filter(Objects::nonNull).forEach(cuentas::add);
		if (cuentas.size() > 1) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosClientes.NO_SE_PUEDEN_UNIR,
					"Los dos clientes tienen cuentas distintas; no se pueden unir.");
		}

		var cuentaDelOtro = otro.getUsuarioId();
		var pendienteDelOtro = otro.getUsuarioPendienteId();
		var ultimoPedidoDelOtro = otro.getUltimoPedidoEn();

		// Primero se mueven los pedidos (módulo pedidos), luego se borra el otro para liberar el celular.
		eventos.publishEvent(new ClientesUnidos(otro.getId(), cliente.getId()));
		repositorio.delete(otro);
		repositorio.flush();

		cliente.cambiarTelefono(telefono, ahora);
		if (cuentaDelOtro != null) {
			cliente.enlazarCuenta(cuentaDelOtro, ahora);
		} else if (pendienteDelOtro != null) {
			cliente.marcarUnionPendiente(pendienteDelOtro, ahora);
		}
		cliente.registrarPedido(ultimoPedidoDelOtro);
		return detalle(cliente);
	}

	private ClienteDetalleAdmin detalle(Cliente c) {
		var cuenta = c.getUsuarioId() != null ? c.getUsuarioId() : c.getUsuarioPendienteId();
		var email = cuenta == null ? null : cuentas.perfil(cuenta).email();
		return new ClienteDetalleAdmin(c.getId(), c.getTelefono(), c.getNombre(), c.getDistritoId(),
				distritos.nombre(c.getDistritoId()), c.getDireccion(), c.getReferencia(), c.getUsuarioId(),
				c.getUsuarioPendienteId(), email, c.getUltimoPedidoEn(), c.getCreadoEn(),
				consulta.metricas(c.getId()).orElse(null));
	}

	private Cliente buscar(Long id) {
		return repositorio.findById(id).orElseThrow(AdminClientes::noExiste);
	}

	private static RecursoNoEncontrado noExiste() {
		return new RecursoNoEncontrado("El cliente no existe.");
	}

}
