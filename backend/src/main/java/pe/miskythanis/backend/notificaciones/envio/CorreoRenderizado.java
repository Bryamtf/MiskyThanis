package pe.miskythanis.backend.notificaciones.envio;

/** Un correo listo para enviar: asunto, versión HTML y versión de texto plano. */
public record CorreoRenderizado(String asunto, String html, String texto) {
}
