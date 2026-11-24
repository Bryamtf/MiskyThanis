package pe.miskythanis.backend.comun.web;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * Respuesta paginada estable para el frontend. Se pide con {@code ?page=0&size=20}
 * (la primera página es la 0; el tamaño máximo es 50).
 */
public record Pagina<T>(
		List<T> contenido,
		int pagina,
		int tamano,
		long totalElementos,
		int totalPaginas) {

	public static <T> Pagina<T> de(Page<T> page) {
		return new Pagina<>(page.getContent(), page.getNumber(), page.getSize(),
				page.getTotalElements(), page.getTotalPages());
	}

	public static <E, T> Pagina<T> de(Page<E> page, Function<E, T> convertir) {
		return de(page.map(convertir));
	}

}
