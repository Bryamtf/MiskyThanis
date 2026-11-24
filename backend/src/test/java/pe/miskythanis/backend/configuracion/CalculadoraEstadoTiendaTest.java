package pe.miskythanis.backend.configuracion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import pe.miskythanis.backend.configuracion.EstadoTienda.Motivo;
import pe.miskythanis.backend.configuracion.Horario.Tramo;

class CalculadoraEstadoTiendaTest {

	private static final ZoneId LIMA = ZoneId.of("America/Lima");

	// Lunes a sábado 09:00–13:00 y 15:00–20:00; domingo cerrado.
	private static final List<Tramo> DIA_PARTIDO = List.of(tramo("15:00", "20:00"), tramo("09:00", "13:00"));
	private static final Horario HORARIO = new Horario(DIA_PARTIDO, DIA_PARTIDO, DIA_PARTIDO, DIA_PARTIDO,
			DIA_PARTIDO, DIA_PARTIDO, List.of());

	@Test
	void dentroDeUnTramoEstaAbiertaYDiceCuandoCierra() {
		// martes 17-nov-2026 10:30
		var estado = calcular(ModoTienda.AUTOMATICO, "2026-11-17T10:30");

		assertThat(estado.abierta()).isTrue();
		assertThat(estado.motivo()).isEqualTo(Motivo.EN_HORARIO);
		assertThat(estado.cierraA()).isEqualTo(OffsetDateTime.parse("2026-11-17T13:00-05:00"));
		assertThat(estado.proximaApertura()).isNull();
	}

	@Test
	void entreDosTramosAbreEnElSiguienteDelMismoDia() {
		var estado = calcular(ModoTienda.AUTOMATICO, "2026-11-17T14:00");

		assertThat(estado.abierta()).isFalse();
		assertThat(estado.motivo()).isEqualTo(Motivo.FUERA_DE_HORARIO);
		assertThat(estado.proximaApertura()).isEqualTo(OffsetDateTime.parse("2026-11-17T15:00-05:00"));
	}

	@Test
	void laHoraDeCierreYaCuentaComoCerrado() {
		var estado = calcular(ModoTienda.AUTOMATICO, "2026-11-17T20:00");

		assertThat(estado.abierta()).isFalse();
		assertThat(estado.proximaApertura()).isEqualTo(OffsetDateTime.parse("2026-11-18T09:00-05:00"));
	}

	@Test
	void laHoraDeAperturaYaCuentaComoAbierto() {
		assertThat(calcular(ModoTienda.AUTOMATICO, "2026-11-17T09:00").abierta()).isTrue();
	}

	@Test
	void sabadoEnLaNocheSaltaElDomingoCerrado() {
		// sábado 21-nov-2026 21:00 -> lunes 23-nov 09:00
		var estado = calcular(ModoTienda.AUTOMATICO, "2026-11-21T21:00");

		assertThat(estado.proximaApertura()).isEqualTo(OffsetDateTime.parse("2026-11-23T09:00-05:00"));
	}

	@Test
	void sinNingunTramoNoHayProximaApertura() {
		var vacio = new Horario(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
		var estado = CalculadoraEstadoTienda.calcular(ModoTienda.AUTOMATICO, vacio, en("2026-11-17T10:00"));

		assertThat(estado.abierta()).isFalse();
		assertThat(estado.proximaApertura()).isNull();
	}

	@Test
	void elModoManualManda() {
		// En horario, pero cerrada a mano
		var cerrada = calcular(ModoTienda.CERRADA, "2026-11-17T10:30");
		assertThat(cerrada.abierta()).isFalse();
		assertThat(cerrada.motivo()).isEqualTo(Motivo.CERRADA_MANUAL);

		// Fuera de horario, pero abierta a mano
		var abierta = calcular(ModoTienda.ABIERTA, "2026-11-22T23:00");
		assertThat(abierta.abierta()).isTrue();
		assertThat(abierta.motivo()).isEqualTo(Motivo.ABIERTA_MANUAL);
	}

	@Test
	void horarioDetectaTramosInvertidosYSuperpuestos() {
		var malo = new Horario(
				List.of(tramo("20:00", "09:00")),
				List.of(tramo("09:00", "14:00"), tramo("13:00", "18:00")),
				List.of(), List.of(), List.of(), List.of(), List.of());

		assertThat(malo.errores()).hasSize(2)
				.anySatisfy(e -> assertThat(e).startsWith("lunes"))
				.anySatisfy(e -> assertThat(e).isEqualTo("martes: los tramos se superponen"));
		assertThat(HORARIO.errores()).isEmpty();
	}

	private static EstadoTienda calcular(ModoTienda modo, String fechaHoraLima) {
		return CalculadoraEstadoTienda.calcular(modo, HORARIO, en(fechaHoraLima));
	}

	private static ZonedDateTime en(String fechaHoraLima) {
		return LocalDateTime.parse(fechaHoraLima).atZone(LIMA);
	}

	private static Tramo tramo(String desde, String hasta) {
		return new Tramo(LocalTime.parse(desde), LocalTime.parse(hasta));
	}

}
