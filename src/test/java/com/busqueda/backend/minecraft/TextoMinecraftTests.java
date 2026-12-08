package com.busqueda.backend.minecraft;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.busqueda.backend.minecraft.TextoMinecraft.Segmento;

class TextoMinecraftTests {

	@Test
	void interpretaCodigosDeColorClasicos() {
		var segmentos = TextoMinecraft.aSegmentos("§2Binvenidos §4al §ede §dLinnaqt");

		assertThat(segmentos).containsExactly(
				new Segmento("Binvenidos ", "#00AA00", false, false, false, false),
				new Segmento("al ", "#AA0000", false, false, false, false),
				new Segmento("de ", "#FFFF55", false, false, false, false),
				new Segmento("Linnaqt", "#FF55FF", false, false, false, false));
		assertThat(TextoMinecraft.textoPlano(segmentos)).isEqualTo("Binvenidos al de Linnaqt");
	}

	@Test
	void unColorNuevoReiniciaElFormatoYReseteaConR() {
		var segmentos = TextoMinecraft.aSegmentos("§lNegrita§6dorado§r normal");

		assertThat(segmentos).containsExactly(
				new Segmento("Negrita", null, true, false, false, false),
				new Segmento("dorado", "#FFAA00", false, false, false, false),
				new Segmento(" normal", null, false, false, false, false));
	}

	@Test
	void interpretaElFormatoJsonDeChat() {
		Object descripcion = Map.of(
				"text", "",
				"extra", List.of(
						Map.of("text", "Cuyo", "color", "gold", "bold", true),
						Map.of("text", "landia", "color", "#12ab34"),
						"§9 azul"));

		assertThat(TextoMinecraft.aSegmentos(descripcion)).containsExactly(
				new Segmento("Cuyo", "#FFAA00", true, false, false, false),
				new Segmento("landia", "#12AB34", false, false, false, false),
				new Segmento(" azul", "#5555FF", false, false, false, false));
	}

	@Test
	void toleraDescripcionVaciaOAusente() {
		assertThat(TextoMinecraft.aSegmentos(null)).isEmpty();
		assertThat(TextoMinecraft.aSegmentos(Map.of("text", ""))).isEmpty();
	}
}
