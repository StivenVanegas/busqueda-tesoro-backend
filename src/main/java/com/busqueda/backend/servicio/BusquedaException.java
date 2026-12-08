package com.busqueda.backend.servicio;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio de la búsqueda. El {@link Tipo} define el código HTTP y un
 * código estable que el frontend puede usar para reaccionar.
 */
public class BusquedaException extends RuntimeException {

	public enum Tipo {
		NOMBRE_NO_EXISTE(HttpStatus.NOT_FOUND),
		JUGADOR_NO_REGISTRADO(HttpStatus.NOT_FOUND),
		PALABRA_INCORRECTA(HttpStatus.UNPROCESSABLE_CONTENT),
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

	public BusquedaException(Tipo tipo, String mensaje) {
		this(tipo, mensaje, null);
	}

	public BusquedaException(Tipo tipo, String mensaje, Throwable causa) {
		super(mensaje, causa);
		this.tipo = tipo;
	}

	public Tipo getTipo() {
		return tipo;
	}
}
