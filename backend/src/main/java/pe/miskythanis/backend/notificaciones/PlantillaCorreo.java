package pe.miskythanis.backend.notificaciones;

/**
 * Correos que sabe enviar el sistema. Cada uno espera ciertos datos:
 * <ul>
 * <li>{@link #VERIFICACION_EMAIL}: {@code nombre}, {@code enlace}, {@code horasValidez}</li>
 * <li>{@link #RESET_PASSWORD}: {@code nombre}, {@code enlace}, {@code minutosValidez}</li>
 * <li>{@link #PEDIDO_RECIBIDO}: {@code nombre}, {@code codigo}, {@code detalle} (una línea por
 * producto), {@code total}, {@code distrito}, {@code enlace} (seguimiento)</li>
 * </ul>
 */
public enum PlantillaCorreo {
	VERIFICACION_EMAIL,
	RESET_PASSWORD,
	PEDIDO_RECIBIDO
}
