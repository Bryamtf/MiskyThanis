package pe.miskythanis.backend.notificaciones;

import java.util.Map;

/**
 * API pública del módulo de notificaciones.
 * <p>
 * El correo se guarda en la cola dentro de la transacción de quien llama: si esa
 * transacción se revierte, el correo tampoco sale. Una tarea programada lo envía
 * unos segundos después y lo reintenta si el proveedor falla.
 */
public interface ColaCorreos {

	void encolar(String destinatario, PlantillaCorreo plantilla, Map<String, Object> datos);

}
