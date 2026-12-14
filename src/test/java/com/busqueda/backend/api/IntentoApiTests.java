package com.busqueda.backend.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.busqueda.backend.dominio.Intento;
import com.busqueda.backend.dominio.Intento.Resultado;
import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.dominio.Pista;
import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.IntentoRepository;
import com.busqueda.backend.repositorio.JugadorRepository;
import com.busqueda.backend.repositorio.PistaRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IntentoApiTests {

	private static final UUID DISPOSITIVO = UUID.fromString("5b1f2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PistaRepository pistaRepository;

	@Autowired
	private JugadorRepository jugadorRepository;

	@Autowired
	private DescubrimientoRepository descubrimientoRepository;

	@Autowired
	private IntentoRepository intentoRepository;

	private Jugador steve;
	private Jugador alex;

	@BeforeEach
	void preparar() {
		pistaRepository.save(new Pista(1, "creeper", "Ve al faro."));
		pistaRepository.save(new Pista(2, "diamante", "Busca bajo el puente."));
		steve = jugadorRepository.save(new Jugador(UUID.randomUUID(), "Steve", Instant.now()));
		alex = jugadorRepository.save(new Jugador(UUID.randomUUID(), "Alex", Instant.now()));
	}

	@AfterEach
	void limpiar() {
		intentoRepository.deleteAll();
		descubrimientoRepository.deleteAll();
		jugadorRepository.deleteAll();
		pistaRepository.deleteAll();
	}

	@Test
	void registraCadaIntentoConSuOrigen() throws Exception {
		// Alex prueba una palabra y luego, en el mismo navegador, entra como Steve
		mockMvc.perform(enviar(alex, "zombie").header("X-Dispositivo", DISPOSITIVO.toString())
				.with(ip("10.0.0.7"))).andExpect(status().isUnprocessableContent());

		for (String palabra : List.of(" Creeper ", "creeper", "zombie")) {
			mockMvc.perform(enviar(steve, palabra)
					.header("X-Dispositivo", DISPOSITIVO.toString())
					.header("X-Jugador-Anterior", alex.getUuid().toString())
					.with(ip("10.0.0.7")));
		}

		List<Intento> deSteve = intentos(steve);
		assertThat(deSteve).extracting(Intento::getPalabra).containsExactly("Creeper", "creeper", "zombie");
		assertThat(deSteve).extracting(Intento::getResultado)
				.containsExactly(Resultado.CORRECTA, Resultado.REPETIDA, Resultado.INCORRECTA);
		assertThat(deSteve).extracting(Intento::getPistaOrden).containsExactly(1, 1, 2);
		assertThat(deSteve).allSatisfy(intento -> {
			assertThat(intento.getNombreJugador()).isEqualTo("Steve");
			assertThat(intento.getDispositivo()).isEqualTo(DISPOSITIVO);
			assertThat(intento.getNombreAnterior()).isEqualTo("Alex");
			assertThat(intento.getCreadoEn()).isNotNull();
		});

		// La IP no se guarda: solo una huella, igual para los dos nombres
		Intento deAlex = intentos(alex).getFirst();
		assertThat(deAlex.getNombreAnterior()).isNull();
		assertThat(deAlex.getHuellaIp()).hasSize(32).doesNotContain("10.0.0.7");
		assertThat(deSteve).extracting(Intento::getHuellaIp).containsOnly(deAlex.getHuellaIp());
	}

	@Test
	void otraIpTieneOtraHuella() throws Exception {
		mockMvc.perform(enviar(steve, "zombie").with(ip("10.0.0.7")));
		mockMvc.perform(enviar(alex, "zombie").with(ip("10.0.0.8")));
		assertThat(intentos(steve).getFirst().getHuellaIp()).isNotEqualTo(intentos(alex).getFirst().getHuellaIp());
	}

	@Test
	void registraLaPenalizacionYLosIntentosBloqueados() throws Exception {
		for (String palabra : List.of("zombie", "arana", "esqueleto", "creeper")) {
			mockMvc.perform(enviar(steve, palabra));
		}
		assertThat(intentos(steve)).extracting(Intento::getResultado).containsExactly(Resultado.INCORRECTA,
				Resultado.INCORRECTA, Resultado.PENALIZADO, Resultado.BLOQUEADO);
		assertThat(intentos(steve).getLast().getPistaOrden()).isNull();
	}

	@Test
	void soloAceptaLetras() throws Exception {
		for (String palabra : List.of("creeper2", "dos palabras", "creeper!", "123")) {
			mockMvc.perform(enviar(steve, palabra))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"))
					.andExpect(jsonPath("$.detail").value("La palabra clave solo puede tener letras."));
		}
		// Las tildes y la ñ son letras
		mockMvc.perform(enviar(steve, "Araña")).andExpect(status().isUnprocessableContent());

		// Lo rechazado por no ser letras no cuenta como error ni se registra
		mockMvc.perform(get("/api/jugadores/{uuid}/progreso", steve.getUuid()))
				.andExpect(jsonPath("$.errores").value(1));
		assertThat(intentos(steve)).extracting(Intento::getPalabra).containsExactly("Araña");
	}

	@Test
	void ignoraCabecerasInvalidasYElMismoJugadorComoAnterior() throws Exception {
		mockMvc.perform(enviar(steve, "creeper")
				.header("X-Dispositivo", "no-es-un-uuid")
				.header("X-Jugador-Anterior", steve.getUuid().toString()))
				.andExpect(status().isOk());

		Intento intento = intentos(steve).getFirst();
		assertThat(intento.getDispositivo()).isNull();
		assertThat(intento.getNombreAnterior()).isNull();
	}

	private MockHttpServletRequestBuilder enviar(Jugador jugador, String palabra) {
		return post("/api/jugadores/{uuid}/palabras-clave", jugador.getUuid())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"palabraClave\":\"" + palabra + "\"}");
	}

	private static RequestPostProcessor ip(String ip) {
		return request -> {
			request.setRemoteAddr(ip);
			return request;
		};
	}

	private List<Intento> intentos(Jugador jugador) {
		return intentoRepository.findByJugadorOrderByIdAsc(jugador);
	}
}
