package com.busqueda.backend.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.busqueda.backend.servicio.BusquedaException;

/**
 * Convierte los errores en respuestas RFC 9457 (ProblemDetail) con un "detail"
 * listo para mostrar al jugador y un "codigo" estable para el frontend.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

	@ExceptionHandler(BusquedaException.class)
	ProblemDetail busqueda(BusquedaException ex) {
		if (ex.getTipo() == BusquedaException.Tipo.MINECRAFT_NO_DISPONIBLE) {
			log.warn("API de Mojang no disponible", ex.getCause());
		}
		ProblemDetail problema = problema(ex.getTipo().status(), ex.getTipo().name(), ex.getMessage());
		ex.getPropiedades().forEach(problema::setProperty);
		return problema;
	}

	/** Dos envíos simultáneos de la misma palabra: el segundo choca con la restricción única. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail conflicto(DataIntegrityViolationException ex) {
		return problema(HttpStatus.CONFLICT, "CONFLICTO", "La solicitud ya se procesó. Recarga la página.");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detalle = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getDefaultMessage())
				.findFirst()
				.orElse("Datos inválidos.");
		return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", detalle));
	}

	private static ProblemDetail problema(HttpStatus status, String codigo, String detalle) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalle);
		problema.setProperty("codigo", codigo);
		return problema;
	}
}
