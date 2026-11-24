package pe.miskythanis.backend.configuracion;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

import pe.miskythanis.backend.configuracion.EstadoTienda.Motivo;

/** Lógica pura para saber si la tienda está abierta; no depende de la base de datos. */
final class CalculadoraEstadoTienda {

	private CalculadoraEstadoTienda() {
	}

	/** @param ahora el momento actual, ya en la zona horaria del negocio */
	static EstadoTienda calcular(ModoTienda modo, Horario horario, ZonedDateTime ahora) {
		return switch (modo) {
			case ABIERTA -> new EstadoTienda(true, Motivo.ABIERTA_MANUAL, null, null);
			case CERRADA -> new EstadoTienda(false, Motivo.CERRADA_MANUAL, null, null);
			case AUTOMATICO -> segunHorario(horario, ahora);
		};
	}

	private static EstadoTienda segunHorario(Horario horario, ZonedDateTime ahora) {
		var hoy = ahora.toLocalDate();
		var hora = ahora.toLocalTime();
		for (var tramo : horario.de(hoy.getDayOfWeek())) {
			if (!hora.isBefore(tramo.desde()) && hora.isBefore(tramo.hasta())) {
				return new EstadoTienda(true, Motivo.EN_HORARIO, en(hoy, tramo.hasta(), ahora), null);
			}
		}
		return new EstadoTienda(false, Motivo.FUERA_DE_HORARIO, null, proximaApertura(horario, ahora));
	}

	/** Busca el siguiente inicio de tramo en los próximos 7 días; null si el horario está vacío. */
	private static OffsetDateTime proximaApertura(Horario horario, ZonedDateTime ahora) {
		var hoy = ahora.toLocalDate();
		var hora = ahora.toLocalTime();
		for (int d = 0; d <= 7; d++) {
			var dia = hoy.plusDays(d);
			boolean esHoy = d == 0;
			var inicio = horario.de(dia.getDayOfWeek()).stream()
					.map(Horario.Tramo::desde)
					.filter(desde -> !esHoy || desde.isAfter(hora))
					.findFirst();
			if (inicio.isPresent()) {
				return en(dia, inicio.get(), ahora);
			}
		}
		return null;
	}

	private static OffsetDateTime en(LocalDate dia, LocalTime hora, ZonedDateTime referencia) {
		return ZonedDateTime.of(dia, hora, referencia.getZone()).toOffsetDateTime();
	}

}
