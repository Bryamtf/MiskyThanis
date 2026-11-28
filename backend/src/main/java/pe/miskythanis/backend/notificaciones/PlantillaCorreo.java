package pe.miskythanis.backend.notificaciones;

/**
 * Correos que sabe enviar el sistema. Cada uno espera ciertos datos:
 * <ul>
 * <li>{@link #VERIFICACION_EMAIL}: {@code nombre}, {@code enlace}, {@code horasValidez}</li>
 * <li>{@link #RESET_PASSWORD}: {@code nombre}, {@code enlace}, {@code minutosValidez}</li>
 * <li>{@link #PEDIDO_RECIBIDO}: {@code nombre}, {@code codigo}, {@code detalle} (una línea por
 * producto), {@code total}, {@code distrito}, {@code enlace} (seguimiento)</li>
 * <li>{@link #PEDIDO_NUEVO_ADMIN}: {@code codigo}, {@code nombre}, {@code telefono}, {@code distrito},
 * {@code direccion}, {@code detalle}, {@code total}, {@code nota}, {@code enlace} (el pedido en el panel)</li>
 * </ul>
 */
public enum PlantillaCorreo {
	VERIFICACION_EMAIL,
	RESET_PASSWORD,
	PEDIDO_RECIBIDO,
	/** Aviso al admin: llegó un pedido nuevo por confirmar. */
	PEDIDO_NUEVO_ADMIN
}
