package com.busqueda.backend.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import com.busqueda.backend.repositorio.FilaRanking;
import com.busqueda.backend.servicio.RankingService.Ranking;

/**
 * Top de jugadores. No incluye palabras clave ni mensajes de las pistas.
 *
 * @param miPuesto el jugador que consulta, si no aparece en el top (o null)
 */
public record RankingResponse(long totalPistas, List<Puesto> jugadores, Puesto miPuesto) {

	/**
	 * @param posicion    puesto en el ranking, o null si aún no tiene pistas
	 * @param pistas      cuántas pistas lleva desbloqueadas
	 * @param completada  true si desbloqueó todas las pistas
	 */
	public record Puesto(Integer posicion, UUID uuid, String nombre, long pistas, boolean completada,
			Instant ultimaPistaEn) {

		static Puesto de(Integer posicion, FilaRanking fila, long totalPistas) {
			return new Puesto(posicion, fila.uuid(), fila.nombre(), fila.pistas(),
					totalPistas > 0 && fila.pistas() >= totalPistas, fila.ultimaPistaEn());
		}
	}

	public static RankingResponse de(Ranking ranking) {
		var filas = ranking.filas();
		var puestos = IntStream.range(0, filas.size())
				.mapToObj(i -> Puesto.de(i + 1, filas.get(i), ranking.totalPistas()))
				.toList();
		var miPuesto = ranking.miPuesto()
				.map(p -> Puesto.de(p.posicion(), p.fila(), ranking.totalPistas()))
				.orElse(null);
		return new RankingResponse(ranking.totalPistas(), puestos, miPuesto);
	}
}
