package com.busqueda.backend.servicio;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.FilaRanking;
import com.busqueda.backend.repositorio.JugadorRepository;
import com.busqueda.backend.repositorio.PistaRepository;

/** Top de jugadores que más han avanzado en la búsqueda. */
@Service
public class RankingService {

	public static final int TAMANO_RANKING = 10;

	private final DescubrimientoRepository descubrimientoRepository;
	private final PistaRepository pistaRepository;
	private final JugadorRepository jugadorRepository;

	public RankingService(DescubrimientoRepository descubrimientoRepository, PistaRepository pistaRepository,
			JugadorRepository jugadorRepository) {
		this.descubrimientoRepository = descubrimientoRepository;
		this.pistaRepository = pistaRepository;
		this.jugadorRepository = jugadorRepository;
	}

	/**
	 * @param miPuesto el jugador que consulta, solo si no aparece en el top
	 */
	public record Ranking(long totalPistas, List<FilaRanking> filas, Optional<PuestoJugador> miPuesto) {
	}

	/**
	 * @param posicion puesto real en el ranking, o null si aún no tiene pistas
	 */
	public record PuestoJugador(Integer posicion, FilaRanking fila) {
	}

	@Transactional(readOnly = true)
	public Ranking ranking(Optional<UUID> jugador) {
		List<FilaRanking> top = descubrimientoRepository.findRanking(PageRequest.of(0, TAMANO_RANKING));
		boolean estaEnElTop = jugador.isPresent()
				&& top.stream().anyMatch(fila -> fila.uuid().equals(jugador.get()));
		Optional<PuestoJugador> miPuesto = estaEnElTop ? Optional.empty() : jugador.flatMap(this::puestoDe);
		return new Ranking(pistaRepository.count(), top, miPuesto);
	}

	/**
	 * Puesto de un jugador fuera del top. Recorre el ranking completo: la
	 * comunidad es pequeña, así que es simple y suficiente.
	 */
	private Optional<PuestoJugador> puestoDe(UUID uuid) {
		return jugadorRepository.findByUuid(uuid).map(jugador -> {
			List<FilaRanking> todos = descubrimientoRepository.findRanking(Pageable.unpaged());
			return IntStream.range(0, todos.size())
					.filter(i -> todos.get(i).uuid().equals(uuid))
					.mapToObj(i -> new PuestoJugador(i + 1, todos.get(i)))
					.findFirst()
					.orElseGet(() -> new PuestoJugador(null,
							new FilaRanking(jugador.getUuid(), jugador.getNombre(), 0, null)));
		});
	}
}
