package pe.miskythanis.backend.comun.error;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Convierte todas las excepciones en respuestas ProblemDetail (RFC 9457) con una
 * propiedad extra {@code codigo}.
 */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

	@ExceptionHandler(ErrorNegocio.class)
	ResponseEntity<ProblemDetail> errorNegocio(ErrorNegocio e) {
		var problema = ProblemDetail.forStatusAndDetail(e.getEstado(), e.getMessage());
		problema.setProperty("codigo", e.getCodigo());
		e.getExtras().forEach(problema::setProperty);
		var respuesta = ResponseEntity.status(e.getEstado());
		if (e instanceof DemasiadasSolicitudes limite) {
			respuesta.header(HttpHeaders.RETRY_AFTER, Long.toString(limite.getSegundosParaReintentar()));
		}
		return respuesta.body(problema);
	}

	/** Dos personas (o pestañas) cambiaron lo mismo a la vez; la segunda debe reintentar. */
	@ExceptionHandler(OptimisticLockingFailureException.class)
	ResponseEntity<ProblemDetail> conflictoConcurrente(OptimisticLockingFailureException e) {
		var problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Este dato cambió mientras lo editabas. Recarga e inténtalo de nuevo.");
		problema.setProperty("codigo", CodigosError.CONFLICTO_CONCURRENTE);
		return ResponseEntity.status(HttpStatus.CONFLICT).body(problema);
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problema = ProblemDetail.forStatusAndDetail(status, "El archivo pesa demasiado (máximo 5 MB).");
		problema.setProperty("codigo", CodigosError.ARCHIVO_DEMASIADO_GRANDE);
		return handleExceptionInternal(ex, problema, headers, status, request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> errorInesperado(Exception e) {
		log.error("Error no controlado", e);
		var problema = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Ocurrió un error inesperado. Inténtalo de nuevo en unos minutos.");
		problema.setProperty("codigo", CodigosError.ERROR_INTERNO);
		return ResponseEntity.internalServerError().body(problema);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errores = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(f -> errores.putIfAbsent(f.getField(), f.getDefaultMessage()));
		ex.getBindingResult().getGlobalErrors()
				.forEach(g -> errores.putIfAbsent(g.getObjectName(), g.getDefaultMessage()));

		var problema = ex.getBody();
		problema.setDetail("Hay datos inválidos en la solicitud.");
		problema.setProperty("codigo", CodigosError.VALIDACION);
		problema.setProperty("errores", errores);
		return handleExceptionInternal(ex, problema, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problema = ProblemDetail.forStatusAndDetail(status,
				"El cuerpo de la solicitud no es un JSON válido o tiene valores con formato incorrecto.");
		problema.setProperty("codigo", CodigosError.SOLICITUD_INVALIDA);
		return handleExceptionInternal(ex, problema, headers, status, request);
	}

	/** Asegura que toda respuesta de error de Spring MVC lleve un {@code codigo}. */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		var respuesta = super.handleExceptionInternal(ex, body, headers, status, request);
		if (respuesta != null && respuesta.getBody() instanceof ProblemDetail problema
				&& (problema.getProperties() == null || !problema.getProperties().containsKey("codigo"))) {
			problema.setProperty("codigo", codigoPorEstado(status));
		}
		return respuesta;
	}

	private static String codigoPorEstado(HttpStatusCode status) {
		return switch (status.value()) {
			case 400 -> CodigosError.SOLICITUD_INVALIDA;
			case 404 -> CodigosError.NO_ENCONTRADO;
			case 405 -> CodigosError.METODO_NO_PERMITIDO;
			case 406, 415 -> CodigosError.TIPO_NO_SOPORTADO;
			default -> status.is5xxServerError() ? CodigosError.ERROR_INTERNO : CodigosError.SOLICITUD_INVALIDA;
		};
	}

}
