package pe.miskythanis.backend.comun.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Arma la página pedida con {@code ?page=0&size=20}, sin pasarse de los límites. */
public final class Paginacion {

	public static final int TAMANO_POR_DEFECTO = 20;
	public static final int TAMANO_MAXIMO = 50;

	private Paginacion() {
	}

	public static Pageable de(int page, int size) {
		return de(page, size, Sort.unsorted());
	}

	public static Pageable de(int page, int size, Sort orden) {
		var tamano = size <= 0 ? TAMANO_POR_DEFECTO : Math.min(size, TAMANO_MAXIMO);
		return PageRequest.of(Math.max(page, 0), tamano, orden);
	}

}
