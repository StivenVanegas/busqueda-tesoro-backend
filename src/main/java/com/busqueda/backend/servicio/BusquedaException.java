package com.busqueda.backend.servicio;

import java.util.Map;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio de la búsqueda. El {@link Tipo} define el código HTTP y un
 * código estable que el frontend puede usar para reaccionar. Las propiedades
 * extra (p. ej. intentos restantes) viajan en la respuesta de error.
 */
public class BusquedaException extends RuntimeException {

	public enum Tipo {
		NOMBRE_NO_EXISTE(HttpStatus.NOT_FOUND),
		JUGADOR_NO_REGISTRADO(HttpStatus.NOT_FOUND),
		PALABRA_INCORRECTA(HttpStatus.UNPROCESSABLE_CONTENT),
		JUGADOR_PENALIZADO(HttpStatus.TOO_MANY_REQUESTS),
		BUSQUEDA_COMPLETADA(HttpStatus.CONFLICT),
		MINECRAFT_NO_DISPONIBLE(HttpStatus.SERVICE_UNAVAILABLE);

		private final HttpStatus status;

		Tipo(HttpStatus status) {
			this.status = status;
		}

		public HttpStatus status() {
			return status;
		}
	}

	private final Tipo tipo;
	private final Map<String, Object> propiedades;

	public BusquedaException(Tipo tipo, String mensaje) {
		this(tipo, mensaje, null, Map.of());
	}

	public BusquedaException(Tipo tipo, String mensaje, Map<String, Object> propiedades) {
		this(tipo, mensaje, null, propiedades);
	}

	public BusquedaException(Tipo tipo, String mensaje, Throwable causa) {
		this(tipo, mensaje, causa, Map.of());
	}

	private BusquedaException(Tipo tipo, String mensaje, Throwable causa, Map<String, Object> propiedades) {
		super(mensaje, causa);
		this.tipo = tipo;
		this.propiedades = propiedades;
	}

	public Tipo getTipo() {
		return tipo;
	}

	public Map<String, Object> getPropiedades() {
		return propiedades;
	}
}
