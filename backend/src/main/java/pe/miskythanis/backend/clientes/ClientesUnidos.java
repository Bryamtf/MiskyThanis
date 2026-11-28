package pe.miskythanis.backend.clientes;

/**
 * Evento: el admin unió dos clientes al cambiar un celular. Se publica dentro de la
 * transacción y antes de borrar el cliente de origen: el módulo de pedidos lo escucha y
 * pasa los pedidos de {@code origenId} a {@code destinoId}.
 */
public record ClientesUnidos(Long origenId, Long destinoId) {
}
