package pe.miskythanis.backend.configuracion;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.comun.error.ErrorNegocio;
import pe.miskythanis.backend.configuracion.datos.Parametro;
import pe.miskythanis.backend.configuracion.datos.ParametroRepositorio;
import tools.jackson.databind.json.JsonMapper;

/**
 * API pública del módulo de configuración: los demás módulos la usan para saber si la
 * tienda está abierta, el pedido mínimo, el WhatsApp de la tienda, etc.
 */
@Service
@Transactional(readOnly = true)
public class ConfiguracionTienda {

	static final String WHATSAPP_TIENDA = "whatsapp_tienda";
	static final String MODO_TIENDA = "modo_tienda";
	static final String HORARIO = "horario";
	static final String PEDIDO_MINIMO = "pedido_minimo";
	static final String HORAS_EXPIRACION_PENDIENTE = "horas_expiracion_pendiente";

	private final ParametroRepositorio repositorio;
	private final JsonMapper json;
	private final Clock reloj;
	private final ZoneId zona;

	ConfiguracionTienda(ParametroRepositorio repositorio, JsonMapper json, Clock reloj, PropiedadesApp propiedades) {
		this.repositorio = repositorio;
		this.json = json;
		this.reloj = reloj;
		this.zona = propiedades.zona();
	}

	/** ¿La tienda acepta pedidos ahora mismo? */
	public EstadoTienda estadoActual() {
		var ajustes = ajustes();
		var ahora = ZonedDateTime.now(reloj).withZoneSameInstant(zona);
		return CalculadoraEstadoTienda.calcular(ajustes.modoTienda(), ajustes.horario(), ahora);
	}

	public AjustesTienda ajustes() {
		var valores = repositorio.findAll().stream()
				.collect(Collectors.toMap(Parametro::getClave, Parametro::getValor));
		return new AjustesTienda(
				leer(valores, WHATSAPP_TIENDA, Function.identity()),
				leer(valores, MODO_TIENDA, ModoTienda::valueOf),
				leer(valores, HORARIO, v -> json.readValue(v, Horario.class)),
				leer(valores, PEDIDO_MINIMO, BigDecimal::new),
				leer(valores, HORAS_EXPIRACION_PENDIENTE, Integer::valueOf));
	}

	/** Reemplaza todos los ajustes. Los datos ya vienen validados por anotaciones. */
	@Transactional
	public AjustesTienda actualizar(AjustesTienda nuevos) {
		var errores = nuevos.horario().errores();
		if (!errores.isEmpty()) {
			throw new ErrorNegocio(HttpStatus.BAD_REQUEST, "HORARIO_INVALIDO", String.join(". ", errores))
					.con("errores", errores);
		}

		var ahora = OffsetDateTime.now(reloj);
		guardar(WHATSAPP_TIENDA, nuevos.whatsappTienda(), ahora);
		guardar(MODO_TIENDA, nuevos.modoTienda().name(), ahora);
		guardar(HORARIO, json.writeValueAsString(nuevos.horario()), ahora);
		guardar(PEDIDO_MINIMO, nuevos.pedidoMinimo().setScale(2).toPlainString(), ahora);
		guardar(HORAS_EXPIRACION_PENDIENTE, nuevos.horasExpiracionPendiente().toString(), ahora);
		return ajustes();
	}

	private void guardar(String clave, String valor, OffsetDateTime ahora) {
		repositorio.findById(clave).ifPresentOrElse(
				p -> p.cambiarValor(valor, ahora),
				() -> repositorio.save(new Parametro(clave, valor, ahora)));
	}

	private static <T> T leer(Map<String, String> valores, String clave, Function<String, T> convertir) {
		var valor = valores.get(clave);
		if (valor == null) {
			throw new IllegalStateException("Falta la configuración '" + clave + "' en la base de datos");
		}
		return convertir.apply(valor);
	}

}
