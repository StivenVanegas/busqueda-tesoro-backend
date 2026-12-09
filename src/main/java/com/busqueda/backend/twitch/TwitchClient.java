package com.busqueda.backend.twitch;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.busqueda.backend.config.AppProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Cliente de la API Helix de Twitch. Se autentica como aplicación (client
 * credentials): solo lee datos públicos, no necesita que nadie inicie sesión.
 *
 * @see <a href="https://dev.twitch.tv/docs/api/reference">Twitch API</a>
 */
@Component
public class TwitchClient {

	private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(5);
	/** Se renueva el token un poco antes de que venza. */
	private static final Duration MARGEN_TOKEN = Duration.ofMinutes(5);

	private final RestClient restClient;
	private final AppProperties.Twitch configuracion;
	private String token;
	private Instant tokenVence = Instant.MIN;

	@Autowired
	public TwitchClient(RestClient.Builder builder, AppProperties properties) {
		this(builder.requestFactory(conTiempoMaximo()).build(), properties.twitch());
	}

	TwitchClient(RestClient restClient, AppProperties.Twitch configuracion) {
		this.restClient = restClient;
		this.configuracion = configuracion;
	}

	/** Perfil público del canal: nombre e imagen. */
	public record Usuario(String id, String login, @JsonProperty("display_name") String nombre,
			@JsonProperty("profile_image_url") String imagen) {
	}

	/** Título y juego configurados en el canal; se conservan aunque esté offline (los del último stream). */
	public record Canal(@JsonProperty("title") String titulo, @JsonProperty("game_name") String juego) {
	}

	/** Transmisión en curso. */
	public record Transmision(@JsonProperty("title") String titulo, @JsonProperty("game_name") String juego,
			@JsonProperty("viewer_count") int espectadores, @JsonProperty("started_at") Instant inicio) {
	}

	public Optional<Usuario> usuario(String login) {
		var respuesta = llamar("/users?login={login}", login, Usuarios.class);
		return respuesta == null ? Optional.empty() : primero(respuesta.data());
	}

	public Optional<Canal> canal(String idUsuario) {
		var respuesta = llamar("/channels?broadcaster_id={id}", idUsuario, Canales.class);
		return respuesta == null ? Optional.empty() : primero(respuesta.data());
	}

	/** @return la transmisión si el canal está en vivo, vacío si está offline */
	public Optional<Transmision> transmision(String login) {
		var respuesta = llamar("/streams?user_login={login}", login, Transmisiones.class);
		return respuesta == null ? Optional.empty() : primero(respuesta.data());
	}

	private <R> R llamar(String ruta, String parametro, Class<R> tipo) {
		try {
			return pedir(ruta, parametro, tipo);
		}
		catch (HttpClientErrorException.Unauthorized ex) {
			// El token venció o fue revocado: se pide uno nuevo y se reintenta una vez
			invalidarToken();
			return pedir(ruta, parametro, tipo);
		}
	}

	private <R> R pedir(String ruta, String parametro, Class<R> tipo) {
		return restClient.get()
				.uri(configuracion.apiUrl() + ruta, parametro)
				.header("Client-Id", configuracion.clientId())
				.header("Authorization", "Bearer " + token())
				.retrieve()
				.body(tipo);
	}

	private synchronized String token() {
		if (token == null || Instant.now().isAfter(tokenVence)) {
			var formulario = new LinkedMultiValueMap<String, String>();
			formulario.add("client_id", configuracion.clientId());
			formulario.add("client_secret", configuracion.clientSecret());
			formulario.add("grant_type", "client_credentials");
			RespuestaToken respuesta = restClient.post()
					.uri(configuracion.authUrl() + "/token")
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(formulario)
					.retrieve()
					.body(RespuestaToken.class);
			if (respuesta == null || respuesta.accessToken() == null) {
				throw new IllegalStateException("Twitch no devolvió un token de acceso");
			}
			token = respuesta.accessToken();
			tokenVence = Instant.now().plusSeconds(respuesta.expiraEn()).minus(MARGEN_TOKEN);
		}
		return token;
	}

	private synchronized void invalidarToken() {
		token = null;
	}

	private static <T> Optional<T> primero(List<T> lista) {
		return lista == null || lista.isEmpty() ? Optional.empty() : Optional.of(lista.getFirst());
	}

	private static JdkClientHttpRequestFactory conTiempoMaximo() {
		var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(TIEMPO_MAXIMO).build());
		factory.setReadTimeout(TIEMPO_MAXIMO);
		return factory;
	}

	private record RespuestaToken(@JsonProperty("access_token") String accessToken,
			@JsonProperty("expires_in") long expiraEn) {
	}

	// Las respuestas de Helix vienen como { "data": [ ... ] }
	private record Usuarios(List<Usuario> data) {
	}

	private record Transmisiones(List<Transmision> data) {
	}

	private record Canales(List<Canal> data) {
	}
}
