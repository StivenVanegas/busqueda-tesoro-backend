package com.busqueda.backend.servicio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.twitch.TwitchClient;
import com.busqueda.backend.twitch.TwitchClient.Canal;
import com.busqueda.backend.twitch.TwitchClient.Transmision;
import com.busqueda.backend.twitch.TwitchClient.Usuario;

/**
 * Indica si el canal de Twitch configurado está en vivo. El resultado se guarda
 * un minuto para no consultar Twitch en cada visita.
 */
@Service
public class EstadoTwitchService {

	private static final Logger log = LoggerFactory.getLogger(EstadoTwitchService.class);
	static final Duration VIGENCIA = Duration.ofSeconds(60);

	private final TwitchClient cliente;
	private final AppProperties.Twitch configuracion;
	private final Clock clock;
	private EstadoTwitch ultimo;

	public EstadoTwitchService(TwitchClient cliente, AppProperties properties, Clock clock) {
		this.cliente = cliente;
		this.configuracion = properties.twitch();
		this.clock = clock;
	}

	/**
	 * @param configurado false si faltan las credenciales o el canal
	 * @param disponible  false si no se pudo consultar Twitch (o el canal no existe)
	 * @param imagen      foto de perfil del canal
	 * @param titulo      título del stream (en vivo) o del último stream (offline)
	 * @param juego       juego del stream (en vivo) o del último stream (offline)
	 */
	public record EstadoTwitch(boolean configurado, boolean disponible, boolean enVivo, String login, String nombre,
			String imagen, String url, String titulo, String juego, Integer espectadores,
			Instant enVivoDesde, Instant consultadoEn) {

		static EstadoTwitch noDisponible(boolean configurado, Instant ahora) {
			return new EstadoTwitch(configurado, false, false, null, null, null, null, null, null, null, null, ahora);
		}
	}

	public synchronized EstadoTwitch estado() {
		Instant ahora = Instant.now(clock);
		if (!configuracion.tieneCanal()) {
			return EstadoTwitch.noDisponible(false, ahora);
		}
		if (ultimo != null && ultimo.consultadoEn().plus(VIGENCIA).isAfter(ahora)) {
			return ultimo;
		}
		ultimo = consultar(configuracion.channel().strip().toLowerCase(), ahora);
		return ultimo;
	}

	private EstadoTwitch consultar(String canal, Instant ahora) {
		try {
			Optional<Usuario> usuario = cliente.usuario(canal);
			if (usuario.isEmpty()) {
				log.warn("El canal de Twitch \"{}\" no existe", canal);
				return EstadoTwitch.noDisponible(true, ahora);
			}
			Usuario u = usuario.get();
			Optional<Transmision> transmision = cliente.transmision(canal);
			// En vivo, el título y el juego son los del stream; offline, los que quedaron en el canal
			String titulo;
			String juego;
			if (transmision.isPresent()) {
				titulo = transmision.get().titulo();
				juego = transmision.get().juego();
			}
			else {
				Optional<Canal> datosCanal = cliente.canal(u.id());
				titulo = datosCanal.map(Canal::titulo).orElse(null);
				juego = datosCanal.map(Canal::juego).orElse(null);
			}
			return new EstadoTwitch(true, true, transmision.isPresent(), u.login(), u.nombre(), urlSegura(u.imagen()),
					"https://www.twitch.tv/" + u.login(), vacioANulo(titulo), vacioANulo(juego),
					transmision.map(Transmision::espectadores).orElse(null),
					transmision.map(Transmision::inicio).orElse(null),
					ahora);
		}
		catch (RuntimeException ex) {
			log.warn("No se pudo consultar Twitch: {}", ex.getMessage());
			// Si ya había datos, se siguen mostrando hasta la próxima consulta
			if (ultimo != null && ultimo.disponible()) {
				return new EstadoTwitch(true, true, ultimo.enVivo(), ultimo.login(), ultimo.nombre(),
						ultimo.imagen(), ultimo.url(), ultimo.titulo(), ultimo.juego(),
						ultimo.espectadores(), ultimo.enVivoDesde(), ahora);
			}
			return EstadoTwitch.noDisponible(true, ahora);
		}
	}

	private static String vacioANulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}

	/** La imagen termina en un <img>: solo se aceptan URLs https. */
	private static String urlSegura(String url) {
		return url != null && url.startsWith("https://") ? url : null;
	}
}
