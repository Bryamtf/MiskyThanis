package pe.miskythanis.backend.comun.antispam;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Anti-spam (prefijo {@code app.antispam}).
 *
 * @param activo              false solo en las pruebas que no prueban el anti-spam
 * @param secreto             clave para firmar el token del formulario (ANTISPAM_SECRETO en producción)
 * @param tiempoMinimo        un formulario enviado antes de esto no lo llenó una persona
 * @param vigenciaFormulario  cuánto sirve un token de formulario
 * @param limites             nombre del límite ({@link Limite#clave()}) → capacidad y periodo
 */
@ConfigurationProperties("app.antispam")
public record PropiedadesAntispam(
		@DefaultValue("true") boolean activo,
		String secreto,
		@DefaultValue("PT3S") Duration tiempoMinimo,
		@DefaultValue("PT2H") Duration vigenciaFormulario,
		@DefaultValue Map<String, Regla> limites) {

	/** "{@code capacidad} peticiones cada {@code periodo}". */
	public record Regla(int capacidad, Duration periodo) {
	}

}
