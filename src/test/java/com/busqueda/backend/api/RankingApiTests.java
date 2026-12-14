package com.busqueda.backend.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.busqueda.backend.dominio.Descubrimiento;
import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.dominio.Pista;
import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.IntentoRepository;
import com.busqueda.backend.repositorio.JugadorRepository;
import com.busqueda.backend.repositorio.PistaRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RankingApiTests {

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

	@AfterEach
	void limpiar() {
		intentoRepository.deleteAll();
		descubrimientoRepository.deleteAll();
		jugadorRepository.deleteAll();
		pistaRepository.deleteAll();
	}

	@Test
	void ordenaPorPistasYDesempataPorQuienLlegoPrimero() throws Exception {
		List<Pista> pistas = List.of(
				pistaRepository.save(new Pista(1, "uno", "m1")),
				pistaRepository.save(new Pista(2, "dos", "m2")),
				pistaRepository.save(new Pista(3, "tres", "m3")));

		jugadorConPistas("Lento", pistas.subList(0, 2), 60); // 2 pistas, última a los 60 min
		jugadorConPistas("Rapido", pistas.subList(0, 2), 30); // 2 pistas, última a los 30 min
		jugadorConPistas("Campeon", pistas, 90); // las 3 pistas
		jugadorConPistas("SinPistas", List.of(), 0); // no aparece en el ranking

		mockMvc.perform(get("/api/ranking"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalPistas").value(3))
				.andExpect(jsonPath("$.jugadores.length()").value(3))
				.andExpect(jsonPath("$.jugadores[0].posicion").value(1))
				.andExpect(jsonPath("$.jugadores[0].nombre").value("Campeon"))
				.andExpect(jsonPath("$.jugadores[0].pistas").value(3))
				.andExpect(jsonPath("$.jugadores[0].completada").value(true))
				.andExpect(jsonPath("$.jugadores[1].nombre").value("Rapido"))
				.andExpect(jsonPath("$.jugadores[1].completada").value(false))
				.andExpect(jsonPath("$.jugadores[2].nombre").value("Lento"))
				.andExpect(jsonPath("$.jugadores[2].posicion").value(3));
	}

	@Test
	void muestraComoMaximoDiezJugadores() throws Exception {
		Pista pista = pistaRepository.save(new Pista(1, "uno", "m1"));
		for (int i = 0; i < 12; i++) {
			jugadorConPistas("Jugador" + i, List.of(pista), i);
		}

		mockMvc.perform(get("/api/ranking"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.jugadores.length()").value(10))
				.andExpect(jsonPath("$.jugadores[0].nombre").value("Jugador0"))
				.andExpect(jsonPath("$.jugadores[9].nombre").value("Jugador9"));
	}

	@Test
	void incluyeElPuestoDelJugadorSiEstaFueraDelTop() throws Exception {
		Pista pista = pistaRepository.save(new Pista(1, "uno", "m1"));
		for (int i = 0; i < 13; i++) {
			jugadorConPistas("Jugador" + i, List.of(pista), i);
		}
		UUID duodecimo = jugadorRepository.findAll().stream()
				.filter(j -> j.getNombre().equals("Jugador11")).findFirst().orElseThrow().getUuid();

		mockMvc.perform(get("/api/ranking").param("jugador", duodecimo.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.jugadores.length()").value(10))
				.andExpect(jsonPath("$.miPuesto.posicion").value(12))
				.andExpect(jsonPath("$.miPuesto.nombre").value("Jugador11"))
				.andExpect(jsonPath("$.miPuesto.pistas").value(1));
	}

	@Test
	void noRepiteAlJugadorSiYaEstaEnElTop() throws Exception {
		Pista pista = pistaRepository.save(new Pista(1, "uno", "m1"));
		jugadorConPistas("Steve", List.of(pista), 0);
		UUID steve = jugadorRepository.findAll().getFirst().getUuid();

		mockMvc.perform(get("/api/ranking").param("jugador", steve.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.jugadores[0].nombre").value("Steve"))
				.andExpect(jsonPath("$.miPuesto").doesNotExist());
	}

	@Test
	void jugadorSinPistasApareceSinPuesto() throws Exception {
		pistaRepository.save(new Pista(1, "uno", "m1"));
		jugadorConPistas("Nuevo", List.of(), 0);
		UUID nuevo = jugadorRepository.findAll().getFirst().getUuid();

		mockMvc.perform(get("/api/ranking").param("jugador", nuevo.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.jugadores").isEmpty())
				.andExpect(jsonPath("$.miPuesto.nombre").value("Nuevo"))
				.andExpect(jsonPath("$.miPuesto.posicion").doesNotExist())
				.andExpect(jsonPath("$.miPuesto.pistas").value(0));
	}

	@Test
	void ignoraUnJugadorQueNoExiste() throws Exception {
		mockMvc.perform(get("/api/ranking").param("jugador", UUID.randomUUID().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.miPuesto").doesNotExist());
	}

	@Test
	void rankingVacioSinJugadores() throws Exception {
		mockMvc.perform(get("/api/ranking"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalPistas").value(0))
				.andExpect(jsonPath("$.jugadores").isEmpty());
	}

	private void jugadorConPistas(String nombre, List<Pista> pistas, int minutosUltima) {
		Jugador jugador = jugadorRepository.save(new Jugador(UUID.randomUUID(), nombre, INICIO));
		for (int i = 0; i < pistas.size(); i++) {
			// La última pista se desbloquea en el minuto indicado; las anteriores, antes
			int minuto = minutosUltima - (pistas.size() - 1 - i);
			descubrimientoRepository.save(new Descubrimiento(jugador, pistas.get(i), INICIO.plusSeconds(minuto * 60L)));
		}
	}
}
