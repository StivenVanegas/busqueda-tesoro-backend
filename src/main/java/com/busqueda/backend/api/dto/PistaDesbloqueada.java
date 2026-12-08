package com.busqueda.backend.api.dto;

import java.time.Instant;

import com.busqueda.backend.dominio.Descubrimiento;

/** Una pista ya desbloqueada. Nunca incluye la palabra clave. */
public record PistaDesbloqueada(int orden, String mensaje, Instant desbloqueadaEn) {

	public static PistaDesbloqueada de(Descubrimiento descubrimiento) {
		return new PistaDesbloqueada(descubrimiento.getPista().getOrden(),
				descubrimiento.getPista().getMensaje(), descubrimiento.getDescubiertoEn());
	}
}
