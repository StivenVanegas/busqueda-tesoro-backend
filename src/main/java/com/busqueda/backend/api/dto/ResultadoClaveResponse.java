package com.busqueda.backend.api.dto;

import com.busqueda.backend.servicio.BusquedaService.Resultado;

/**
 * @param nueva false si la palabra ya se había usado (se repite el mensaje)
 */
public record ResultadoClaveResponse(PistaDesbloqueada pista, boolean nueva, ProgresoResponse progreso) {

	public static ResultadoClaveResponse de(Resultado resultado) {
		return new ResultadoClaveResponse(PistaDesbloqueada.de(resultado.descubrimiento()), resultado.nueva(),
				ProgresoResponse.de(resultado.progreso()));
	}
}
