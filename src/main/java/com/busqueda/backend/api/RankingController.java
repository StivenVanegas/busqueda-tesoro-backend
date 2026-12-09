package com.busqueda.backend.api;

import java.util.Optional;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.busqueda.backend.api.dto.RankingResponse;
import com.busqueda.backend.servicio.RankingService;

@RestController
@RequestMapping("/api/ranking")
public class RankingController {

	private final RankingService rankingService;

	public RankingController(RankingService rankingService) {
		this.rankingService = rankingService;
	}

	/**
	 * Top 10 de jugadores que más pistas han desbloqueado.
	 *
	 * @param jugador UUID del jugador que consulta: si no está en el top, se
	 *                devuelve también su puesto en {@code miPuesto}
	 */
	@GetMapping
	public RankingResponse ranking(@RequestParam Optional<UUID> jugador) {
		return RankingResponse.de(rankingService.ranking(jugador));
	}
}
