package pe.miskythanis.backend.comun.error;

/**
 * Códigos de error genéricos. Cada módulo define los suyos propios
 * (por ejemplo {@code STOCK_INSUFICIENTE} en pedidos).
 */
public final class CodigosError {

	public static final String VALIDACION = "VALIDACION";
	public static final String SOLICITUD_INVALIDA = "SOLICITUD_INVALIDA";
	public static final String NO_AUTENTICADO = "NO_AUTENTICADO";
	public static final String ACCESO_DENEGADO = "ACCESO_DENEGADO";
	public static final String NO_ENCONTRADO = "NO_ENCONTRADO";
	public static final String METODO_NO_PERMITIDO = "METODO_NO_PERMITIDO";
	public static final String TIPO_NO_SOPORTADO = "TIPO_NO_SOPORTADO";
	public static final String ARCHIVO_DEMASIADO_GRANDE = "ARCHIVO_DEMASIADO_GRANDE";
	public static final String CONFLICTO_CONCURRENTE = "CONFLICTO_CONCURRENTE";
	/** 429: se pasó un límite de peticiones (con {@code Retry-After}). */
	public static final String DEMASIADAS_SOLICITUDES = "DEMASIADAS_SOLICITUDES";
	/** 400: el anti-spam rechazó el formulario (campo trampa o envío demasiado rápido). */
	public static final String SOLICITUD_RECHAZADA = "SOLICITUD_RECHAZADA";
	public static final String ERROR_INTERNO = "ERROR_INTERNO";

	private CodigosError() {
	}

}
