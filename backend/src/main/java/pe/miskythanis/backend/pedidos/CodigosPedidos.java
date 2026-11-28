package pe.miskythanis.backend.pedidos;

/** Códigos de error del módulo de pedidos (propiedad {@code codigo} del ProblemDetail). */
public final class CodigosPedidos {

	public static final String TIENDA_CERRADA = "TIENDA_CERRADA";
	public static final String TIENDA_SIN_WHATSAPP = "TIENDA_SIN_WHATSAPP";
	public static final String PEDIDO_MINIMO = "PEDIDO_MINIMO";
	public static final String PRECIOS_CAMBIARON = "PRECIOS_CAMBIARON";
	public static final String PRODUCTO_NO_DISPONIBLE = "PRODUCTO_NO_DISPONIBLE";
	public static final String STOCK_INSUFICIENTE = "STOCK_INSUFICIENTE";
	public static final String CANTIDAD_MAXIMA = "CANTIDAD_MAXIMA";
	public static final String DEMASIADOS_PRODUCTOS = "DEMASIADOS_PRODUCTOS";
	public static final String TRANSICION_INVALIDA = "TRANSICION_INVALIDA";
	public static final String NO_SE_PUEDE_CANCELAR = "NO_SE_PUEDE_CANCELAR";
	public static final String ACCION_STOCK_REQUERIDA = "ACCION_STOCK_REQUERIDA";

	private CodigosPedidos() {
	}

}
