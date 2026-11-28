package pe.miskythanis.backend.comun.antispam;

/**
 * Límites de peticiones. Los valores (cuántas y cada cuánto) están en
 * {@code app.antispam.limites} del application.yml, bajo la {@link #clave()}.
 */
public enum Limite {

	/** POST /pedidos, por IP. */
	PEDIDOS_IP("pedidos-ip"),

	/** POST /pedidos, por el celular real del pedido (con sesión, el de la cuenta). */
	PEDIDOS_CELULAR("pedidos-celular"),

	/** POST /pedidos/consultar, por IP. */
	CONSULTAR_IP("consultar-ip"),

	/** POST /auth/login, por IP + correo. */
	LOGIN("login"),

	/** POST /auth/registro, por IP. */
	REGISTRO_IP("registro-ip"),

	/** POST /auth/olvide-password, por correo. */
	OLVIDE_CORREO("olvide-correo"),

	/** POST /auth/reenviar-verificacion, por correo. */
	REENVIAR_CORREO("reenviar-correo"),

	/** POST /auth/refresh, por IP. */
	REFRESH_IP("refresh-ip"),

	/** POST /carrito/validar, por IP. */
	CARRITO_IP("carrito-ip"),

	/** GET /pedidos/seguimiento/{token}, por IP. */
	SEGUIMIENTO_IP("seguimiento-ip"),

	/** POST /pedidos/seguimiento/{token}/cancelar, por IP. */
	CANCELAR_IP("cancelar-ip");

	private final String clave;

	Limite(String clave) {
		this.clave = clave;
	}

	public String clave() {
		return clave;
	}

}
