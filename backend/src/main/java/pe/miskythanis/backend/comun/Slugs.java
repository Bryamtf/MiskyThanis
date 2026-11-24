package pe.miskythanis.backend.comun;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/** Convierte nombres en identificadores para URLs: "Yogurt Griego Limón" → "yogurt-griego-limon". */
public final class Slugs {

	private static final int LARGO_MAXIMO = 100;

	private Slugs() {
	}

	public static String de(String texto) {
		var sinTildes = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "");
		var slug = sinTildes.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("(^-+|-+$)", "");
		if (slug.length() > LARGO_MAXIMO) {
			slug = slug.substring(0, LARGO_MAXIMO).replaceAll("-+$", "");
		}
		return slug.isEmpty() ? "item" : slug;
	}

	/**
	 * Slug que todavía no existe: si "fresa" está ocupado prueba "fresa-2", "fresa-3"…
	 *
	 * @param ocupado dice si un slug ya está en uso
	 */
	public static String unico(String texto, Predicate<String> ocupado) {
		var base = de(texto);
		var candidato = base;
		for (int i = 2; ocupado.test(candidato); i++) {
			candidato = base + "-" + i;
		}
		return candidato;
	}

}
