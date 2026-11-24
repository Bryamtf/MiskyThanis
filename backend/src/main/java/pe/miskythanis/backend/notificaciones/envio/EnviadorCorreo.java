package pe.miskythanis.backend.notificaciones.envio;

/** Proveedor que entrega el correo. Lanza una excepción si no se pudo enviar. */
public interface EnviadorCorreo {

	/**
	 * @param idCorreo id en la cola; sirve como clave de idempotencia para que un
	 *                 reintento no duplique el correo
	 */
	void enviar(long idCorreo, String destinatario, CorreoRenderizado correo);

}
