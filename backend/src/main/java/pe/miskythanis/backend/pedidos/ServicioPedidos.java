package pe.miskythanis.backend.pedidos;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.clientes.Clientes;
import pe.miskythanis.backend.clientes.VistasClientes.DatosContacto;
import pe.miskythanis.backend.comun.antispam.Limite;
import pe.miskythanis.backend.comun.antispam.LimitadorPeticiones;
import pe.miskythanis.backend.comun.error.CodigosError;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.comun.error.RecursoNoEncontrado;
import pe.miskythanis.backend.configuracion.ConfiguracionTienda;
import pe.miskythanis.backend.configuracion.Distritos;
import pe.miskythanis.backend.notificaciones.ColaCorreos;
import pe.miskythanis.backend.notificaciones.PlantillaCorreo;
import pe.miskythanis.backend.pedidos.VistasPedidos.CarritoValidado;
import pe.miskythanis.backend.pedidos.VistasPedidos.ConsultaRespuesta;
import pe.miskythanis.backend.pedidos.VistasPedidos.ItemSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoCreado;
import pe.miskythanis.backend.pedidos.VistasPedidos.PedidoSolicitud;
import pe.miskythanis.backend.pedidos.VistasPedidos.SeguimientoVista;
import pe.miskythanis.backend.pedidos.datos.Pedido;
import pe.miskythanis.backend.pedidos.datos.PedidoHistorial;
import pe.miskythanis.backend.pedidos.datos.PedidoHistorialRepositorio;
import pe.miskythanis.backend.pedidos.datos.PedidoRepositorio;
import pe.miskythanis.backend.usuarios.NuevaCuenta;
import pe.miskythanis.backend.usuarios.ServicioAutenticacion;
import pe.miskythanis.backend.usuarios.ServicioCuenta;
import pe.miskythanis.backend.usuarios.SesionEmitida;
import pe.miskythanis.backend.usuarios.SesionRespuesta;

/** Lado del cliente: validar el carrito, crear el pedido, seguirlo y cancelarlo. */
@Service
@Transactional
public class ServicioPedidos {

	private static final SecureRandom ALEATORIO = new SecureRandom();

	private final PedidoRepositorio pedidos;
	private final PedidoHistorialRepositorio historial;
	private final ValidadorCarrito validador;
	private final ConfiguracionTienda configuracion;
	private final Distritos distritos;
	private final Clientes clientes;
	private final ServicioAutenticacion autenticacion;
	private final ServicioCuenta cuentas;
	private final ColaCorreos correos;
	private final TextosPedido textos;
	private final ConversorPedidos conversor;
	private final LimitadorPeticiones limitador;
	private final Clock reloj;

	ServicioPedidos(PedidoRepositorio pedidos, PedidoHistorialRepositorio historial, ValidadorCarrito validador,
			ConfiguracionTienda configuracion, Distritos distritos, Clientes clientes,
			ServicioAutenticacion autenticacion, ServicioCuenta cuentas, ColaCorreos correos, TextosPedido textos,
			ConversorPedidos conversor, LimitadorPeticiones limitador, Clock reloj) {
		this.pedidos = pedidos;
		this.historial = historial;
		this.validador = validador;
		this.configuracion = configuracion;
		this.distritos = distritos;
		this.clientes = clientes;
		this.autenticacion = autenticacion;
		this.cuentas = cuentas;
		this.correos = correos;
		this.textos = textos;
		this.conversor = conversor;
		this.limitador = limitador;
		this.reloj = reloj;
	}

	/** Pedido creado y, si se marcó "Crear mi cuenta", la sesión abierta (para la cookie). */
	public record Resultado(PedidoCreado pedido, SesionEmitida sesion) {
	}

	@Transactional(readOnly = true)
	public CarritoValidado validarCarrito(java.util.List<ItemSolicitud> items) {
		return validador.validar(items);
	}

	/**
	 * Crea el pedido {@code PENDIENTE}. Valida tienda abierta, stock (sin descontarlo),
	 * pedido mínimo y que el total no haya cambiado. Todo ocurre en una transacción: si
	 * algo falla, tampoco se crea la cuenta ni se envía el correo.
	 *
	 * @param usuarioId la sesión iniciada, o null si es invitado
	 */
	public Resultado crear(PedidoSolicitud solicitud, Long usuarioId, String ip) {
		var estado = configuracion.estadoActual();
		if (!estado.abierta()) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.TIENDA_CERRADA,
					"La tienda está cerrada en este momento. Puedes dejar tu carrito listo y volver cuando abramos.")
					.con("proximaApertura", estado.proximaApertura());
		}
		var whatsappTienda = configuracion.ajustes().whatsappTienda();
		if (!StringUtils.hasText(whatsappTienda)) {
			throw new ErrorNegocio(HttpStatus.SERVICE_UNAVAILABLE, CodigosPedidos.TIENDA_SIN_WHATSAPP,
					"Todavía no podemos recibir pedidos. Inténtalo más tarde.");
		}

		var carrito = validador.validar(solicitud.items());
		validador.exigirSinProblemas(carrito);
		if (!carrito.cumplePedidoMinimo()) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.PEDIDO_MINIMO,
					"El pedido mínimo es " + TextosPedido.soles(carrito.pedidoMinimo()) + ".")
					.con("pedidoMinimo", carrito.pedidoMinimo())
					.con("faltan", carrito.pedidoMinimo().subtract(carrito.total()));
		}
		if (carrito.total().compareTo(solicitud.totalEsperado()) != 0) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.PRECIOS_CAMBIARON,
					"Algunos precios cambiaron. Revisa tu carrito antes de enviar el pedido.")
					.con("carrito", carrito);
		}
		var distrito = distritos.exigirActivo(solicitud.distritoId());

		var identidad = identidad(solicitud, usuarioId);
		var ahora = OffsetDateTime.now(reloj);
		var lineas = carrito.items().stream()
				.map(i -> new Pedido.LineaNueva(i.varianteId(), i.producto(), i.variante(), i.precioUnitario(),
						i.cantidad()))
				.toList();
		var pedido = pedidos.save(new Pedido(new Pedido.Nuevo(
				"YG-%06d".formatted(pedidos.siguienteNumero()),
				nuevoToken(),
				identidad.clienteId(),
				identidad.usuarioId(),
				solicitud.nombre().trim(),
				identidad.telefono(),
				identidad.email(),
				distrito.id(),
				texto(solicitud.direccion()),
				texto(solicitud.referencia()),
				texto(solicitud.nota()),
				ip), lineas, ahora));
		historial.save(new PedidoHistorial(pedido.getId(), null, EstadoPedido.PENDIENTE, identidad.usuarioId(),
				"Pedido creado desde la tienda", ahora));
		clientes.registrarPedido(identidad.clienteId(), ahora);

		if (identidad.email() != null) {
			enviarCorreo(pedido, distrito.nombre());
		}
		avisarAdministradores(pedido, distrito.nombre());
		var respuesta = new PedidoCreado(pedido.getCodigo(), pedido.getTotal(),
				textos.whatsappPedido(pedido, distrito.nombre(), whatsappTienda), pedido.getTokenSeguimiento(),
				textos.seguimientoUrl(pedido),
				identidad.sesion() == null ? null : SesionRespuesta.de(identidad.sesion()));
		return new Resultado(respuesta, identidad.sesion());
	}

	@Transactional(readOnly = true)
	public SeguimientoVista seguimiento(String token) {
		return conversor.seguimiento(porToken(token));
	}

	/** Respaldo del enlace: código + celular. El error no dice cuál de los dos está mal. */
	@Transactional(readOnly = true)
	public ConsultaRespuesta consultar(String codigo, String telefono) {
		var pedido = pedidos.findByCodigoAndTelefonoContacto(codigo.trim().toUpperCase(Locale.ROOT), telefono)
				.orElseThrow(() -> new RecursoNoEncontrado(
						"No encontramos un pedido con ese código y celular. Revisa los datos."));
		return new ConsultaRespuesta(pedido.getTokenSeguimiento(), conversor.seguimiento(pedido));
	}

	/** El cliente cancela desde su seguimiento, solo mientras está pendiente (el stock no se tocó). */
	public SeguimientoVista cancelarPorCliente(String token, String motivo) {
		var pedido = pedidos.bloquear(porToken(token).getId()).orElseThrow();
		if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
			throw new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.NO_SE_PUEDE_CANCELAR,
					"Tu pedido ya fue confirmado. Para cancelarlo, escríbenos por WhatsApp.")
					.con("estado", pedido.getEstado());
		}
		var ahora = OffsetDateTime.now(reloj);
		var nota = StringUtils.hasText(motivo) ? motivo.trim() : "Cancelado por el cliente";
		pedido.cancelar(nota, CanceladoPor.CLIENTE, ahora);
		historial.save(new PedidoHistorial(pedido.getId(), EstadoPedido.PENDIENTE, EstadoPedido.CANCELADO, null,
				nota, ahora));
		return conversor.seguimiento(pedido);
	}

	// --- Apoyo --------------------------------------------------------------------

	/** Quién hace el pedido y a qué cliente pertenece. */
	private record Identidad(Long clienteId, Long usuarioId, String telefono, String email, SesionEmitida sesion) {
	}

	private Identidad identidad(PedidoSolicitud s, Long usuarioId) {
		var email = texto(s.email());
		if (usuarioId != null) {
			// Con sesión: el celular es el de la cuenta y no se puede cambiar.
			var correoCuenta = cuentas.perfil(usuarioId).email();
			var emailPedido = email != null ? email : correoCuenta;
			var cliente = clientes.deCuenta(usuarioId);
			if (cliente.isPresent()) {
				limitarCelular(cliente.get().telefono());
				return new Identidad(cliente.get().id(), usuarioId, cliente.get().telefono(), emailPedido, null);
			}
			// Cuenta sin cliente (el admin, o una creada antes de existir los clientes): se usa el celular del
			// formulario como invitado, sin enlazar nada.
			var telefono = exigirTelefono(s);
			limitarCelular(telefono);
			return new Identidad(clientes.paraPedido(contacto(s, telefono)), usuarioId, telefono, emailPedido, null);
		}

		var telefono = exigirTelefono(s);
		limitarCelular(telefono);
		if (Boolean.TRUE.equals(s.crearCuenta())) {
			var errores = new LinkedHashMap<String, String>();
			if (email == null) {
				errores.put("email", "Escribe tu correo para crear tu cuenta");
			}
			if (!StringUtils.hasText(s.password())) {
				errores.put("password", "Escribe una contraseña para crear tu cuenta");
			}
			if (!errores.isEmpty()) {
				throw validacion(errores);
			}
			// Si el correo o el celular ya tienen cuenta, falla aquí y no se crea el pedido.
			var sesion = autenticacion.registrar(new NuevaCuenta(s.nombre(), email, s.password(), telefono));
			var nuevoUsuario = sesion.perfil().id();
			var cliente = clientes.deCuenta(nuevoUsuario)
					.orElseThrow(() -> new IllegalStateException("La cuenta " + nuevoUsuario + " quedó sin cliente"));
			return new Identidad(cliente.id(), nuevoUsuario, telefono, sesion.perfil().email(), sesion);
		}
		return new Identidad(clientes.paraPedido(contacto(s, telefono)), null, telefono, email, null);
	}

	/** Máximo de pedidos al día por celular, contando el celular real del pedido. */
	private void limitarCelular(String telefono) {
		limitador.consumir(Limite.PEDIDOS_CELULAR, telefono);
	}

	private static DatosContacto contacto(PedidoSolicitud s, String telefono) {
		return new DatosContacto(telefono, s.nombre().trim(), s.distritoId(), s.direccion(), s.referencia());
	}

	private static String exigirTelefono(PedidoSolicitud s) {
		if (!StringUtils.hasText(s.telefono())) {
			throw validacion(Map.of("telefono", "Escribe tu celular"));
		}
		return s.telefono();
	}

	private void enviarCorreo(Pedido pedido, String distrito) {
		var detalle = pedido.getItems().stream()
				.map(i -> i.getCantidad() + " × " + i.nombreCompleto() + ": " + TextosPedido.soles(i.getSubtotal()))
				.collect(Collectors.joining("\n"));
		correos.encolar(pedido.getEmailContacto(), PlantillaCorreo.PEDIDO_RECIBIDO, Map.of(
				"nombre", TextosPedido.primerNombre(pedido.getNombreContacto()),
				"codigo", pedido.getCodigo(),
				"detalle", detalle,
				"total", TextosPedido.soles(pedido.getTotal()),
				"distrito", distrito,
				"enlace", textos.seguimientoUrl(pedido)));
	}

	/** Correo a cada admin: llegó un pedido por confirmar (además del WhatsApp del cliente). */
	private void avisarAdministradores(Pedido pedido, String distrito) {
		var detalle = pedido.getItems().stream()
				.map(i -> i.getCantidad() + " × " + i.nombreCompleto() + ": " + TextosPedido.soles(i.getSubtotal()))
				.collect(Collectors.joining("\n"));
		var direccion = Stream.of(pedido.getDireccion(), pedido.getReferencia())
				.filter(StringUtils::hasText).collect(Collectors.joining(" · "));
		var datos = Map.<String, Object>of(
				"codigo", pedido.getCodigo(),
				"nombre", pedido.getNombreContacto(),
				"telefono", pedido.getTelefonoContacto(),
				"distrito", distrito,
				"direccion", direccion,
				"detalle", detalle,
				"total", TextosPedido.soles(pedido.getTotal()),
				"nota", pedido.getNota() == null ? "" : pedido.getNota(),
				"enlace", textos.panelUrl(pedido));
		cuentas.correosDeAdministradores()
				.forEach(correo -> correos.encolar(correo, PlantillaCorreo.PEDIDO_NUEVO_ADMIN, datos));
	}

	private Pedido porToken(String token) {
		return pedidos.findByTokenSeguimiento(token == null ? "" : token)
				.orElseThrow(() -> new RecursoNoEncontrado("No encontramos ese pedido. Revisa el enlace."));
	}

	/** 192 bits en Base64 URL-safe: imposible de adivinar, apto para el enlace. */
	private static String nuevoToken() {
		var bytes = new byte[24];
		ALEATORIO.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static String texto(String valor) {
		return StringUtils.hasText(valor) ? valor.trim() : null;
	}

	private static ErrorNegocio validacion(Map<String, String> errores) {
		return new ErrorNegocio(HttpStatus.BAD_REQUEST, CodigosError.VALIDACION, "Hay datos inválidos en la solicitud.")
				.con("errores", errores);
	}

}
