package pe.miskythanis.backend.usuarios;

/**
 * Evento: se creó una cuenta de cliente. El módulo {@code clientes} lo escuchará para
 * crear o enlazar el {@code cliente} por celular, dentro de la misma transacción.
 */
public record UsuarioRegistrado(Long usuarioId, String nombre, String email, String telefono) {
}
