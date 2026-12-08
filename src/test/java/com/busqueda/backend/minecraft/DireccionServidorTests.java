package com.busqueda.backend.minecraft;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DireccionServidorTests {

	@Test
	void usaElPuertoEscritoEnLaDireccion() {
		assertThat(DireccionServidor.resolver(" play.ejemplo.com:25570 ", null))
				.isEqualTo(new DireccionServidor("play.ejemplo.com", 25570));
	}

	@Test
	void usaElPuertoConfigurado() {
		assertThat(DireccionServidor.resolver("play.ejemplo.com", 25580))
				.isEqualTo(new DireccionServidor("play.ejemplo.com", 25580));
	}

	@Test
	void sinPuertoNiRegistroSrvUsaElPorDefecto() {
		assertThat(DireccionServidor.resolver("localhost", null))
				.isEqualTo(new DireccionServidor("localhost", 25565));
	}
}
