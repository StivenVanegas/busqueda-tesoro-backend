package com.busqueda.backend.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.dominio.Pista;
import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.IntentoRepository;
import com.busqueda.backend.repositorio.JugadorRepository;
import com.busqueda.backend.repositorio.PistaRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PenalizacionApiTests {

	private static final Instant INICIO = Instant.parse("2026-12-08T20:00:00Z");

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

	/** Reloj controlado para poder "adelantar" el tiempo. */
	@MockitoBean
	private Clock clock;

	private Instant ahora = INICIO;
	private UUID steve;

	@BeforeEach
	void preparar() {
		given(clock.instant()).willAnswer(invocacion -> ahora);
		pistaRepository.save(new Pista(1, "creeper", "Ve al faro."));
		pistaRepository.save(new Pista(2, "diamante", "Busca bajo el puente."));
		pistaRepository.save(new Pista(3, "cofre", "¡Tesoro!"));
		steve = jugadorRepository.save(new Jugador(UUID.randomUUID(), "Steve", INICIO)).getUuid();
	}

	@AfterEach
	void limpiar() {
		intentoRepository.deleteAll();
		descubrimientoRepository.deleteAll();
		jugadorRepository.deleteAll();
		pistaRepository.deleteAll();
	}

	@Test
	void tresErroresPenalizanCuatroHoras() throws Exception {
		enviar("zombie")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.codigo").value("PALABRA_INCORRECTA"))
				.andExpect(jsonPath("$.intentosRestantes").value(2));
		// Una palabra de una pista posterior también es un error
		enviar("diamante")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.intentosRestantes").value(1))
				.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Te queda 1 intento")));

		enviar("esqueleto")
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.codigo").value("JUGADOR_PENALIZADO"))
				.andExpect(jsonPath("$.penalizadoHasta").value("2026-12-09T00:00:00Z"));

		// Penalizado: ni siquiera la palabra correcta se acepta
		ahora = INICIO.plus(Duration.ofHours(3).plusMinutes(59));
		enviar("creeper")
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.codigo").value("JUGADOR_PENALIZADO"));

		mockMvc.perform(get("/api/jugadores/{uuid}/progreso", steve))
				.andExpect(jsonPath("$.pistas").isEmpty())
				.andExpect(jsonPath("$.errores").value(3))
				.andExpect(jsonPath("$.maxErrores").value(3))
				.andExpect(jsonPath("$.penalizadoHasta").value("2026-12-09T00:00:00Z"));

		mockMvc.perform(get("/api/penalizaciones"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.maxErrores").value(3))
				.andExpect(jsonPath("$.duracionMinutos").value(240))
				.andExpect(jsonPath("$.penalizados.length()").value(1))
				.andExpect(jsonPath("$.penalizados[0].nombre").value("Steve"))
				.andExpect(jsonPath("$.penalizados[0].penalizaciones").value(1))
				.andExpect(jsonPath("$.conErrores").isEmpty());

		// Pasadas las 4 horas puede volver a jugar y empieza sin errores
		ahora = INICIO.plus(Duration.ofHours(4));
		enviar("creeper").andExpect(status().isOk()).andExpect(jsonPath("$.pista.orden").value(1));

		mockMvc.perform(get("/api/jugadores/{uuid}/progreso", steve))
				.andExpect(jsonPath("$.errores").value(0))
				.andExpect(jsonPath("$.penalizadoHasta").doesNotExist());
		mockMvc.perform(get("/api/penalizaciones"))
				.andExpect(jsonPath("$.penalizados").isEmpty())
				.andExpect(jsonPath("$.conErrores").isEmpty());
	}

	@Test
	void desbloquearUnaPistaReiniciaLosErrores() throws Exception {
		enviar("zombie").andExpect(status().isUnprocessableContent());
		enviar("araña").andExpect(status().isUnprocessableContent());
		enviar("creeper").andExpect(status().isOk());

		enviar("zombie").andExpect(status().isUnprocessableContent());
		enviar("araña")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.intentosRestantes").value(1));

		mockMvc.perform(get("/api/penalizaciones"))
				.andExpect(jsonPath("$.penalizados").isEmpty())
				.andExpect(jsonPath("$.conErrores.length()").value(1))
				.andExpect(jsonPath("$.conErrores[0].nombre").value("Steve"))
				.andExpect(jsonPath("$.conErrores[0].errores").value(2));
	}

	@Test
	void repetirUnaPalabraYaResueltaNoEsUnError() throws Exception {
		enviar("creeper").andExpect(status().isOk());
		for (int i = 0; i < 3; i++) {
			enviar("creeper").andExpect(status().isOk()).andExpect(jsonPath("$.nueva").value(false));
		}
		mockMvc.perform(get("/api/jugadores/{uuid}/progreso", steve))
				.andExpect(jsonPath("$.errores").value(0));
	}

	private ResultActions enviar(String palabra) throws Exception {
		return mockMvc.perform(post("/api/jugadores/{uuid}/palabras-clave", steve)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"palabraClave\":\"" + palabra + "\"}"));
	}
}
