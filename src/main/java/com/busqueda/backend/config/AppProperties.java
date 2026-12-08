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

	public record Minecraft(String mojangApiUrl, String serverHost, int serverPort) {
	}

	public record Twitch(String apiUrl, String authUrl, String clientId, String clientSecret) {

		public boolean isConfigured() {
			return clientId != null && !clientId.isBlank()
					&& clientSecret != null && !clientSecret.isBlank();
		}
	}
}
