package com.busqueda.backend.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.minecraft.ServidorMinecraftClient;
import com.busqueda.backend.minecraft.TextoMinecraft;

class EstadoServidorServiceTests {

	private static final String ICONO = "data:image/png;base64,iVBORw0KGgo=";

	private final ServidorMinecraftClient cliente = mock(ServidorMinecraftClient.class);
	private final RelojManual reloj = new RelojManual();

	private EstadoServidorService servicio(String host) {
		var properties = new AppProperties(new AppProperties.Cors(List.of()),
				new AppProperties.Minecraft("https://api.mojang.com", host, 25565, "Cuyolandia"), null, null, null);
		return new EstadoServidorService(cliente, properties, reloj);
	}

	@Test
	void sinServidorConfiguradoNoConsulta() throws Exception {
		var estado = servicio("").estado();
		assertThat(estado.configurado()).isFalse();
		verify(cliente, times(0)).consultar(any());
	}

	@Test
	void guardaElEstadoDuranteUnosSegundos() throws Exception {
		given(cliente.consultar(any())).willReturn(new ServidorMinecraftClient.Respuesta(true, "1.21.4", 5, 20, 40,
				TextoMinecraft.aSegmentos("§2Hola"), ICONO));
		var servicio = servicio("play.ejemplo.com");

		var estado = servicio.estado();
		servicio.estado();
		assertThat(estado.enLinea()).isTrue();
		assertThat(estado.jugadoresConectados()).isEqualTo(5);
		assertThat(estado.jugadoresMaximo()).isEqualTo(20);
		assertThat(estado.nombre()).isEqualTo("Cuyolandia");
		assertThat(estado.descripcionTexto()).isEqualTo("Hola");
		assertThat(estado.icono()).isEqualTo(ICONO);
		verify(cliente, times(1)).consultar(any());

		reloj.avanzar(EstadoServidorService.VIGENCIA.toSeconds());
		servicio.estado();
		verify(cliente, times(2)).consultar(any());
	}

	@Test
	void conservaElIconoCuandoElServidorSeApaga() throws Exception {
		given(cliente.consultar(any())).willReturn(new ServidorMinecraftClient.Respuesta(true, "1.21.4", 5, 20, 40, List.of(), ICONO))
				.willThrow(new IOException("Connection refused"));
		var servicio = servicio("play.ejemplo.com");
		servicio.estado();
		reloj.avanzar(EstadoServidorService.VIGENCIA.toSeconds());

		var apagado = servicio.estado();
		assertThat(apagado.enLinea()).isFalse();
		assertThat(apagado.icono()).isEqualTo(ICONO);
		assertThat(apagado.nombre()).isEqualTo("Cuyolandia");
	}

	@Test
	void reportaFueraDeLineaSiRespondeElProxyDelHosting() throws Exception {
		given(cliente.consultar(any())).willReturn(
				new ServidorMinecraftClient.Respuesta(false, "§9◉ Sleeping", 0, 30, 40, List.of(), ICONO));
		var estado = servicio("play.ejemplo.com").estado();
		assertThat(estado.enLinea()).isFalse();
		assertThat(estado.jugadoresConectados()).isNull();
		assertThat(estado.descripcion()).isEmpty();
		assertThat(estado.icono()).isEqualTo(ICONO);
	}

	@Test
	void reportaFueraDeLineaSiNoResponde() throws Exception {
		given(cliente.consultar(any())).willThrow(new IOException("Connection refused"));
		var estado = servicio("play.ejemplo.com").estado();
		assertThat(estado.configurado()).isTrue();
		assertThat(estado.enLinea()).isFalse();
		assertThat(estado.jugadoresConectados()).isNull();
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
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}
	}
}
