package pe.miskythanis.backend.clientes.datos;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Una persona, identificada por su celular. Puede estar enlazada a una cuenta
 * ({@code usuarioId}) o tener una cuenta esperando la unión del historial
 * ({@code usuarioPendienteId}), nunca las dos cosas a la vez.
 */
@Entity
@Table(name = "cliente")
public class Cliente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String telefono;

	@Column(nullable = false)
	private String nombre;

	@Column(name = "usuario_id")
	private Long usuarioId;

	@Column(name = "usuario_pendiente_id")
	private Long usuarioPendienteId;

	@Column(name = "distrito_id")
	private Long distritoId;

	private String direccion;

	private String referencia;

	@Column(name = "ultimo_pedido_at")
	private OffsetDateTime ultimoPedidoEn;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime actualizadoEn;

	protected Cliente() {
	}

	/** Cliente nuevo creado al registrarse una cuenta con un celular que no existía. */
	public Cliente(String telefono, String nombre, Long usuarioId, OffsetDateTime ahora) {
		this.telefono = telefono;
		this.nombre = nombre;
		this.usuarioId = usuarioId;
		this.creadoEn = ahora;
		this.actualizadoEn = ahora;
	}

	public boolean esInvitado() {
		return usuarioId == null;
	}

	public void actualizarDatos(String nombre, Long distritoId, String direccion, String referencia,
			OffsetDateTime ahora) {
		this.nombre = nombre;
		this.distritoId = distritoId;
		this.direccion = direccion;
		this.referencia = referencia;
		this.actualizadoEn = ahora;
	}

	public void actualizarDireccion(Long distritoId, String direccion, String referencia, OffsetDateTime ahora) {
		actualizarDatos(nombre, distritoId, direccion, referencia, ahora);
	}

	/** Una cuenta nueva usa el celular de este invitado: la unión espera a que el admin confirme. */
	public void marcarUnionPendiente(Long usuarioId, OffsetDateTime ahora) {
		this.usuarioPendienteId = usuarioId;
		this.actualizadoEn = ahora;
	}

	/** Enlaza la cuenta (y con ella todo el historial de este celular). */
	public void enlazarCuenta(Long usuarioId, OffsetDateTime ahora) {
		this.usuarioId = usuarioId;
		this.usuarioPendienteId = null;
		this.actualizadoEn = ahora;
	}

	public void cambiarTelefono(String telefono, OffsetDateTime ahora) {
		this.telefono = telefono;
		this.actualizadoEn = ahora;
	}

	public void registrarPedido(OffsetDateTime cuando) {
		if (cuando != null && (ultimoPedidoEn == null || cuando.isAfter(ultimoPedidoEn))) {
			this.ultimoPedidoEn = cuando;
		}
	}

	public Long getId() {
		return id;
	}

	public String getTelefono() {
		return telefono;
	}

	public String getNombre() {
		return nombre;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public Long getUsuarioPendienteId() {
		return usuarioPendienteId;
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

	public OffsetDateTime getUltimoPedidoEn() {
		return ultimoPedidoEn;
	}

	public OffsetDateTime getCreadoEn() {
		return creadoEn;
	}

}
