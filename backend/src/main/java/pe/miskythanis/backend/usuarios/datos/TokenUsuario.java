package pe.miskythanis.backend.usuarios.datos;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Token de un solo uso. Solo se guarda el hash; {@code usado_at} sirve también para revocarlo. */
@Entity
@Table(name = "token_usuario")
public class TokenUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoToken tipo;

	@Column(name = "token_hash", nullable = false)
	private String tokenHash;

	@Column(name = "expira_at", nullable = false)
	private OffsetDateTime expiraEn;

	@Column(name = "usado_at")
	private OffsetDateTime usadoEn;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	protected TokenUsuario() {
	}

	public TokenUsuario(Usuario usuario, TipoToken tipo, String tokenHash, OffsetDateTime expiraEn,
			OffsetDateTime ahora) {
		this.usuario = usuario;
		this.tipo = tipo;
		this.tokenHash = tokenHash;
		this.expiraEn = expiraEn;
		this.creadoEn = ahora;
	}

	public boolean vigente(OffsetDateTime ahora) {
		return usadoEn == null && expiraEn.isAfter(ahora);
	}

	public boolean expirado(OffsetDateTime ahora) {
		return !expiraEn.isAfter(ahora);
	}

	public void marcarUsado(OffsetDateTime ahora) {
		if (usadoEn == null) {
			usadoEn = ahora;
		}
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public TipoToken getTipo() {
		return tipo;
	}

	public OffsetDateTime getUsadoEn() {
		return usadoEn;
	}

}
