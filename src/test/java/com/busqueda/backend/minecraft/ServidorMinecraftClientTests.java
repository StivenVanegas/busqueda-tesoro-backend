package com.busqueda.backend.minecraft;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class ServidorMinecraftClientTests {

	private final ServidorMinecraftClient cliente = new ServidorMinecraftClient(JsonMapper.builder().build());

	@Test
	void leeVersionYJugadoresDelServidor() throws Exception {
		String estado = """
				{"version":{"name":"Paper 1.21.4","protocol":769},
				 "players":{"max":20,"online":3,"sample":[{"name":"Steve","id":"8667ba71-b85a-4004-af54-457a9734eed7"}]},
				 "description":{"text":"§2Binvenidos §4al servidor"},"favicon":"data:image/png;base64,iVBORw0KGgo=","enforcesSecureChat":true}
				""";
		try (ServerSocket servidor = new ServerSocket(0)) {
			CompletableFuture<String> hostRecibido = CompletableFuture.supplyAsync(() -> responder(servidor, estado));

			var respuesta = cliente.consultar(new DireccionServidor("localhost", servidor.getLocalPort()));

			assertThat(respuesta.encendido()).isTrue();
			assertThat(respuesta.version()).isEqualTo("Paper 1.21.4");
			assertThat(respuesta.jugadoresConectados()).isEqualTo(3);
			assertThat(respuesta.jugadoresMaximo()).isEqualTo(20);
			assertThat(respuesta.latenciaMs()).isNotNegative();
			assertThat(TextoMinecraft.textoPlano(respuesta.descripcion())).isEqualTo("Binvenidos al servidor");
			assertThat(respuesta.descripcion().getFirst().color()).isEqualTo("#00AA00");
			assertThat(respuesta.icono()).isEqualTo("data:image/png;base64,iVBORw0KGgo=");
			assertThat(hostRecibido.get()).isEqualTo("localhost");
		}
	}

	@Test
	void detectaElProxyDelHostingConElServidorDormido() throws Exception {
		// Respuesta real de exaroton con el servidor dormido
		String estado = """
				{"version":{"protocol":-1,"name":"§9◉ Sleeping"},"players":{"online":0,"max":30,"sample":[]},
				 "description":{"text":"§2Binvenidos §4al servidor"},"modinfo":{"type":"FML","modList":[]}}
				""";
		try (ServerSocket servidor = new ServerSocket(0)) {
			CompletableFuture.supplyAsync(() -> responder(servidor, estado));

			var respuesta = cliente.consultar(new DireccionServidor("localhost", servidor.getLocalPort()));

			assertThat(respuesta.encendido()).isFalse();
		}
	}

	@Test
	void fallaSiElServidorNoResponde() throws Exception {
		int puertoLibre;
		try (ServerSocket temporal = new ServerSocket(0)) {
			puertoLibre = temporal.getLocalPort();
		}
		assertThatThrownBy(() -> cliente.consultar(new DireccionServidor("localhost", puertoLibre)))
				.isInstanceOf(IOException.class);
	}

	@Test
	void soloAceptaIconosPng() {
		assertThat(ServidorMinecraftClient.iconoValido("data:image/png;base64,iVBO\nRw0K")).isEqualTo("data:image/png;base64,iVBORw0K");
		assertThat(ServidorMinecraftClient.iconoValido("data:text/html;base64,PHNjcmlwdD4=")).isNull();
		assertThat(ServidorMinecraftClient.iconoValido("javascript:alert(1)")).isNull();
		assertThat(ServidorMinecraftClient.iconoValido(null)).isNull();
	}

	/** Simula un servidor de Minecraft: lee el handshake y la solicitud, y envía el estado. */
	private static String responder(ServerSocket servidor, String estadoJson) {
		try (Socket conexion = servidor.accept()) {
			var entrada = new DataInputStream(conexion.getInputStream());
			ServidorMinecraftClient.leerVarInt(entrada); // longitud handshake
			assertThat(ServidorMinecraftClient.leerVarInt(entrada)).isZero(); // id handshake
			ServidorMinecraftClient.leerVarInt(entrada); // protocolo
			byte[] host = new byte[ServidorMinecraftClient.leerVarInt(entrada)];
			entrada.readFully(host);
			entrada.readUnsignedShort(); // puerto
			assertThat(ServidorMinecraftClient.leerVarInt(entrada)).isEqualTo(1); // estado "status"
			assertThat(ServidorMinecraftClient.leerVarInt(entrada)).isEqualTo(1); // longitud status request
			assertThat(ServidorMinecraftClient.leerVarInt(entrada)).isZero(); // id status request

			var cuerpo = new ByteArrayOutputStream();
			var datos = new DataOutputStream(cuerpo);
			ServidorMinecraftClient.escribirVarInt(datos, 0x00);
			ServidorMinecraftClient.escribirTexto(datos, estadoJson);
			ServidorMinecraftClient.escribirPaquete(conexion.getOutputStream(), cuerpo.toByteArray());
			return new String(host);
		}
		catch (IOException ex) {
			throw new RuntimeException(ex);
		}
	}
}
