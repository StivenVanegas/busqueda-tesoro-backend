package com.busqueda.backend.minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Convierte el texto con formato de Minecraft (descripción del servidor) en
 * segmentos con su color y estilo, listos para mostrarse en la web.
 * <p>
 * Soporta los códigos clásicos con {@code §} (p. ej. {@code §2Hola §lmundo}) y el
 * formato JSON de chat ({@code {"text": "...", "color": "gold", "extra": [...]}}).
 */
public final class TextoMinecraft {

	/** Un trozo de texto con un mismo estilo. {@code color} es CSS (#RRGGBB) o null. */
	public record Segmento(String texto, String color, boolean negrita, boolean cursiva, boolean subrayado,
			boolean tachado) {
	}

	private record Estilo(String color, boolean negrita, boolean cursiva, boolean subrayado, boolean tachado) {

		static final Estilo NORMAL = new Estilo(null, false, false, false, false);

		Estilo conColor(String nuevoColor) {
			return new Estilo(nuevoColor, negrita, cursiva, subrayado, tachado);
		}
	}

	/** Colores oficiales en el orden de los códigos 0-9 y a-f. */
	private static final String[] NOMBRES = { "black", "dark_blue", "dark_green", "dark_aqua", "dark_red",
			"dark_purple", "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow",
			"white" };
	private static final String[] HEX = { "#000000", "#0000AA", "#00AA00", "#00AAAA", "#AA0000", "#AA00AA",
			"#FFAA00", "#AAAAAA", "#555555", "#5555FF", "#55FF55", "#55FFFF", "#FF5555", "#FF55FF", "#FFFF55",
			"#FFFFFF" };
	private static final String CODIGOS = "0123456789abcdef";
	private static final Pattern COLOR_HEX = Pattern.compile("^#[0-9A-Fa-f]{6}$");
	private static final int MAXIMO_SEGMENTOS = 200;

	private TextoMinecraft() {
	}

	/**
	 * @param descripcion el campo "description" del estado del servidor: texto,
	 *                    objeto JSON de chat (Map) o lista de ellos
	 */
	public static List<Segmento> aSegmentos(Object descripcion) {
		List<Segmento> segmentos = new ArrayList<>();
		recorrer(descripcion, Estilo.NORMAL, segmentos, 0);
		return unirIguales(segmentos);
	}

	public static String textoPlano(List<Segmento> segmentos) {
		return segmentos.stream().map(Segmento::texto).collect(Collectors.joining()).strip();
	}

	private static void recorrer(Object nodo, Estilo heredado, List<Segmento> salida, int profundidad) {
		if (nodo == null || profundidad > 20 || salida.size() > MAXIMO_SEGMENTOS) {
			return;
		}
		if (nodo instanceof String texto) {
			leerCodigos(texto, heredado, salida);
		}
		else if (nodo instanceof List<?> lista) {
			for (Object hijo : lista) {
				recorrer(hijo, heredado, salida, profundidad + 1);
			}
		}
		else if (nodo instanceof Map<?, ?> componente) {
			Estilo estilo = aplicarEstilo(componente, heredado);
			if (componente.get("text") instanceof String texto) {
				leerCodigos(texto, estilo, salida);
			}
			if (componente.get("extra") instanceof List<?> extra) {
				for (Object hijo : extra) {
					recorrer(hijo, estilo, salida, profundidad + 1);
				}
			}
		}
	}

	private static Estilo aplicarEstilo(Map<?, ?> componente, Estilo heredado) {
		String color = heredado.color();
		if (componente.get("color") instanceof String nombre) {
			color = colorCss(nombre, color);
		}
		return new Estilo(color,
				bandera(componente.get("bold"), heredado.negrita()),
				bandera(componente.get("italic"), heredado.cursiva()),
				bandera(componente.get("underlined"), heredado.subrayado()),
				bandera(componente.get("strikethrough"), heredado.tachado()));
	}

	private static boolean bandera(Object valor, boolean heredado) {
		return valor instanceof Boolean b ? b : heredado;
	}

	private static String colorCss(String nombre, String porDefecto) {
		if (COLOR_HEX.matcher(nombre).matches()) {
			return nombre.toUpperCase();
		}
		for (int i = 0; i < NOMBRES.length; i++) {
			if (NOMBRES[i].equals(nombre)) {
				return HEX[i];
			}
		}
		return porDefecto;
	}

	/** Interpreta los códigos clásicos "§X" dentro de un texto. */
	private static void leerCodigos(String texto, Estilo inicial, List<Segmento> salida) {
		Estilo actual = inicial;
		StringBuilder buffer = new StringBuilder();
		for (int i = 0; i < texto.length(); i++) {
			char c = texto.charAt(i);
			if (c == '§' && i + 1 < texto.length()) {
				agregar(buffer, actual, salida);
				char codigo = Character.toLowerCase(texto.charAt(++i));
				int indiceColor = CODIGOS.indexOf(codigo);
				if (indiceColor >= 0) {
					// Un color nuevo reinicia el formato, como en el juego
					actual = Estilo.NORMAL.conColor(HEX[indiceColor]);
				}
				else {
					actual = switch (codigo) {
						case 'l' -> new Estilo(actual.color(), true, actual.cursiva(), actual.subrayado(), actual.tachado());
						case 'o' -> new Estilo(actual.color(), actual.negrita(), true, actual.subrayado(), actual.tachado());
						case 'n' -> new Estilo(actual.color(), actual.negrita(), actual.cursiva(), true, actual.tachado());
						case 'm' -> new Estilo(actual.color(), actual.negrita(), actual.cursiva(), actual.subrayado(), true);
						case 'r' -> inicial;
						default -> actual; // §k (texto aleatorio) y códigos desconocidos se ignoran
					};
				}
			}
			else {
				buffer.append(c);
			}
		}
		agregar(buffer, actual, salida);
	}

	private static void agregar(StringBuilder buffer, Estilo estilo, List<Segmento> salida) {
		if (!buffer.isEmpty()) {
			salida.add(new Segmento(buffer.toString(), estilo.color(), estilo.negrita(), estilo.cursiva(),
					estilo.subrayado(), estilo.tachado()));
			buffer.setLength(0);
		}
	}

	private static List<Segmento> unirIguales(List<Segmento> segmentos) {
		List<Segmento> unidos = new ArrayList<>();
		for (Segmento s : segmentos) {
			if (!unidos.isEmpty()) {
				Segmento ultimo = unidos.getLast();
				if (java.util.Objects.equals(ultimo.color(), s.color()) && ultimo.negrita() == s.negrita()
						&& ultimo.cursiva() == s.cursiva() && ultimo.subrayado() == s.subrayado()
						&& ultimo.tachado() == s.tachado()) {
					unidos.set(unidos.size() - 1, new Segmento(ultimo.texto() + s.texto(), s.color(), s.negrita(),
							s.cursiva(), s.subrayado(), s.tachado()));
					continue;
				}
			}
			unidos.add(s);
		}
		return unidos;
	}
}
