package com.busqueda.backend.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración propia de la aplicación (prefijo {@code app} en application.yaml).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Minecraft minecraft, Twitch twitch, Penalizacion penalizacion,
		Seguimiento seguimiento) {

	public record Cors(List<String> allowedOrigins) {
	}

	/**
	 * @param maxErrores errores seguidos que provocan la penalización
	 * @param duracion   cuánto tiempo queda bloqueado el jugador
	 */
	public record Penalizacion(int maxErrores, Duration duracion) {
	}

	/**
	 * @param secreto clave para calcular la huella de las IP de los intentos; vacío para no guardarla
	 */
	public record Seguimiento(String secreto) {
	}

	/**
	 * @param serverHost dirección del servidor del evento ("host" o "host:puerto"); vacío si no se configuró
	 * @param serverPort puerto; si es null se busca el registro DNS SRV y si no, 25565
	 * @param serverName nombre del servidor que se muestra en la página
	 */
	public record Minecraft(String mojangApiUrl, String serverHost, Integer serverPort, String serverName) {
	}

	/**
	 * @param channel login del canal que se muestra en la página
	 */
	public record Twitch(String apiUrl, String authUrl, String clientId, String clientSecret, String channel) {

		/** Hay credenciales para usar la API de Twitch. */
		public boolean isConfigured() {
			return clientId != null && !clientId.isBlank()
					&& clientSecret != null && !clientSecret.isBlank();
		}

		/** Hay credenciales y un canal que mostrar. */
		public boolean tieneCanal() {
			return isConfigured() && channel != null && !channel.isBlank();
		}
	}
}
