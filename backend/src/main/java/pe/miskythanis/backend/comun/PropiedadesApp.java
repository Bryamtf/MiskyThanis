package pe.miskythanis.backend.comun;

import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Propiedades propias de la aplicación (prefijo {@code app} en los application*.yml). */
@ConfigurationProperties("app")
public record PropiedadesApp(
		@DefaultValue("America/Lima") String zonaHoraria,
		@DefaultValue("http://localhost:5173") String frontendUrl,
		@DefaultValue Cors cors) {

	/** Zona horaria del negocio: el horario de la tienda se interpreta en esta zona. */
	public ZoneId zona() {
		return ZoneId.of(zonaHoraria);
	}

	/** Arma un enlace a una pantalla del frontend, por ejemplo {@code /verificar-email?token=...}. */
	public String enlaceFrontend(String rutaYParametros) {
		var base = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
		return base + rutaYParametros;
	}

	/** ¿El encabezado Origin de una petición corresponde a un dominio de la tienda? */
	public boolean origenPermitido(String origen) {
		return origen != null && cors.origenes().contains(origen);
	}

	/** Orígenes (dominios del frontend) a los que se les permite llamar a la API. */
	public record Cors(@DefaultValue List<String> origenes) {
	}

}
