package pe.miskythanis.backend.pedidos.datos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.pedidos.CanceladoPor;
import pe.miskythanis.backend.pedidos.CodigosPedidos;
import pe.miskythanis.backend.pedidos.EstadoPedido;

/**
 * Un pedido. Guarda una copia de los datos de contacto: editar al cliente después no
 * cambia lo que dice el pedido. Los cambios de estado pasan solo por los métodos de esta
 * clase, que rechazan las transiciones que no existen.
 */
@Entity
@Table(name = "pedido")
public class Pedido {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private String codigo;

	@Column(name = "token_seguimiento", nullable = false, updatable = false)
	private String tokenSeguimiento;

	@Column(name = "cliente_id", nullable = false)
	private Long clienteId;

	@Column(name = "usuario_id", updatable = false)
	private Long usuarioId;

	@Column(name = "nombre_contacto", nullable = false, updatable = false)
	private String nombreContacto;

	@Column(name = "telefono_contacto", nullable = false, updatable = false)
	private String telefonoContacto;

	@Column(name = "email_contacto", updatable = false)
	private String emailContacto;

	@Column(name = "distrito_id", nullable = false, updatable = false)
	private Long distritoId;

	@Column(updatable = false)
	private String direccion;

	@Column(updatable = false)
	private String referencia;

	@Column(updatable = false)
	private String nota;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private EstadoPedido estado;

	@Column(nullable = false, updatable = false)
	private BigDecimal subtotal;

	@Column(nullable = false, updatable = false)
	private BigDecimal total;

	@Column(name = "ip_origen", updatable = false)
	private String ipOrigen;

	@Column(name = "confirmado_at")
	private OffsetDateTime confirmadoEn;

	@Column(name = "en_camino_at")
	private OffsetDateTime enCaminoEn;

	@Column(name = "entregado_at")
	private OffsetDateTime entregadoEn;

	@Column(name = "cancelado_at")
	private OffsetDateTime canceladoEn;

	@Enumerated(EnumType.STRING)
	@Column(name = "cancelado_por")
	private CanceladoPor canceladoPor;

	@Column(name = "motivo_cancelacion")
	private String motivoCancelacion;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime actualizadoEn;

	@OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL)
	@OrderBy("id")
	private List<PedidoItem> items = new ArrayList<>();

	protected Pedido() {
	}

	/** Datos para crear un pedido; los montos se calculan con sus líneas. */
	public record Nuevo(
			String codigo,
			String tokenSeguimiento,
			Long clienteId,
			Long usuarioId,
			String nombreContacto,
			String telefonoContacto,
			String emailContacto,
			Long distritoId,
			String direccion,
			String referencia,
			String nota,
			String ipOrigen) {
	}

	/** Una línea del pedido nuevo, con el precio vigente. */
	public record LineaNueva(Long varianteId, String nombreProducto, String descripcionVariante,
			BigDecimal precioUnitario, int cantidad) {
	}

	public Pedido(Nuevo datos, List<LineaNueva> lineas, OffsetDateTime ahora) {
		this.codigo = datos.codigo();
		this.tokenSeguimiento = datos.tokenSeguimiento();
		this.clienteId = datos.clienteId();
		this.usuarioId = datos.usuarioId();
		this.nombreContacto = datos.nombreContacto();
		this.telefonoContacto = datos.telefonoContacto();
		this.emailContacto = datos.emailContacto();
		this.distritoId = datos.distritoId();
		this.direccion = datos.direccion();
		this.referencia = datos.referencia();
		this.nota = datos.nota();
		this.ipOrigen = datos.ipOrigen();
		this.estado = EstadoPedido.PENDIENTE;
		this.creadoEn = ahora;
		this.actualizadoEn = ahora;

		var suma = BigDecimal.ZERO;
		for (var linea : lineas) {
			var subtotalLinea = linea.precioUnitario().multiply(BigDecimal.valueOf(linea.cantidad()));
			items.add(new PedidoItem(this, linea.varianteId(), linea.nombreProducto(), linea.descripcionVariante(),
					linea.precioUnitario(), linea.cantidad(), subtotalLinea));
			suma = suma.add(subtotalLinea);
		}
		this.subtotal = suma;
		this.total = suma; // el delivery se coordina por WhatsApp y no se suma en la fase 1
	}

	// --- Cambios de estado ----------------------------------------------------------

	public void confirmar(OffsetDateTime ahora) {
		exigir(EstadoPedido.PENDIENTE, "confirmar");
		estado = EstadoPedido.CONFIRMADO;
		confirmadoEn = ahora;
		actualizadoEn = ahora;
	}

	public void marcarEnCamino(OffsetDateTime ahora) {
		exigir(EstadoPedido.CONFIRMADO, "marcar en camino");
		estado = EstadoPedido.EN_CAMINO;
		enCaminoEn = ahora;
		actualizadoEn = ahora;
	}

	public void entregar(OffsetDateTime ahora) {
		exigir(EstadoPedido.EN_CAMINO, "marcar como entregado");
		estado = EstadoPedido.ENTREGADO;
		entregadoEn = ahora;
		actualizadoEn = ahora;
	}

	public void cancelar(String motivo, CanceladoPor por, OffsetDateTime ahora) {
		if (estado.esFinal()) {
			throw transicionInvalida("cancelar");
		}
		estado = EstadoPedido.CANCELADO;
		canceladoEn = ahora;
		canceladoPor = por;
		motivoCancelacion = motivo;
		actualizadoEn = ahora;
	}

	/** El stock ya se descontó (confirmado o en camino): al cancelar hay que decidir qué pasa con él. */
	public boolean stockDescontado() {
		return estado == EstadoPedido.CONFIRMADO || estado == EstadoPedido.EN_CAMINO;
	}

	/** varianteId → unidades, para validar o mover el stock. */
	public Map<Long, Integer> cantidades() {
		var cantidades = new LinkedHashMap<Long, Integer>();
		items.forEach(i -> cantidades.merge(i.getVarianteId(), i.getCantidad(), Integer::sum));
		return cantidades;
	}

	public int unidades() {
		return items.stream().mapToInt(PedidoItem::getCantidad).sum();
	}

	private void exigir(EstadoPedido esperado, String accion) {
		if (estado != esperado) {
			throw transicionInvalida(accion);
		}
	}

	private ErrorNegocio transicionInvalida(String accion) {
		return new ErrorNegocio(HttpStatus.CONFLICT, CodigosPedidos.TRANSICION_INVALIDA,
				"No se puede " + accion + " un pedido en estado " + estado + ".")
				.con("estado", estado);
	}

	// --- Lectura --------------------------------------------------------------------

	public Long getId() {
		return id;
	}

	public String getCodigo() {
		return codigo;
	}

	public String getTokenSeguimiento() {
		return tokenSeguimiento;
	}

	public Long getClienteId() {
		return clienteId;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public String getNombreContacto() {
		return nombreContacto;
	}

	public String getTelefonoContacto() {
		return telefonoContacto;
	}

	public String getEmailContacto() {
		return emailContacto;
	}

	public Long getDistritoId() {
		return distritoId;
	}

	public String getDireccion() {
		return direccion;
	}

	public String getReferencia() {
		return referencia;
	}

	public String getNota() {
		return nota;
	}

	public EstadoPedido getEstado() {
		return estado;
	}

	public BigDecimal getSubtotal() {
		return subtotal;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public String getIpOrigen() {
		return ipOrigen;
	}

	public OffsetDateTime getConfirmadoEn() {
		return confirmadoEn;
	}

	public OffsetDateTime getEnCaminoEn() {
		return enCaminoEn;
	}

	public OffsetDateTime getEntregadoEn() {
		return entregadoEn;
	}

	public OffsetDateTime getCanceladoEn() {
		return canceladoEn;
	}

	public CanceladoPor getCanceladoPor() {
		return canceladoPor;
	}

	public String getMotivoCancelacion() {
		return motivoCancelacion;
	}

	public OffsetDateTime getCreadoEn() {
		return creadoEn;
	}

	public List<PedidoItem> getItems() {
		return Collections.unmodifiableList(items);
	}

}
