package pe.miskythanis.backend.pedidos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pe.miskythanis.backend.catalogo.Disponibilidad;
import pe.miskythanis.backend.clientes.VistasClientes;
import pe.miskythanis.backend.usuarios.SesionRespuesta;
import pe.miskythanis.backend.comun.web.Nulable;

/** Peticiones y respuestas de carrito y pedidos. */
public final class VistasPedidos {

	/** Máximo de unidades de una misma variante en un pedido. */
	public static final int MAX_UNIDADES_POR_VARIANTE = 10;

	/** Máximo de productos distintos (variantes) en un pedido. */
	public static final int MAX_PRODUCTOS = 30;

	private VistasPedidos() {
	}

	// --- Carrito ------------------------------------------------------------------

	public record ItemSolicitud(
			@NotNull(message = "Falta el producto") Long varianteId,
			@NotNull(message = "Falta la cantidad") @Min(value = 1, message = "La cantidad mínima es 1") Integer cantidad) {
	}

	public record CarritoSolicitud(
			@NotEmpty(message = "El carrito está vacío")
			@Size(max = MAX_PRODUCTOS, message = "Máximo " + MAX_PRODUCTOS + " productos por pedido")
			List<@Valid @NotNull ItemSolicitud> items) {
	}

	/** Lo que impide comprar una línea del carrito. */
	public enum ProblemaItem {
		/** La variante no existe o ya no se vende (desactivada). */
		NO_DISPONIBLE,
		/** No hay stock para esa cantidad. Nunca se dice cuántas quedan. */
		STOCK_INSUFICIENTE,
		/** Más de {@value VistasPedidos#MAX_UNIDADES_POR_VARIANTE} unidades. */
		CANTIDAD_MAXIMA
	}

	/**
	 * @param precioUnitario precio vigente (null si la variante no existe)
	 */
	public record ItemValidado(
			Long varianteId,
			@Nulable Long productoId,
			@Nulable String producto,
			@Nulable String slug,
			@Nulable String variante,
			@Nulable String miniatura,
			@Nulable BigDecimal precioUnitario,
			int cantidad,
			@Nulable BigDecimal subtotal,
			Disponibilidad disponibilidad,
			List<ProblemaItem> problemas) {
	}

	/**
	 * Carrito recalculado con los precios y el stock de ahora.
	 *
	 * @param valido sin problemas en ninguna línea, tienda abierta y pedido mínimo cumplido
	 */
	public record CarritoValidado(
			List<ItemValidado> items,
			BigDecimal subtotal,
			BigDecimal total,
			BigDecimal pedidoMinimo,
			boolean cumplePedidoMinimo,
			boolean tiendaAbierta,
			@Nulable OffsetDateTime proximaApertura,
			int maximoPorProducto,
			boolean valido) {
	}

	// --- Crear pedido -------------------------------------------------------------

	/**
	 * Formulario del checkout.
	 *
	 * @param totalEsperado el total que vio el cliente; si los precios cambiaron se responde
	 *                      {@code PRECIOS_CAMBIARON} y no se crea el pedido
	 * @param telefono      obligatorio sin sesión; con sesión se usa el de la cuenta
	 * @param crearCuenta   "Crear mi cuenta": exige correo y contraseña
	 */
	public record PedidoSolicitud(
			@NotEmpty(message = "El carrito está vacío")
			@Size(max = MAX_PRODUCTOS, message = "Máximo " + MAX_PRODUCTOS + " productos por pedido")
			List<@Valid @NotNull ItemSolicitud> items,

			@NotNull(message = "Falta el total") @DecimalMin(value = "0.00", message = "El total no es válido")
			BigDecimal totalEsperado,

			@NotBlank(message = "Escribe tu nombre")
			@Size(max = 100, message = "El nombre admite hasta 100 caracteres")
			String nombre,

			@Pattern(regexp = VistasClientes.PATRON_CELULAR, message = VistasClientes.MENSAJE_CELULAR)
			String telefono,

			@NotNull(message = "Elige tu distrito") Long distritoId,

			@Size(max = 200, message = "La dirección admite hasta 200 caracteres") String direccion,

			@Size(max = 200, message = "La referencia admite hasta 200 caracteres") String referencia,

			@Email(message = "El correo no es válido") @Size(max = 254, message = "El correo es demasiado largo")
			String email,

			@Size(max = 500, message = "La nota admite hasta 500 caracteres") String nota,

			Boolean crearCuenta,

			@Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
			String password) {
	}

	/**
	 * @param whatsappUrl  el frontend navega aquí con {@code location.href} (no {@code window.open})
	 * @param sesion       solo si se creó la cuenta en el checkout; la cookie va en {@code Set-Cookie}
	 */
	public record PedidoCreado(
			String codigo,
			BigDecimal total,
			String whatsappUrl,
			String tokenSeguimiento,
			String seguimientoUrl,
			@Nulable SesionRespuesta sesion) {
	}

	// --- Seguimiento y Mis pedidos ----------------------------------------------------

	public record ItemPedidoVista(
			Long varianteId,
			String producto,
			String variante,
			BigDecimal precioUnitario,
			int cantidad,
			BigDecimal subtotal) {
	}

	/**
	 * Página pública de seguimiento. No muestra la dirección ni el celular completo.
	 *
	 * @param whatsappUrl      para reenviar el pedido por WhatsApp (solo mientras está pendiente)
	 * @param contactoTiendaUrl WhatsApp de la tienda con un mensaje sobre este pedido
	 */
	public record SeguimientoVista(
			String codigo,
			EstadoPedido estado,
			String nombre,
			String telefono,
			String distrito,
			List<ItemPedidoVista> items,
			BigDecimal subtotal,
			BigDecimal total,
			OffsetDateTime creadoEn,
			@Nulable OffsetDateTime confirmadoEn,
			@Nulable OffsetDateTime enCaminoEn,
			@Nulable OffsetDateTime entregadoEn,
			@Nulable OffsetDateTime canceladoEn,
			@Nulable CanceladoPor canceladoPor,
			@Nulable String motivoCancelacion,
			boolean puedeCancelar,
			@Nulable String whatsappUrl,
			@Nulable String contactoTiendaUrl) {
	}

	/** Respaldo del enlace secreto: código + celular. */
	public record ConsultaSolicitud(
			@NotBlank(message = "Escribe el código del pedido") @Size(max = 12, message = "El código no es válido")
			String codigo,

			@NotBlank(message = "Escribe tu celular")
			@Pattern(regexp = VistasClientes.PATRON_CELULAR, message = VistasClientes.MENSAJE_CELULAR)
			String telefono) {
	}

	/** Resultado de la consulta: el frontend navega a {@code /seguimiento/{tokenSeguimiento}}. */
	public record ConsultaRespuesta(String tokenSeguimiento, SeguimientoVista pedido) {
	}

	public record CancelacionClienteSolicitud(
			@Size(max = 300, message = "El motivo admite hasta 300 caracteres") String motivo) {
	}

	public record MiPedidoResumen(
			String codigo,
			EstadoPedido estado,
			BigDecimal total,
			int unidades,
			@Nulable String primerProducto,
			int productos,
			OffsetDateTime creadoEn) {
	}

	public record MiPedidoDetalle(
			SeguimientoVista pedido,
			@Nulable String direccion,
			@Nulable String referencia,
			@Nulable String nota,
			String tokenSeguimiento) {
	}

	// --- Admin --------------------------------------------------------------------

	/** Acción que el admin puede hacer sobre un pedido en su estado actual. */
	public enum AccionPedido {
		CONFIRMAR,
		EN_CAMINO,
		ENTREGAR,
		CANCELAR
	}

	/** Al cancelar un pedido que ya salió: el producto vuelve o se perdió. */
	public enum AccionStock {
		DEVOLVER,
		MERMA
	}

	/**
	 * @param stockSuficiente solo para pendientes: ¿alcanza el stock para confirmarlo? (null en otros estados)
	 * @param uniraHistorial  confirmarlo unirá el historial de invitado a la cuenta
	 */
	public record PedidoResumenAdmin(
			Long id,
			String codigo,
			EstadoPedido estado,
			Long clienteId,
			String nombreContacto,
			String telefonoContacto,
			String distrito,
			BigDecimal total,
			int unidades,
			boolean conCuenta,
			@Nulable Boolean stockSuficiente,
			boolean uniraHistorial,
			OffsetDateTime creadoEn) {
	}

	/** @param stockActual solo para pendientes: unidades en stock ahora (el admin sí las ve) */
	public record ItemAdmin(
			Long varianteId,
			String producto,
			String variante,
			BigDecimal precioUnitario,
			int cantidad,
			BigDecimal subtotal,
			@Nulable Integer stockActual,
			boolean alcanza) {
	}

	public record HistorialVista(
			@Nulable EstadoPedido estadoAnterior,
			EstadoPedido estadoNuevo,
			@Nulable Long usuarioId,
			@Nulable String nota,
			OffsetDateTime creadoEn) {
	}

	public record PedidoDetalleAdmin(
			Long id,
			String codigo,
			EstadoPedido estado,
			Long clienteId,
			@Nulable Long usuarioId,
			String nombreContacto,
			String telefonoContacto,
			@Nulable String emailContacto,
			Long distritoId,
			String distrito,
			@Nulable String direccion,
			@Nulable String referencia,
			@Nulable String nota,
			List<ItemAdmin> items,
			BigDecimal subtotal,
			BigDecimal total,
			@Nulable String ipOrigen,
			OffsetDateTime creadoEn,
			@Nulable OffsetDateTime confirmadoEn,
			@Nulable OffsetDateTime enCaminoEn,
			@Nulable OffsetDateTime entregadoEn,
			@Nulable OffsetDateTime canceladoEn,
			@Nulable CanceladoPor canceladoPor,
			@Nulable String motivoCancelacion,
			@Nulable Boolean stockSuficiente,
			boolean uniraHistorial,
			List<AccionPedido> acciones,
			String whatsappClienteUrl,
			String seguimientoUrl,
			List<HistorialVista> historial) {
	}

	/**
	 * @param accionStock obligatoria si el pedido está {@code EN_CAMINO}; si está
	 *                    {@code CONFIRMADO} el stock siempre se devuelve
	 */
	public record CancelacionAdminSolicitud(
			@NotBlank(message = "Escribe el motivo") @Size(max = 300, message = "El motivo admite hasta 300 caracteres")
			String motivo,
			AccionStock accionStock) {
	}

	/** Filtros de la lista del admin; {@code desde} y {@code hasta} son días en hora de Lima. */
	public record FiltroPedidos(
			EstadoPedido estado,
			java.time.LocalDate desde,
			java.time.LocalDate hasta,
			String q,
			Long clienteId) {
	}

}
