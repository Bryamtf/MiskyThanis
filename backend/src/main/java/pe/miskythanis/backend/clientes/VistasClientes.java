package pe.miskythanis.backend.clientes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pe.miskythanis.backend.comun.web.Nulable;

/** Datos que el módulo de clientes comparte con otros módulos y con el frontend. */
public final class VistasClientes {

	/** Formato único del celular en todo el sistema. */
	public static final String PATRON_CELULAR = "^\\+519\\d{8}$";
	public static final String MENSAJE_CELULAR = "El celular debe tener el formato +519XXXXXXXX";

	private VistasClientes() {
	}

	/** Lo que otros módulos (pedidos) saben de un cliente. */
	public record ClienteInfo(
			Long id,
			String telefono,
			String nombre,
			Long usuarioId,
			Long usuarioPendienteId,
			Long distritoId,
			String direccion,
			String referencia) {

		public boolean esInvitado() {
			return usuarioId == null;
		}

	}

	/** Datos de contacto de un pedido: con ellos se crea o actualiza al cliente invitado. */
	public record DatosContacto(
			String telefono,
			String nombre,
			Long distritoId,
			String direccion,
			String referencia) {
	}

	/**
	 * Datos de contacto del usuario logueado, para precargar el checkout.
	 *
	 * @param telefono       el de la cuenta; el checkout no deja cambiarlo (null si la cuenta no tiene)
	 * @param unionPendiente la cuenta usa el celular de un invitado y su historial se unirá
	 *                       cuando el admin confirme su primer pedido
	 */
	public record ContactoCuenta(
			@Nulable String telefono,
			@Nulable String nombre,
			@Nulable Long distritoId,
			@Nulable String distrito,
			@Nulable String direccion,
			@Nulable String referencia,
			boolean unionPendiente) {
	}

	public record DireccionSolicitud(
			@NotNull(message = "Elige tu distrito") Long distritoId,
			@Size(max = 200, message = "La dirección admite hasta 200 caracteres") String direccion,
			@Size(max = 200, message = "La referencia admite hasta 200 caracteres") String referencia) {
	}

	// --- Admin --------------------------------------------------------------------

	/** Orden de la lista de clientes del admin. */
	public enum OrdenClientes {
		/** Los que pidieron más recientemente (en cualquier estado) primero. */
		ULTIMO_PEDIDO,
		/** Mayor total gastado primero. */
		GASTO,
		/** Más pedidos entregados primero. */
		PEDIDOS,
		/** Los que compran más seguido primero; sin frecuencia (menos de 2 entregas) al final. */
		FRECUENCIA
	}

	/**
	 * Métricas de compra (vista {@code v_metricas_cliente}). Solo cuentan los pedidos entregados.
	 *
	 * @param frecuenciaDias promedio de días entre entregas; null con menos de 2
	 * @param diasSinComprar días desde la última entrega, en hora de Lima; null si nunca compró
	 * @param dormido        compra seguido y lleva más del doble de su frecuencia sin pedir:
	 *                       buen momento para escribirle
	 */
	public record MetricasVista(
			int pedidosEntregados,
			BigDecimal totalGastado,
			@Nulable BigDecimal ticketPromedio,
			@Nulable OffsetDateTime primeraCompraEn,
			@Nulable OffsetDateTime ultimaCompraEn,
			@Nulable BigDecimal frecuenciaDias,
			@Nulable Integer diasSinComprar,
			boolean dormido) {
	}

	public record ClienteResumenAdmin(
			Long id,
			String telefono,
			String nombre,
			@Nulable String distrito,
			boolean tieneCuenta,
			boolean unionPendiente,
			@Nulable OffsetDateTime ultimoPedidoEn,
			OffsetDateTime creadoEn,
			MetricasVista metricas) {
	}

	/**
	 * @param emailCuenta correo de la cuenta enlazada, o de la que espera la unión
	 */
	public record ClienteDetalleAdmin(
			Long id,
			String telefono,
			String nombre,
			@Nulable Long distritoId,
			@Nulable String distrito,
			@Nulable String direccion,
			@Nulable String referencia,
			@Nulable Long usuarioId,
			@Nulable Long usuarioPendienteId,
			@Nulable String emailCuenta,
			@Nulable OffsetDateTime ultimoPedidoEn,
			OffsetDateTime creadoEn,
			@Nulable MetricasVista metricas) {
	}

	public record EdicionClienteSolicitud(
			@NotBlank(message = "Escribe el nombre")
			@Size(max = 100, message = "El nombre admite hasta 100 caracteres")
			String nombre,
			Long distritoId,
			@Size(max = 200, message = "La dirección admite hasta 200 caracteres") String direccion,
			@Size(max = 200, message = "La referencia admite hasta 200 caracteres") String referencia) {
	}

	/**
	 * @param unir si el celular ya es de otro cliente: {@code true} une los dos historiales
	 *             en este cliente; {@code false} (o vacío) rechaza el cambio con {@code TELEFONO_EN_USO}
	 */
	public record CambioTelefonoSolicitud(
			@NotBlank(message = "Escribe el celular")
			@Pattern(regexp = PATRON_CELULAR, message = MENSAJE_CELULAR)
			String telefono,
			Boolean unir) {
	}

}
