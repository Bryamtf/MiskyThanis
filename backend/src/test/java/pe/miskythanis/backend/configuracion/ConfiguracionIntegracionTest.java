package pe.miskythanis.backend.configuracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import pe.miskythanis.backend.PruebaIntegracion;

class ConfiguracionIntegracionTest extends PruebaIntegracion {

	private static final RequestPostProcessor ADMIN = user("admin@miskythanis.pe").roles("ADMIN");
	private static final RequestPostProcessor CLIENTE = user("cliente@correo.com").roles("CLIENTE");

	private static final String HORARIO = """
			{"lun":[{"desde":"09:00","hasta":"13:00"},{"desde":"15:00","hasta":"20:00"}],
			 "mar":[{"desde":"09:00","hasta":"20:00"}],"mie":[{"desde":"09:00","hasta":"20:00"}],
			 "jue":[{"desde":"09:00","hasta":"20:00"}],"vie":[{"desde":"09:00","hasta":"20:00"}],
			 "sab":[{"desde":"10:00","hasta":"18:00"}],"dom":[]}""";

	@Test
	void elAdminGuardaYLeeLosAjustes() {
		assertThat(guardar("CERRADA", "+51987654321", "15.50", 12)).hasStatusOk();

		assertThat(mvc.get().uri("/api/v1/admin/configuracion").with(ADMIN))
				.hasStatusOk()
				.bodyJson()
				.isLenientlyEqualTo("""
						{"whatsappTienda":"+51987654321","modoTienda":"CERRADA","pedidoMinimo":15.50,
						 "horasExpiracionPendiente":12,
						 "horario":{"lun":[{"desde":"09:00","hasta":"13:00"},{"desde":"15:00","hasta":"20:00"}],
						            "dom":[]}}""");
	}

	@Test
	void elEstadoDeLaTiendaEsPublicoYRespetaElModoManual() {
		guardar("CERRADA", "+51987654321", "20.00", 24);
		assertThat(mvc.get().uri("/api/v1/tienda/estado"))
				.hasStatusOk()
				.bodyJson()
				.isLenientlyEqualTo("""
						{"abierta":false,"motivo":"CERRADA_MANUAL","pedidoMinimo":20.00}""");

		guardar("ABIERTA", "+51987654321", "20.00", 24);
		assertThat(mvc.get().uri("/api/v1/tienda/estado"))
				.bodyJson()
				.isLenientlyEqualTo("""
						{"abierta":true,"motivo":"ABIERTA_MANUAL"}""");
	}

	@Test
	void sinSesionLaConfiguracionResponde401ConProblemDetail() {
		assertThat(mvc.get().uri("/api/v1/admin/configuracion"))
				.hasStatus(HttpStatus.UNAUTHORIZED)
				.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().extractingPath("$.codigo").isEqualTo("NO_AUTENTICADO");
	}

	@Test
	void unClienteNoPuedeVerLaConfiguracion() {
		assertThat(mvc.get().uri("/api/v1/admin/configuracion").with(CLIENTE))
				.hasStatus(HttpStatus.FORBIDDEN)
				.bodyJson().extractingPath("$.codigo").isEqualTo("ACCESO_DENEGADO");
	}

	@Test
	void datosInvalidosDevuelvenErroresPorCampo() {
		var respuesta = guardar("AUTOMATICO", "987654321", "-1", 0);

		assertThat(respuesta).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(respuesta).bodyJson().extractingPath("$.codigo").isEqualTo("VALIDACION");
		assertThat(respuesta).bodyJson().extractingPath("$.errores.whatsappTienda").isNotNull();
		assertThat(respuesta).bodyJson().extractingPath("$.errores.pedidoMinimo").isNotNull();
		assertThat(respuesta).bodyJson().extractingPath("$.errores.horasExpiracionPendiente").isNotNull();
	}

	@Test
	void unHorarioIncoherenteSeRechaza() {
		var cuerpo = """
				{"whatsappTienda":"+51987654321","modoTienda":"AUTOMATICO","pedidoMinimo":0,
				 "horasExpiracionPendiente":24,
				 "horario":{"lun":[{"desde":"20:00","hasta":"09:00"}],"mar":[],"mie":[],"jue":[],
				            "vie":[],"sab":[],"dom":[]}}""";

		assertThat(mvc.put().uri("/api/v1/admin/configuracion").with(ADMIN)
				.contentType(MediaType.APPLICATION_JSON).content(cuerpo))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.codigo").isEqualTo("HORARIO_INVALIDO");
	}

	@Test
	void unJsonMalFormadoDevuelveSolicitudInvalida() {
		assertThat(mvc.put().uri("/api/v1/admin/configuracion").with(ADMIN)
				.contentType(MediaType.APPLICATION_JSON).content("{\"modoTienda\":\"VOLANDO\"}"))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.bodyJson().extractingPath("$.codigo").isEqualTo("SOLICITUD_INVALIDA");
	}

	@Test
	void corsSoloPermiteElOrigenDeLaTienda() {
		assertThat(mvc.options().uri("/api/v1/tienda/estado")
				.header(HttpHeaders.ORIGIN, "http://localhost:5173")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.hasStatusOk()
				.hasHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173");

		assertThat(mvc.options().uri("/api/v1/tienda/estado")
				.header(HttpHeaders.ORIGIN, "https://sitio-ajeno.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.hasStatus(HttpStatus.FORBIDDEN);
	}

	private org.springframework.test.web.servlet.assertj.MvcTestResult guardar(String modo, String whatsapp,
			String pedidoMinimo, int horas) {
		var cuerpo = """
				{"whatsappTienda":"%s","modoTienda":"%s","pedidoMinimo":%s,
				 "horasExpiracionPendiente":%d,"horario":%s}"""
				.formatted(whatsapp, modo, pedidoMinimo, horas, HORARIO);
		return mvc.put().uri("/api/v1/admin/configuracion").with(ADMIN)
				.contentType(MediaType.APPLICATION_JSON).content(cuerpo).exchange();
	}

}
