package pe.miskythanis.backend.comun.error;

import org.springframework.http.HttpStatus;

public class RecursoNoEncontrado extends ErrorNegocio {

	public RecursoNoEncontrado(String detalle) {
		super(HttpStatus.NOT_FOUND, CodigosError.NO_ENCONTRADO, detalle);
	}

}
