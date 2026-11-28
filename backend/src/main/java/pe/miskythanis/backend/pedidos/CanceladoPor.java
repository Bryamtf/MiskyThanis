package pe.miskythanis.backend.pedidos;

/** Quién canceló un pedido. */
public enum CanceladoPor {

	/** Desde su página de seguimiento, mientras estaba pendiente. */
	CLIENTE,

	ADMIN,

	/** La tarea de expiración: siguió pendiente demasiado tiempo. */
	SISTEMA

}
