package com.busqueda.backend.api.dto;

import java.util.List;
import java.util.UUID;

import com.busqueda.backend.servicio.BusquedaService.Progreso;

public record ProgresoResponse(UUID uuid, String nombre, long totalPistas, boolean completada,
		List<PistaDesbloqueada> pistas) {

	public static ProgresoResponse de(Progreso progreso) {
		return new ProgresoResponse(progreso.jugador().getUuid(), progreso.jugador().getNombre(),
				progreso.totalPistas(), progreso.completada(),
				progreso.descubrimientos().stream().map(PistaDesbloqueada::de).toList());
	}
}
