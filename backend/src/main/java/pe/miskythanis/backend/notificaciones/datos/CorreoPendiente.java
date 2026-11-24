package pe.miskythanis.backend.notificaciones.datos;

import java.time.Duration;
import java.time.OffsetDateTime;

import org.hibernate.annotations.ColumnTransformer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.miskythanis.backend.notificaciones.PlantillaCorreo;

@Entity
@Table(name = "correo_pendiente")
public class CorreoPendiente {

	public enum Estado {
		PENDIENTE, ENVIADO, FALLIDO
	}

	private static final int LARGO_MAXIMO_ERROR = 1000;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String destinatario;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private PlantillaCorreo plantilla;

	/** JSON con los datos de la plantilla. */
	@Column(nullable = false, columnDefinition = "jsonb")
	@ColumnTransformer(write = "?::jsonb")
	private String datos;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Estado estado;

	@Column(nullable = false)
	private int intentos;

	@Column(name = "ultimo_error")
	private String ultimoError;

	@Column(name = "proximo_intento_at", nullable = false)
	private OffsetDateTime proximoIntentoEn;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime creadoEn;

	@Column(name = "enviado_at")
	private OffsetDateTime enviadoEn;

	protected CorreoPendiente() {
	}

	public CorreoPendiente(String destinatario, PlantillaCorreo plantilla, String datosJson, OffsetDateTime ahora) {
		this.destinatario = destinatario;
		this.plantilla = plantilla;
		this.datos = datosJson;
		this.estado = Estado.PENDIENTE;
		this.intentos = 0;
		this.proximoIntentoEn = ahora;
		this.creadoEn = ahora;
	}

	/** Marca el correo como enviado y borra sus datos (pueden traer enlaces con tokens). */
	public void marcarEnviado(OffsetDateTime ahora) {
		this.estado = Estado.ENVIADO;
		this.intentos++;
		this.enviadoEn = ahora;
		this.ultimoError = null;
		this.datos = "{}";
	}

	/** Reintenta con espera creciente (1, 2, 4, 8… minutos) hasta agotar los intentos. */
	public void registrarFallo(String error, OffsetDateTime ahora, int maxIntentos) {
		this.intentos++;
		this.ultimoError = error == null ? "Error desconocido"
				: error.substring(0, Math.min(error.length(), LARGO_MAXIMO_ERROR));
		if (intentos >= maxIntentos) {
			this.estado = Estado.FALLIDO;
			this.datos = "{}";
		} else {
			this.proximoIntentoEn = ahora.plus(Duration.ofMinutes(1L << (intentos - 1)));
		}
	}

	public Long getId() {
		return id;
	}

	public String getDestinatario() {
		return destinatario;
	}

	public PlantillaCorreo getPlantilla() {
		return plantilla;
	}

	public String getDatos() {
		return datos;
	}

	public Estado getEstado() {
		return estado;
	}

	public int getIntentos() {
		return intentos;
	}

}
