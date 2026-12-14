package com.busqueda.backend.servicio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.dominio.Descubrimiento;
import com.busqueda.backend.dominio.Intento;
import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.dominio.Pista;
import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.IntentoRepository;
import com.busqueda.backend.repositorio.JugadorRepository;
import com.busqueda.backend.repositorio.PistaRepository;

/**
 * Reglas de la búsqueda: las pistas se desbloquean en orden; una palabra clave
 * solo es válida si corresponde a la siguiente pista del jugador. Varios errores
 * seguidos penalizan al jugador durante un tiempo.
 */
@Service
public class BusquedaService {

	private final JugadorService jugadorService;
	private final JugadorRepository jugadorRepository;
	private final PistaRepository pistaRepository;
	private final DescubrimientoRepository descubrimientoRepository;
	private final IntentoRepository intentoRepository;
	private final HuellaIp huellaIp;
	private final AppProperties.Penalizacion penalizacion;
	private final Clock clock;

	public BusquedaService(JugadorService jugadorService, JugadorRepository jugadorRepository,
			PistaRepository pistaRepository, DescubrimientoRepository descubrimientoRepository,
			IntentoRepository intentoRepository, HuellaIp huellaIp, AppProperties properties, Clock clock) {
		this.jugadorService = jugadorService;
		this.jugadorRepository = jugadorRepository;
		this.pistaRepository = pistaRepository;
		this.descubrimientoRepository = descubrimientoRepository;
		this.intentoRepository = intentoRepository;
		this.huellaIp = huellaIp;
		this.penalizacion = properties.penalizacion();
		this.clock = clock;
	}

	/**
	 * @param errores         errores seguidos que lleva el jugador
	 * @param maxErrores      errores que provocan la penalización
	 * @param penalizadoHasta fin de la penalización activa, o null si no está penalizado
	 */
	public record Progreso(Jugador jugador, List<Descubrimiento> descubrimientos, long totalPistas, int errores,
			int maxErrores, Instant penalizadoHasta) {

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

	/**
	 * Cada palabra queda registrada como {@link Intento}, con su resultado y su origen.
	 * No se deshace la transacción ante un error de negocio: un intento fallido
	 * debe quedar registrado aunque la respuesta sea un error.
	 */
	@Transactional(noRollbackFor = BusquedaException.class)
	public Resultado enviarPalabra(UUID uuidJugador, String palabraClave, OrigenIntento origen) {
		Jugador jugador = jugadorRepository.findParaActualizar(uuidJugador)
				.orElseThrow(() -> new BusquedaException(BusquedaException.Tipo.JUGADOR_NO_REGISTRADO,
						"El jugador no está registrado. Vuelve a ingresar tu nombre de Minecraft."));
		Instant ahora = Instant.now(clock);
		var registro = new RegistroIntento(jugador, palabraClave, origen, ahora);

		jugador.cerrarPenalizacionVencida(ahora);
		if (jugador.penalizadoEn(ahora)) {
			registro.guardar(Intento.Resultado.BLOQUEADO, null);
			throw penalizado(jugador, "Estás penalizado. Todavía no puedes escribir palabras clave.");
		}

		List<Descubrimiento> descubiertas = descubrimientoRepository.findProgreso(jugador);

		// Repetir una palabra ya resuelta vuelve a mostrar su mensaje (no cuenta como error).
		Optional<Descubrimiento> repetida = descubiertas.stream()
				.filter(d -> NormalizadorPalabras.coinciden(d.getPista().getPalabraClave(), palabraClave))
				.findFirst();
		if (repetida.isPresent()) {
			registro.guardar(Intento.Resultado.REPETIDA, repetida.get().getPista().getOrden());
			return new Resultado(repetida.get(), false, progreso(jugador));
		}

		int ultimoOrden = descubiertas.isEmpty() ? 0 : descubiertas.getLast().getPista().getOrden();
		Optional<Pista> pendiente = pistaRepository.findFirstByOrdenGreaterThanOrderByOrdenAsc(ultimoOrden);
		if (pendiente.isEmpty()) {
			registro.guardar(Intento.Resultado.COMPLETADA, null);
			throw new BusquedaException(BusquedaException.Tipo.BUSQUEDA_COMPLETADA,
					"¡Ya completaste todas las pistas disponibles!");
		}
		Pista siguiente = pendiente.get();

		if (!NormalizadorPalabras.coinciden(siguiente.getPalabraClave(), palabraClave)) {
			BusquedaException error = registrarError(jugador, ahora);
			registro.guardar(error.getTipo() == BusquedaException.Tipo.JUGADOR_PENALIZADO
					? Intento.Resultado.PENALIZADO
					: Intento.Resultado.INCORRECTA, siguiente.getOrden());
			throw error;
		}

		registro.guardar(Intento.Resultado.CORRECTA, siguiente.getOrden());
		jugador.reiniciarErrores();
		Descubrimiento nuevo = descubrimientoRepository.save(new Descubrimiento(jugador, siguiente, ahora));
		return new Resultado(nuevo, true, progreso(jugador));
	}

	/** Datos comunes de un intento; se guarda una vez conocido el resultado. */
	private final class RegistroIntento {

		private final Jugador jugador;
		private final String palabra;
		private final OrigenIntento origen;
		private final Instant ahora;

		RegistroIntento(Jugador jugador, String palabra, OrigenIntento origen, Instant ahora) {
			this.jugador = jugador;
			this.palabra = palabra.strip();
			this.origen = origen != null ? origen : OrigenIntento.DESCONOCIDO;
			this.ahora = ahora;
		}

		void guardar(Intento.Resultado resultado, Integer pistaOrden) {
			intentoRepository.save(new Intento(jugador, palabra, resultado, pistaOrden, origen.dispositivo(),
					jugadorAnterior(), huellaIp.de(origen.ip()), ahora));
		}

		/** El jugador que usó el navegador antes, si existe y es otro. */
		private Jugador jugadorAnterior() {
			UUID anterior = origen.jugadorAnterior();
			if (anterior == null || anterior.equals(jugador.getUuid())) {
				return null;
			}
			return jugadorRepository.findByUuid(anterior).orElse(null);
		}
	}

	private BusquedaException registrarError(Jugador jugador, Instant ahora) {
		boolean quedoPenalizado = jugador.registrarError(ahora, penalizacion.maxErrores(), penalizacion.duracion());
		if (quedoPenalizado) {
			return penalizado(jugador, "Fallaste " + penalizacion.maxErrores()
					+ " palabras clave seguidas. No podrás escribir otra durante "
					+ describir(penalizacion.duracion()) + ".");
		}
		int restantes = penalizacion.maxErrores() - jugador.getErrores();
		return new BusquedaException(BusquedaException.Tipo.PALABRA_INCORRECTA,
				"Esa no es la palabra clave de tu pista actual. Te "
						+ (restantes == 1 ? "queda 1 intento" : "quedan " + restantes + " intentos")
						+ " antes de una penalización de " + describir(penalizacion.duracion()) + ".",
				Map.of("errores", jugador.getErrores(), "intentosRestantes", restantes));
	}

	private static BusquedaException penalizado(Jugador jugador, String mensaje) {
		return new BusquedaException(BusquedaException.Tipo.JUGADOR_PENALIZADO, mensaje,
				Map.of("penalizadoHasta", jugador.getPenalizadoHasta()));
	}

	private Progreso progreso(Jugador jugador) {
		Instant ahora = Instant.now(clock);
		return new Progreso(jugador, descubrimientoRepository.findProgreso(jugador), pistaRepository.count(),
				jugador.erroresVigentes(ahora), penalizacion.maxErrores(),
				jugador.penalizadoEn(ahora) ? jugador.getPenalizadoHasta() : null);
	}

	/** "4 horas", "1 hora" o "30 minutos". */
	static String describir(Duration duracion) {
		long minutos = duracion.toMinutes();
		if (minutos % 60 == 0) {
			long horas = minutos / 60;
			return horas == 1 ? "1 hora" : horas + " horas";
		}
		return minutos == 1 ? "1 minuto" : minutos + " minutos";
	}
}
