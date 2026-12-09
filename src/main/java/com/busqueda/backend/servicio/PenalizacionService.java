package com.busqueda.backend.servicio;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.repositorio.JugadorRepository;

/** Jugadores penalizados ahora y jugadores con errores. */
@Service
public class PenalizacionService {

	private final JugadorRepository jugadorRepository;
	private final AppProperties.Penalizacion configuracion;
	private final Clock clock;

	public PenalizacionService(JugadorRepository jugadorRepository, AppProperties properties, Clock clock) {
		this.jugadorRepository = jugadorRepository;
		this.configuracion = properties.penalizacion();
		this.clock = clock;
	}

	public record Penalizaciones(AppProperties.Penalizacion configuracion, List<Jugador> penalizados,
			List<Jugador> conErrores) {
	}

	@Transactional(readOnly = true)
	public Penalizaciones penalizaciones() {
		Instant ahora = Instant.now(clock);
		return new Penalizaciones(configuracion, jugadorRepository.findPenalizados(ahora),
				jugadorRepository.findConErrores());
	}
}
