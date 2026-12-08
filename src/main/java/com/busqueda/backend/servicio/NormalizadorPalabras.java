package com.busqueda.backend.servicio;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normaliza palabras clave para compararlas sin importar mayúsculas, tildes ni
 * espacios extra: "  Diamante   ROJÓ " y "diamante rojo" se consideran iguales.
 */
public final class NormalizadorPalabras {

	private static final Pattern MARCAS_DIACRITICAS = Pattern.compile("\\p{M}+");
	private static final Pattern ESPACIOS = Pattern.compile("\\s+");

	private NormalizadorPalabras() {
	}

	public static String normalizar(String texto) {
		if (texto == null) {
			return "";
		}
		String sinTildes = MARCAS_DIACRITICAS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
		return ESPACIOS.matcher(sinTildes.strip()).replaceAll(" ").toLowerCase(Locale.ROOT);
	}

	public static boolean coinciden(String a, String b) {
		return normalizar(a).equals(normalizar(b));
	}
}
