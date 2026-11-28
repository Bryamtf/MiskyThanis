package pe.miskythanis.backend.comun.error;

import org.springframework.http.HttpStatus;

/** 429: se pasó un límite de peticiones. La respuesta lleva el encabezado {@code Retry-After}. */
public class DemasiadasSolicitudes extends ErrorNegocio {

	private final long segundosParaReintentar;

	public DemasiadasSolicitudes(long segundosParaReintentar) {
		super(HttpStatus.TOO_MANY_REQUESTS, CodigosError.DEMASIADAS_SOLICITUDES,
				"Hiciste demasiados intentos seguidos. Espera un momento y vuelve a intentarlo.");
		this.segundosParaReintentar = Math.max(1, segundosParaReintentar);
		con("reintentarEnSegundos", this.segundosParaReintentar);
	}

	public long getSegundosParaReintentar() {
		return segundosParaReintentar;
	}

}
