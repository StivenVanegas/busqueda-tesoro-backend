package com.busqueda.backend.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.busqueda.backend.servicio.BusquedaService.Progreso;

/**
 * @param errores         errores seguidos que lleva el jugador
 * @param maxErrores      errores que provocan la penalización
 * @param penalizadoHasta fin de la penalización activa, o null
 */
public record ProgresoResponse(UUID uuid, String nombre, long totalPistas, boolean completada,
		List<PistaDesbloqueada> pistas, int errores, int maxErrores, Instant penalizadoHasta) {

	public static ProgresoResponse de(Progreso progreso) {
		return new ProgresoResponse(progreso.jugador().getUuid(), progreso.jugador().getNombre(),
				progreso.totalPistas(), progreso.completada(),
				progreso.descubrimientos().stream().map(PistaDesbloqueada::de).toList(),
				progreso.errores(), progreso.maxErrores(), progreso.penalizadoHasta());
	}
}
