package com.busqueda.backend.minecraft;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

/**
 * Consulta el estado de un servidor de Minecraft Java con el protocolo
 * "Server List Ping": la misma consulta que hace el juego en la lista de
 * multijugador. No requiere permisos de administrador en el servidor.
 *
 * @see <a href="https://minecraft.wiki/w/Java_Edition_protocol/Server_List_Ping">Server List Ping</a>
 */
@Component
public class ServidorMinecraftClient {

	private static final int TIEMPO_MAXIMO_MS = 3000;
	/** Para consultar el estado el servidor acepta cualquier versión de protocolo. */
	private static final int VERSION_PROTOCOLO = 47;
	private static final int ESTADO_STATUS = 1;
	private static final int MAXIMO_RESPUESTA = 1 << 20;
	private static final int MAXIMO_ICONO = 256 * 1024;
	private static final Pattern ICONO_PNG = Pattern.compile("^data:image/png;base64,[A-Za-z0-9+/]+={0,2}$");

	private final ObjectMapper objectMapper;

	public ServidorMinecraftClient(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	/**
	 * @param encendido   false si quien respondió es un proxy del hosting con el servidor apagado
	 *                    o dormido (exaroton responde así: protocolo -1 y versión "◉ Sleeping")
	 * @param descripcion texto del servidor (MOTD) con sus colores
	 * @param icono       ícono 64x64 como data URI PNG, o null si el servidor no tiene
	 */
	public record Respuesta(boolean encendido, String version, int jugadoresConectados, int jugadoresMaximo, long latenciaMs,
			List<TextoMinecraft.Segmento> descripcion, String icono) {
	}

	/**
	 * @throws IOException si el servidor no responde (apagado, dirección incorrecta, etc.)
	 */
	public Respuesta consultar(DireccionServidor direccion) throws IOException {
		try (Socket socket = new Socket()) {
			socket.connect(new InetSocketAddress(direccion.host(), direccion.puerto()), TIEMPO_MAXIMO_MS);
			socket.setSoTimeout(TIEMPO_MAXIMO_MS);
			OutputStream salida = socket.getOutputStream();
			DataInputStream entrada = new DataInputStream(new BufferedInputStream(socket.getInputStream()));

			var handshake = new ByteArrayOutputStream();
			var datos = new DataOutputStream(handshake);
			escribirVarInt(datos, 0x00);
			escribirVarInt(datos, VERSION_PROTOCOLO);
			escribirTexto(datos, direccion.host());
			datos.writeShort(direccion.puerto());
			escribirVarInt(datos, ESTADO_STATUS);

			var solicitud = new ByteArrayOutputStream();
			escribirPaquete(solicitud, handshake.toByteArray());
			escribirPaquete(solicitud, new byte[] { 0x00 }); // Status Request
			long inicio = System.nanoTime();
			salida.write(solicitud.toByteArray());
			salida.flush();

			leerVarInt(entrada); // longitud del paquete
			int idPaquete = leerVarInt(entrada);
			if (idPaquete != 0x00) {
				throw new IOException("Respuesta inesperada del servidor (paquete " + idPaquete + ")");
			}
			int largo = leerVarInt(entrada);
			if (largo <= 0 || largo > MAXIMO_RESPUESTA) {
				throw new IOException("Respuesta de tamaño inválido: " + largo);
			}
			byte[] json = new byte[largo];
			entrada.readFully(json);
			long latenciaMs = (System.nanoTime() - inicio) / 1_000_000;

			EstadoJson estado = objectMapper.readValue(json, EstadoJson.class);
			return new Respuesta(
					encendido(estado.version()),
					estado.version() != null ? estado.version().name() : null,
					estado.players() != null ? estado.players().online() : 0,
					estado.players() != null ? estado.players().max() : 0,
					latenciaMs,
					TextoMinecraft.aSegmentos(estado.description()),
					iconoValido(estado.favicon()));
		}
		catch (tools.jackson.core.JacksonException ex) {
			throw new IOException("El servidor devolvió un estado ilegible", ex);
		}
	}

	private record EstadoJson(VersionJson version, JugadoresJson players, Object description, String favicon) {
	}

	private record VersionJson(String name, Integer protocol) {
	}

	/**
	 * Un servidor de Minecraft real informa su número de protocolo (p. ej. 763 para 1.20.1). Los
	 * proxies de los hostings, que responden mientras el servidor está apagado, informan -1.
	 */
	private static boolean encendido(VersionJson version) {
		return version == null || version.protocol() == null || version.protocol() >= 0;
	}

	private record JugadoresJson(int online, int max) {
	}

	/** Solo se acepta un PNG en base64: el valor viene de un servidor externo y termina en un <img>. */
	static String iconoValido(String favicon) {
		if (favicon == null || favicon.length() > MAXIMO_ICONO) {
			return null;
		}
		String limpio = favicon.replaceAll("\\s", "");
		return ICONO_PNG.matcher(limpio).matches() ? limpio : null;
	}

	// --- Codificación del protocolo de Minecraft ---

	static void escribirPaquete(OutputStream salida, byte[] contenido) throws IOException {
		var datos = new DataOutputStream(salida);
		escribirVarInt(datos, contenido.length);
		datos.write(contenido);
	}

	static void escribirTexto(DataOutputStream salida, String texto) throws IOException {
		byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
		escribirVarInt(salida, bytes.length);
		salida.write(bytes);
	}

	static void escribirVarInt(DataOutputStream salida, int valor) throws IOException {
		while ((valor & ~0x7F) != 0) {
			salida.writeByte((valor & 0x7F) | 0x80);
			valor >>>= 7;
		}
		salida.writeByte(valor);
	}

	static int leerVarInt(InputStream entrada) throws IOException {
		int valor = 0;
		for (int posicion = 0; posicion < 35; posicion += 7) {
			int b = entrada.read();
			if (b == -1) {
				throw new EOFException("El servidor cerró la conexión");
			}
			valor |= (b & 0x7F) << posicion;
			if ((b & 0x80) == 0) {
				return valor;
			}
		}
		throw new IOException("VarInt demasiado largo");
	}
}
