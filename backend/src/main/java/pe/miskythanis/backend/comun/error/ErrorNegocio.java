package pe.miskythanis.backend.comun.error;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;

/**
 * Error esperado de una regla de negocio. Se responde como ProblemDetail con un
 * {@code codigo} legible por el frontend.
 */
public class ErrorNegocio extends RuntimeException {

	private final HttpStatus estado;
	private final String codigo;
	private final Map<String, Object> extras = new LinkedHashMap<>();

	public ErrorNegocio(HttpStatus estado, String codigo, String detalle) {
		super(detalle);
		this.estado = estado;
		this.codigo = codigo;
	}

	/** Agrega un dato extra a la respuesta (por ejemplo, el stock disponible). */
	public ErrorNegocio con(String clave, Object valor) {
		extras.put(clave, valor);
		return this;
	}

	public HttpStatus getEstado() {
		return estado;
	}

	public String getCodigo() {
		return codigo;
	}

	public Map<String, Object> getExtras() {
		return extras;
	}

}
