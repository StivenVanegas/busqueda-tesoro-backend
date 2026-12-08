package com.busqueda.backend.servicio;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.busqueda.backend.dominio.Descubrimiento;
import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.dominio.Pista;
import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.PistaRepository;

/**
 * Reglas de la búsqueda: las pistas se desbloquean en orden; una palabra clave
 * solo es válida si corresponde a la siguiente pista del jugador.
 */
@Service
public class BusquedaService {

	private final JugadorService jugadorService;
	private final PistaRepository pistaRepository;
	private final DescubrimientoRepository descubrimientoRepository;
	private final Clock clock;

	public BusquedaService(JugadorService jugadorService, PistaRepository pistaRepository,
			DescubrimientoRepository descubrimientoRepository, Clock clock) {
		this.jugadorService = jugadorService;
		this.pistaRepository = pistaRepository;
		this.descubrimientoRepository = descubrimientoRepository;
		this.clock = clock;
	}

	public record Progreso(Jugador jugador, List<Descubrimiento> descubrimientos, long totalPistas) {

		public boolean completada() {
			return totalPistas > 0 && descubrimientos.size() >= totalPistas;
		}
	}

	/**
	 * @param nueva     false si el jugador ya había desbloqueado esa pista antes
	 * @param progreso  progreso actualizado del jugador
	 */
	public record Resultado(Descubrimiento descubrimiento, boolean nueva, Progreso progreso) {
	}

	@Transactional(readOnly = true)
	public Progreso progreso(UUID uuidJugador) {
		return progreso(jugadorService.buscar(uuidJugador));
	}

	@Transactional
	public Resultado enviarPalabra(UUID uuidJugador, String palabraClave) {
		Jugador jugador = jugadorService.buscar(uuidJugador);
		List<Descubrimiento> descubiertas = descubrimientoRepository.findProgreso(jugador);

		// Repetir una palabra ya resuelta vuelve a mostrar su mensaje.
		Optional<Descubrimiento> repetida = descubiertas.stream()
				.filter(d -> NormalizadorPalabras.coinciden(d.getPista().getPalabraClave(), palabraClave))
				.findFirst();
		if (repetida.isPresent()) {
			return new Resultado(repetida.get(), false, progreso(jugador));
		}

		int ultimoOrden = descubiertas.isEmpty() ? 0 : descubiertas.getLast().getPista().getOrden();
		Pista siguiente = pistaRepository.findFirstByOrdenGreaterThanOrderByOrdenAsc(ultimoOrden)
				.orElseThrow(() -> new BusquedaException(BusquedaException.Tipo.BUSQUEDA_COMPLETADA,
						"¡Ya completaste todas las pistas disponibles!"));

		if (!NormalizadorPalabras.coinciden(siguiente.getPalabraClave(), palabraClave)) {
			throw new BusquedaException(BusquedaException.Tipo.PALABRA_INCORRECTA,
					"Esa no es la palabra clave de tu pista actual. Sigue buscando.");
		}

		Descubrimiento nuevo = descubrimientoRepository.save(
				new Descubrimiento(jugador, siguiente, Instant.now(clock)));
		return new Resultado(nuevo, true, progreso(jugador));
	}

	private Progreso progreso(Jugador jugador) {
		return new Progreso(jugador, descubrimientoRepository.findProgreso(jugador), pistaRepository.count());
	}
}
