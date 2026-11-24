package pe.miskythanis.backend.usuarios;

import java.time.OffsetDateTime;

/**
 * Resultado de iniciar sesión, registrarse o renovar: el token de acceso (va en el
 * cuerpo de la respuesta) y el de renovación (va solo en la cookie).
 */
public record SesionEmitida(
		String tokenAcceso,
		OffsetDateTime accesoExpira,
		String tokenRenovacion,
		OffsetDateTime renovacionExpira,
		PerfilUsuario perfil) {
}
