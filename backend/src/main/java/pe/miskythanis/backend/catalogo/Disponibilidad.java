package pe.miskythanis.backend.catalogo;

import java.util.Collection;

/**
 * Lo que ve el cliente sobre el stock. Nunca se muestra la cantidad exacta.
 */
public enum Disponibilidad {

	DISPONIBLE,

	/** Quedan pocas: el stock está en el mínimo o por debajo, pero no en cero. */
	ULTIMAS_UNIDADES,

	AGOTADO;

	public static Disponibilidad de(int stock, int stockMinimo) {
		if (stock <= 0) {
			return AGOTADO;
		}
		return stock <= stockMinimo ? ULTIMAS_UNIDADES : DISPONIBLE;
	}

	/** Disponibilidad de un producto: la mejor entre sus variantes. */
	public static Disponibilidad mejor(Collection<Disponibilidad> valores) {
		return valores.stream().min(Enum::compareTo).orElse(AGOTADO);
	}

}
