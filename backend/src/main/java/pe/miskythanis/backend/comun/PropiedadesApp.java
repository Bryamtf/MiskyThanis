package pe.miskythanis.backend.comun;

import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Propiedades propias de la aplicación (prefijo {@code app} en los application*.yml). */
@ConfigurationProperties("app")
public record PropiedadesApp(
		@DefaultValue("America/Lima") String zonaHoraria,
		@DefaultValue Cors cors) {

	/** Zona horaria del negocio: el horario de la tienda se interpreta en esta zona. */
	public ZoneId zona() {
		return ZoneId.of(zonaHoraria);
	}

	/** Orígenes (dominios del frontend) a los que se les permite llamar a la API. */
	public record Cors(@DefaultValue List<String> origenes) {
	}

}
