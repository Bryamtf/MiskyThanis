package pe.miskythanis.backend.usuarios;

import java.time.OffsetDateTime;

/** Cuerpo de respuesta al abrir una sesión. El token de renovación no va aquí: viaja solo en la cookie. */
public record SesionRespuesta(
		String accessToken,
		String tipo,
		OffsetDateTime expiraEn,
		PerfilUsuario usuario) {

	public static SesionRespuesta de(SesionEmitida sesion) {
		return new SesionRespuesta(sesion.tokenAcceso(), "Bearer", sesion.accesoExpira(), sesion.perfil());
	}

}
