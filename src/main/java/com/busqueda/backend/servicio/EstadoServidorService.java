package com.busqueda.backend.servicio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.minecraft.DireccionServidor;
import com.busqueda.backend.minecraft.ServidorMinecraftClient;
import com.busqueda.backend.minecraft.TextoMinecraft;

/**
 * Estado del servidor de Minecraft del evento. El resultado se guarda unos
 * segundos para no consultar el servidor en cada visita a la página.
 */
@Service
public class EstadoServidorService {

	private static final Logger log = LoggerFactory.getLogger(EstadoServidorService.class);
	static final Duration VIGENCIA = Duration.ofSeconds(30);

	private final ServidorMinecraftClient cliente;
	private final AppProperties.Minecraft configuracion;
	private final Clock clock;
	private EstadoServidor ultimo;
	/** El ícono se conserva para mostrarlo también cuando el servidor está apagado. */
	private String ultimoIcono;

	public EstadoServidorService(ServidorMinecraftClient cliente, AppProperties properties, Clock clock) {
		this.cliente = cliente;
		this.configuracion = properties.minecraft();
		this.clock = clock;
	}

	/**
	 * @param configurado      false si no se definió MINECRAFT_SERVER_HOST
	 * @param nombre           nombre configurado en MINECRAFT_SERVER_NAME (o null)
	 * @param descripcion      texto del servidor (MOTD) en segmentos con color
	 * @param descripcionTexto el mismo texto sin formato
	 * @param icono            ícono del servidor como data URI PNG (o null)
	 */
	public record EstadoServidor(boolean configurado, boolean enLinea, String nombre, Integer jugadoresConectados,
			Integer jugadoresMaximo, String version, Long latenciaMs, List<TextoMinecraft.Segmento> descripcion,
			String descripcionTexto, String icono, Instant consultadoEn) {
	}

	public synchronized EstadoServidor estado() {
		String host = configuracion.serverHost();
		Instant ahora = Instant.now(clock);
		if (host == null || host.isBlank()) {
			return new EstadoServidor(false, false, nombre(), null, null, null, null, List.of(), null, null, ahora);
		}
		if (ultimo != null && ultimo.consultadoEn().plus(VIGENCIA).isAfter(ahora)) {
			return ultimo;
		}
		ultimo = consultar(host, ahora);
		return ultimo;
	}

	private EstadoServidor consultar(String host, Instant ahora) {
		try {
			var r = cliente.consultar(DireccionServidor.resolver(host, configuracion.serverPort()));
			if (r.icono() != null) {
				ultimoIcono = r.icono();
			}
			if (!r.encendido()) {
				// Respondió el proxy del hosting: el servidor está apagado o dormido
				return new EstadoServidor(true, false, nombre(), null, null, null, null, List.of(), null, ultimoIcono,
						ahora);
			}
			return new EstadoServidor(true, true, nombre(), r.jugadoresConectados(), r.jugadoresMaximo(),
					r.version(), r.latenciaMs(), r.descripcion(), TextoMinecraft.textoPlano(r.descripcion()),
					ultimoIcono, ahora);
		}
		catch (Exception ex) {
			log.info("El servidor de Minecraft no respondió: {}", ex.getMessage());
			return new EstadoServidor(true, false, nombre(), null, null, null, null, List.of(), null, ultimoIcono,
					ahora);
		}
	}

	private String nombre() {
		String nombre = configuracion.serverName();
		return nombre == null || nombre.isBlank() ? null : nombre.strip();
	}
}
