package pe.miskythanis.backend.configuracion;

import java.time.OffsetDateTime;

/**
 * Si la tienda acepta pedidos en este momento y por qué.
 *
 * @param cierraA         cuándo cierra, si está abierta por horario
 * @param proximaApertura cuándo vuelve a abrir, si está cerrada por horario
 */
public record EstadoTienda(
		boolean abierta,
		Motivo motivo,
		OffsetDateTime cierraA,
		OffsetDateTime proximaApertura) {

	public enum Motivo {
		EN_HORARIO,
		FUERA_DE_HORARIO,
		ABIERTA_MANUAL,
		CERRADA_MANUAL
	}

}
