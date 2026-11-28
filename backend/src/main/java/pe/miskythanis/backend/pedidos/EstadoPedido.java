package pe.miskythanis.backend.pedidos;

/**
 * <pre>
 * PENDIENTE → CONFIRMADO → EN_CAMINO → ENTREGADO
 *     └───────────┴────────────┴──→ CANCELADO
 * </pre>
 */
public enum EstadoPedido {

	/** Recién creado. El stock se validó pero no se descontó. */
	PENDIENTE,

	/** El admin lo confirmó por WhatsApp; aquí se descuenta el stock. */
	CONFIRMADO,

	EN_CAMINO,

	/** Cuenta para las métricas. */
	ENTREGADO,

	CANCELADO;

	public boolean esFinal() {
		return this == ENTREGADO || this == CANCELADO;
	}

}
