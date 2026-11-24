package pe.miskythanis.backend.usuarios;

/** Datos de la cuenta que ve el propio usuario (GET /me). */
public record PerfilUsuario(
		Long id,
		String nombre,
		String email,
		Rol rol,
		boolean emailVerificado) {
}
