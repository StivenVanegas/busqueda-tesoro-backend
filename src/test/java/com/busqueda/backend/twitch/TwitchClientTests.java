package com.busqueda.backend.twitch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.busqueda.backend.config.AppProperties;

class TwitchClientTests {

	private static final String API = "https://api.twitch.tv/helix";
	private static final String AUTH = "https://id.twitch.tv/oauth2";

	private MockRestServiceServer twitch;
	private TwitchClient cliente;

	@BeforeEach
	void preparar() {
		RestClient.Builder builder = RestClient.builder();
		twitch = MockRestServiceServer.bindTo(builder).build();
		cliente = new TwitchClient(builder.build(),
				new AppProperties.Twitch(API, AUTH, "id-app", "secreto-app", "linnaqt"));
	}

	@Test
	void obtieneElPerfilYLaTransmisionEnVivo() {
		esperarToken("token-1");
		twitch.expect(requestTo(API + "/users?login=linnaqt"))
				.andExpect(header("Client-Id", "id-app"))
				.andExpect(header("Authorization", "Bearer token-1"))
				.andRespond(withSuccess("""
						{"data":[{"id":"123","login":"linnaqt","display_name":"Linnaqt","type":"",
						 "broadcaster_type":"affiliate","description":"Streams de Minecraft",
						 "profile_image_url":"https://static-cdn.jtvnw.net/foto.png",
						 "offline_image_url":"","created_at":"2020-01-01T00:00:00Z"}]}
						""", MediaType.APPLICATION_JSON));
		// El token se reutiliza en la segunda llamada
		twitch.expect(requestTo(API + "/streams?user_login=linnaqt"))
				.andExpect(header("Authorization", "Bearer token-1"))
				.andRespond(withSuccess("""
						{"data":[{"id":"1","user_login":"linnaqt","game_name":"Minecraft","type":"live",
						 "title":"Búsqueda del tesoro","viewer_count":42,"started_at":"2026-12-08T20:00:00Z"}],
						 "pagination":{}}
						""", MediaType.APPLICATION_JSON));

		var usuario = cliente.usuario("linnaqt").orElseThrow();
		var transmision = cliente.transmision("linnaqt").orElseThrow();

		assertThat(usuario.nombre()).isEqualTo("Linnaqt");
		assertThat(usuario.id()).isEqualTo("123");
		assertThat(usuario.imagen()).isEqualTo("https://static-cdn.jtvnw.net/foto.png");
		assertThat(transmision.titulo()).isEqualTo("Búsqueda del tesoro");
		assertThat(transmision.juego()).isEqualTo("Minecraft");
		assertThat(transmision.espectadores()).isEqualTo(42);
		assertThat(transmision.inicio()).isEqualTo(Instant.parse("2026-12-08T20:00:00Z"));
		twitch.verify();
	}

	@Test
	void sinTransmisionElCanalEstaOffline() {
		esperarToken("token-1");
		twitch.expect(requestTo(API + "/streams?user_login=linnaqt"))
				.andRespond(withSuccess("{\"data\":[],\"pagination\":{}}", MediaType.APPLICATION_JSON));

		assertThat(cliente.transmision("linnaqt")).isEmpty();
	}

	@Test
	void obtieneTituloYJuegoDelCanalAunqueEsteOffline() {
		esperarToken("token-1");
		twitch.expect(requestTo(API + "/channels?broadcaster_id=123"))
				.andRespond(withSuccess("""
						{"data":[{"broadcaster_id":"123","broadcaster_login":"linnaqt","broadcaster_name":"Linnaqt",
						 "game_name":"Minecraft","title":"Construyendo en Cuyolandia","delay":0,"tags":[]}]}
						""", MediaType.APPLICATION_JSON));

		var canal = cliente.canal("123").orElseThrow();
		assertThat(canal.titulo()).isEqualTo("Construyendo en Cuyolandia");
		assertThat(canal.juego()).isEqualTo("Minecraft");
	}

	@Test
	void renuevaElTokenSiTwitchLoRechaza() {
		esperarToken("token-viejo");
		twitch.expect(requestTo(API + "/streams?user_login=linnaqt"))
				.andExpect(header("Authorization", "Bearer token-viejo"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED));
		esperarToken("token-nuevo");
		twitch.expect(requestTo(API + "/streams?user_login=linnaqt"))
				.andExpect(header("Authorization", "Bearer token-nuevo"))
				.andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

		assertThat(cliente.transmision("linnaqt")).isEmpty();
		twitch.verify();
	}

	private void esperarToken(String token) {
		twitch.expect(requestTo(AUTH + "/token"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().formDataContains(java.util.Map.of(
						"client_id", "id-app", "client_secret", "secreto-app", "grant_type", "client_credentials")))
				.andRespond(withSuccess("{\"access_token\":\"" + token + "\",\"expires_in\":5000000,\"token_type\":\"bearer\"}",
						MediaType.APPLICATION_JSON));
	}
}
