package pe.miskythanis.backend.usuarios;

/**
 * Evento: el usuario cambió su nombre en "Mis datos". El módulo {@code clientes} lo escucha
 * para que el checkout precargue el nombre nuevo (el cliente guarda su propia copia).
 */
public record NombreCambiado(Long usuarioId, String nombre) {
}
