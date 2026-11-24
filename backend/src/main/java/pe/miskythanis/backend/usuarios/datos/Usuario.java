package pe.miskythanis.backend.usuarios.datos;

import java.time.Duration;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.miskythanis.backend.usuarios.Rol;

@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nombre;

	/** Siempre en minúsculas. */
	@Column(nullable = false)
	private String email;

	@Column(name = "password_hash", nullable = false)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Rol rol;

	@Column(name = "email_verificado_at")
	private OffsetDateTime emailVerificadoEn;

	@Column(name = "intentos_fallidos", nullable = false)
	private int intentosFallidos;

	@Column(name = "bloqueado_hasta")
	private OffsetDateTime bloqueadoHasta;

	@Column(nullable = false)
	private boolean activo;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime actualizadoEn;

	protected Usuario() {
	}

	public Usuario(String nombre, String email, String passwordHash, Rol rol, OffsetDateTime ahora) {
		this.nombre = nombre;
		this.email = email;
		this.passwordHash = passwordHash;
		this.rol = rol;
		this.activo = true;
		this.creadoEn = ahora;
		this.actualizadoEn = ahora;
	}

	public boolean estaBloqueado(OffsetDateTime ahora) {
		return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
	}

	/** Suma un intento fallido; al llegar al máximo bloquea la cuenta un tiempo y reinicia el contador. */
	public void registrarLoginFallido(OffsetDateTime ahora, int maxIntentos, Duration duracionBloqueo) {
		intentosFallidos++;
		if (intentosFallidos >= maxIntentos) {
			bloqueadoHasta = ahora.plus(duracionBloqueo);
			intentosFallidos = 0;
		}
		actualizadoEn = ahora;
	}

	public void registrarLoginExitoso(OffsetDateTime ahora) {
		if (intentosFallidos != 0 || bloqueadoHasta != null) {
			intentosFallidos = 0;
			bloqueadoHasta = null;
			actualizadoEn = ahora;
		}
	}

	/** Nueva contraseña; también levanta cualquier bloqueo. */
	public void cambiarPassword(String nuevoHash, OffsetDateTime ahora) {
		passwordHash = nuevoHash;
		intentosFallidos = 0;
		bloqueadoHasta = null;
		actualizadoEn = ahora;
	}

	public void marcarEmailVerificado(OffsetDateTime ahora) {
		if (emailVerificadoEn == null) {
			emailVerificadoEn = ahora;
			actualizadoEn = ahora;
		}
	}

	public void cambiarNombre(String nuevoNombre, OffsetDateTime ahora) {
		nombre = nuevoNombre;
		actualizadoEn = ahora;
	}

	public boolean isEmailVerificado() {
		return emailVerificadoEn != null;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public Rol getRol() {
		return rol;
	}

	public OffsetDateTime getBloqueadoHasta() {
		return bloqueadoHasta;
	}

	public boolean isActivo() {
		return activo;
	}

}
