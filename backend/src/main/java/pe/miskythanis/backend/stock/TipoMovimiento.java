package pe.miskythanis.backend.stock;

public enum TipoMovimiento {

	/** Llegó mercadería (suma). */
	ENTRADA,

	/** Se confirmó un pedido (resta). */
	SALIDA_PEDIDO,

	/** Se canceló un pedido ya confirmado y el producto vuelve (suma). */
	DEVOLUCION,

	/** Corrección manual tras contar (suma o resta). */
	AJUSTE,

	/** Pérdida: vencido, roto, derramado (resta). */
	MERMA;

	/** Los que el admin puede registrar a mano; los demás los genera el sistema con los pedidos. */
	public boolean esManual() {
		return this == ENTRADA || this == AJUSTE || this == MERMA;
	}

}
