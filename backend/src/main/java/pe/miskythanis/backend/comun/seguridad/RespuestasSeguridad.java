package pe.miskythanis.backend.comun.seguridad;

import java.io.IOException;
import java.util.LinkedHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pe.miskythanis.backend.comun.error.CodigosError;
import tools.jackson.databind.json.JsonMapper;

/**
 * Respuestas 401 y 403 de Spring Security con el mismo formato ProblemDetail que el
 * resto de la API. Ocurren en los filtros, antes de llegar a los controladores.
 */
@Component
class RespuestasSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

	private final JsonMapper json;

	RespuestasSeguridad(JsonMapper json) {
		this.json = json;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException e) throws IOException {
		escribir(request, response, HttpStatus.UNAUTHORIZED, CodigosError.NO_AUTENTICADO,
				"Debes iniciar sesión para continuar.");
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException e) throws IOException {
		escribir(request, response, HttpStatus.FORBIDDEN, CodigosError.ACCESO_DENEGADO,
				"No tienes permiso para realizar esta acción.");
	}

	private void escribir(HttpServletRequest request, HttpServletResponse response, HttpStatus estado,
			String codigo, String detalle) throws IOException {
		var cuerpo = new LinkedHashMap<String, Object>();
		cuerpo.put("type", "about:blank");
		cuerpo.put("title", estado.getReasonPhrase());
		cuerpo.put("status", estado.value());
		cuerpo.put("detail", detalle);
		cuerpo.put("instance", request.getRequestURI());
		cuerpo.put("codigo", codigo);

		response.setStatus(estado.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		json.writeValue(response.getOutputStream(), cuerpo);
	}

}
