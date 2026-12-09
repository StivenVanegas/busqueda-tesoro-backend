package com.busqueda.backend.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración propia de la aplicación (prefijo {@code app} en application.yaml).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Minecraft minecraft, Twitch twitch) {

	public record Cors(List<String> allowedOrigins) {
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
