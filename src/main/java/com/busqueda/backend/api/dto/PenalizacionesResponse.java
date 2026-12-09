package com.busqueda.backend.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.busqueda.backend.servicio.PenalizacionService.Penalizaciones;

/**
 * @param maxErrores       errores seguidos que provocan la penalización
 * @param duracionMinutos  duración de la penalización
 * @param penalizados      jugadores que no pueden escribir palabras clave ahora
 * @param conErrores       jugadores con errores que aún no llegan a la penalización
 */
public record PenalizacionesResponse(int maxErrores, long duracionMinutos, List<Penalizado> penalizados,
		List<ConErrores> conErrores) {

	/** @param penalizaciones veces que ha sido penalizado en total */
	public record Penalizado(UUID uuid, String nombre, Instant penalizadoHasta, int penalizaciones) {
	}

	public record ConErrores(UUID uuid, String nombre, int errores, int penalizaciones) {
	}

	public static PenalizacionesResponse de(Penalizaciones p) {
		return new PenalizacionesResponse(p.configuracion().maxErrores(), p.configuracion().duracion().toMinutes(),
				p.penalizados().stream()
						.map(j -> new Penalizado(j.getUuid(), j.getNombre(), j.getPenalizadoHasta(),
								j.getPenalizaciones()))
						.toList(),
				p.conErrores().stream()
						.map(j -> new ConErrores(j.getUuid(), j.getNombre(), j.getErrores(), j.getPenalizaciones()))
						.toList());
	}
}
