package com.busqueda.backend.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.twitch.TwitchClient;
import com.busqueda.backend.twitch.TwitchClient.Canal;
import com.busqueda.backend.twitch.TwitchClient.Transmision;
import com.busqueda.backend.twitch.TwitchClient.Usuario;

class EstadoTwitchServiceTests {

	private static final Usuario LINNAQT = new Usuario("123", "linnaqt", "Linnaqt",
			"https://static-cdn.jtvnw.net/foto.png");

	private final TwitchClient cliente = mock(TwitchClient.class);
	private final RelojManual reloj = new RelojManual();

	private EstadoTwitchService servicio(String clientId, String canal) {
		var properties = new AppProperties(new AppProperties.Cors(List.of()),
				new AppProperties.Minecraft("https://api.mojang.com", "", null, null),
				new AppProperties.Twitch("https://api.twitch.tv/helix", "https://id.twitch.tv/oauth2", clientId,
						"secreto", canal), null, null);
		return new EstadoTwitchService(cliente, properties, reloj);
	}

	@Test
	void sinCredencialesNoConsultaTwitch() {
		var estado = servicio("", "linnaqt").estado();
		assertThat(estado.configurado()).isFalse();
		assertThat(estado.disponible()).isFalse();
		verify(cliente, never()).usuario(anyString());
	}

	@Test
	void indicaQueElCanalEstaEnVivo() {
		given(cliente.usuario("linnaqt")).willReturn(Optional.of(LINNAQT));
		given(cliente.transmision("linnaqt")).willReturn(Optional.of(
				new Transmision("Búsqueda del tesoro", "Minecraft", 42, Instant.parse("2026-12-08T20:00:00Z"))));

		var estado = servicio("id", " Linnaqt ").estado();

		assertThat(estado.disponible()).isTrue();
		assertThat(estado.enVivo()).isTrue();
		assertThat(estado.nombre()).isEqualTo("Linnaqt");
		assertThat(estado.imagen()).isEqualTo("https://static-cdn.jtvnw.net/foto.png");
		assertThat(estado.url()).isEqualTo("https://www.twitch.tv/linnaqt");
		assertThat(estado.titulo()).isEqualTo("Búsqueda del tesoro");
		assertThat(estado.juego()).isEqualTo("Minecraft");
		assertThat(estado.espectadores()).isEqualTo(42);
		// En vivo no hace falta consultar los datos del canal
		verify(cliente, never()).canal(anyString());
	}

	@Test
	void offlineMuestraTituloYJuegoDelUltimoStream() {
		given(cliente.usuario("linnaqt")).willReturn(Optional.of(LINNAQT));
		given(cliente.transmision("linnaqt")).willReturn(Optional.empty());
		given(cliente.canal("123")).willReturn(Optional.of(new Canal("Construyendo en Cuyolandia", "Minecraft")));

		var estado = servicio("id", "linnaqt").estado();

		assertThat(estado.enVivo()).isFalse();
		assertThat(estado.titulo()).isEqualTo("Construyendo en Cuyolandia");
		assertThat(estado.juego()).isEqualTo("Minecraft");
		assertThat(estado.espectadores()).isNull();
	}

	@Test
	void guardaElEstadoUnMinuto() {
		given(cliente.usuario("linnaqt")).willReturn(Optional.of(LINNAQT));
		given(cliente.transmision("linnaqt")).willReturn(Optional.empty());
		var servicio = servicio("id", "linnaqt");

		servicio.estado();
		servicio.estado();
		verify(cliente, times(1)).transmision("linnaqt");

		reloj.avanzar(EstadoTwitchService.VIGENCIA.toSeconds());
		servicio.estado();
		verify(cliente, times(2)).transmision("linnaqt");
	}

	@Test
	void siTwitchFallaMantieneLosUltimosDatos() {
		given(cliente.usuario("linnaqt")).willReturn(Optional.of(LINNAQT))
				.willThrow(new IllegalStateException("Twitch caído"));
		given(cliente.transmision("linnaqt")).willReturn(Optional.empty());
		var servicio = servicio("id", "linnaqt");
		servicio.estado();
		reloj.avanzar(EstadoTwitchService.VIGENCIA.toSeconds());

		var estado = servicio.estado();
		assertThat(estado.disponible()).isTrue();
		assertThat(estado.nombre()).isEqualTo("Linnaqt");
	}

	@Test
	void canalInexistenteNoEstaDisponible() {
		given(cliente.usuario("noexiste")).willReturn(Optional.empty());
		var estado = servicio("id", "noexiste").estado();
		assertThat(estado.configurado()).isTrue();
		assertThat(estado.disponible()).isFalse();
	}

	private static final class RelojManual extends Clock {

		private Instant ahora = Instant.parse("2026-12-08T20:00:00Z");

		void avanzar(long segundos) {
			ahora = ahora.plusSeconds(segundos);
		}

		@Override
		public Instant instant() {
			return ahora;
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}
	}
}
