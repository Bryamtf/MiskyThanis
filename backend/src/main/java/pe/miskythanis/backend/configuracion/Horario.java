package pe.miskythanis.backend.configuracion;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Horario semanal de atención en hora de Lima. Cada día tiene cero o más tramos;
 * un día sin tramos está cerrado. Los tramos no cruzan la medianoche.
 */
public record Horario(
		@NotNull(message = "Falta el horario del lunes") List<@Valid @NotNull Tramo> lun,
		@NotNull(message = "Falta el horario del martes") List<@Valid @NotNull Tramo> mar,
		@NotNull(message = "Falta el horario del miércoles") List<@Valid @NotNull Tramo> mie,
		@NotNull(message = "Falta el horario del jueves") List<@Valid @NotNull Tramo> jue,
		@NotNull(message = "Falta el horario del viernes") List<@Valid @NotNull Tramo> vie,
		@NotNull(message = "Falta el horario del sábado") List<@Valid @NotNull Tramo> sab,
		@NotNull(message = "Falta el horario del domingo") List<@Valid @NotNull Tramo> dom) {

	/** Un tramo de atención: desde (incluido) hasta (excluido). */
	public record Tramo(
			@NotNull(message = "Falta la hora de inicio") @JsonFormat(pattern = "HH:mm") LocalTime desde,
			@NotNull(message = "Falta la hora de fin") @JsonFormat(pattern = "HH:mm") LocalTime hasta) {
	}

	/** Tramos del día, ordenados por hora de inicio. */
	public List<Tramo> de(DayOfWeek dia) {
		var tramos = switch (dia) {
			case MONDAY -> lun;
			case TUESDAY -> mar;
			case WEDNESDAY -> mie;
			case THURSDAY -> jue;
			case FRIDAY -> vie;
			case SATURDAY -> sab;
			case SUNDAY -> dom;
		};
		return tramos.stream().sorted(Comparator.comparing(Tramo::desde)).toList();
	}

	/** Problemas de coherencia del horario; vacío si es válido. */
	public List<String> errores() {
		var errores = new ArrayList<String>();
		for (var dia : DayOfWeek.values()) {
			var nombre = nombreDia(dia);
			var tramos = de(dia);
			for (var tramo : tramos) {
				if (!tramo.desde().isBefore(tramo.hasta())) {
					errores.add(nombre + ": la hora de inicio (" + tramo.desde()
							+ ") debe ser anterior a la de fin (" + tramo.hasta() + ")");
				}
			}
			for (int i = 1; i < tramos.size(); i++) {
				if (tramos.get(i).desde().isBefore(tramos.get(i - 1).hasta())) {
					errores.add(nombre + ": los tramos se superponen");
				}
			}
		}
		return errores;
	}

	private static String nombreDia(DayOfWeek dia) {
		return switch (dia) {
			case MONDAY -> "lunes";
			case TUESDAY -> "martes";
			case WEDNESDAY -> "miércoles";
			case THURSDAY -> "jueves";
			case FRIDAY -> "viernes";
			case SATURDAY -> "sábado";
			case SUNDAY -> "domingo";
		};
	}

}
