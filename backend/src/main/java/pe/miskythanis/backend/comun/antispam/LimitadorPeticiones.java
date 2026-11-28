package pe.miskythanis.backend.comun.antispam;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import pe.miskythanis.backend.comun.antispam.PropiedadesAntispam.Regla;
import pe.miskythanis.backend.comun.error.DemasiadasSolicitudes;

/**
 * Límites de peticiones en memoria (Bucket4j). Cada límite guarda un contador por clave
 * (una IP, un correo, un celular); los que nadie usa se borran solos (Caffeine). Si el
 * servidor se reinicia, los contadores vuelven a cero.
 */
@Component
public class LimitadorPeticiones {

	private static final int MAX_CLAVES_POR_LIMITE = 100_000;

	private final boolean activo;
	private final Map<Limite, Regla> reglas = new EnumMap<>(Limite.class);
	private final Map<Limite, Cache<String, Bucket>> contadores = new EnumMap<>(Limite.class);

	LimitadorPeticiones(PropiedadesAntispam propiedades) {
		this.activo = propiedades.activo();
		for (var limite : Limite.values()) {
			var regla = propiedades.limites().get(limite.clave());
			if (regla == null || regla.capacidad() <= 0 || regla.periodo() == null || regla.periodo().isZero()) {
				throw new IllegalStateException(
						"Falta o es inválido app.antispam.limites." + limite.clave() + " (capacidad y periodo)");
			}
			reglas.put(limite, regla);
			contadores.put(limite, Caffeine.newBuilder()
					.expireAfterAccess(regla.periodo())
					.maximumSize(MAX_CLAVES_POR_LIMITE)
					.build());
		}
	}

	/**
	 * Cuenta una petición.
	 *
	 * @param clave lo que se limita (IP, correo, celular…); se compara sin mayúsculas
	 * @throws DemasiadasSolicitudes 429 si ya no quedan peticiones en el periodo
	 */
	public void consumir(Limite limite, String clave) {
		if (!activo) {
			return;
		}
		var normalizada = clave == null ? "" : clave.trim().toLowerCase(Locale.ROOT);
		var contador = contadores.get(limite).get(normalizada, k -> nuevo(reglas.get(limite)));
		var resultado = contador.tryConsumeAndReturnRemaining(1);
		if (!resultado.isConsumed()) {
			var segundos = (resultado.getNanosToWaitForRefill() + 999_999_999L) / 1_000_000_000L;
			throw new DemasiadasSolicitudes(segundos);
		}
	}

	/** Vacía todos los contadores (para las pruebas). */
	public void reiniciar() {
		contadores.values().forEach(Cache::invalidateAll);
	}

	/** "N cada periodo": al terminar el periodo se recargan todas de una vez. */
	private static Bucket nuevo(Regla regla) {
		return Bucket.builder()
				.addLimit(Bandwidth.builder()
						.capacity(regla.capacidad())
						.refillIntervally(regla.capacidad(), regla.periodo())
						.build())
				.build();
	}

}
