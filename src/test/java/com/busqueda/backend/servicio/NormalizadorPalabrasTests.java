package com.busqueda.backend.servicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NormalizadorPalabrasTests {

	@Test
	void ignoraMayusculasTildesYEspacios() {
		assertThat(NormalizadorPalabras.coinciden("  Diamante   ROJÓ ", "diamante rojo")).isTrue();
		assertThat(NormalizadorPalabras.coinciden("Ñandú", "nandu")).isTrue();
	}

	@Test
	void distinguePalabrasDiferentes() {
		assertThat(NormalizadorPalabras.coinciden("diamante", "diamantes")).isFalse();
		assertThat(NormalizadorPalabras.coinciden(null, "diamante")).isFalse();
	}
}
