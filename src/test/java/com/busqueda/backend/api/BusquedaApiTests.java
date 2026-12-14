package com.busqueda.backend.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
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

import com.busqueda.backend.dominio.Pista;
import com.busqueda.backend.minecraft.MojangClient;
import com.busqueda.backend.minecraft.PerfilMinecraft;
import com.busqueda.backend.repositorio.DescubrimientoRepository;
import com.busqueda.backend.repositorio.IntentoRepository;
import com.busqueda.backend.repositorio.JugadorRepository;
import com.busqueda.backend.repositorio.PistaRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BusquedaApiTests {

	private static final UUID UUID_STEVE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");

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

	@MockitoBean
	private MojangClient mojangClient;

	@BeforeEach
	void prepararDatos() {
		pistaRepository.save(new Pista(1, "Creeper", "Ve al faro del norte."));
		pistaRepository.save(new Pista(2, "Diamante", "Busca bajo el puente de piedra."));
		pistaRepository.save(new Pista(5, "Cofre", "¡Encontraste el tesoro!"));
		given(mojangClient.buscarPerfil(anyString())).willReturn(Optional.empty());
		given(mojangClient.buscarPerfil("steve")).willReturn(Optional.of(new PerfilMinecraft(UUID_STEVE, "Steve")));
	}

	@AfterEach
	void limpiar() {
		intentoRepository.deleteAll();
		descubrimientoRepository.deleteAll();
		jugadorRepository.deleteAll();
		pistaRepository.deleteAll();
	}

	@Test
	void registraJugadorValidoConNombreOficial() throws Exception {
		registrar("steve")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.uuid").value(UUID_STEVE.toString()))
				.andExpect(jsonPath("$.nombre").value("Steve"))
				.andExpect(jsonPath("$.totalPistas").value(3))
				.andExpect(jsonPath("$.completada").value(false))
				.andExpect(jsonPath("$.pistas").isEmpty());

		// Ingresar de nuevo no duplica al jugador
		registrar("steve").andExpect(status().isOk());
		org.assertj.core.api.Assertions.assertThat(jugadorRepository.count()).isEqualTo(1);
	}

	@Test
	void rechazaNombreQueNoExisteEnMinecraft() throws Exception {
		registrar("NoExisteXyz")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("NOMBRE_NO_EXISTE"));
	}

	@Test
	void rechazaNombreConFormatoInvalido() throws Exception {
		registrar("no vale!")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
	}

	@Test
	void lasPistasSeDesbloqueanEnOrden() throws Exception {
		registrar("steve").andExpect(status().isOk());

		// No puede saltarse la primera pista aunque conozca la segunda palabra
		enviar("diamante")
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.codigo").value("PALABRA_INCORRECTA"));

		// Mayúsculas, tildes y espacios alrededor no importan
		enviar("  CRÉEPER ")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nueva").value(true))
				.andExpect(jsonPath("$.pista.orden").value(1))
				.andExpect(jsonPath("$.pista.mensaje").value("Ve al faro del norte."))
				.andExpect(jsonPath("$.pista.palabraClave").doesNotExist());

		// Repetir una palabra ya resuelta devuelve su mensaje sin avanzar
		enviar("creeper")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nueva").value(false))
				.andExpect(jsonPath("$.progreso.pistas.length()").value(1));

		enviar("DIAMANTE").andExpect(status().isOk());

		// Los huecos en la numeración (2 -> 5) no bloquean al jugador
		enviar("cófre")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pista.orden").value(5))
				.andExpect(jsonPath("$.progreso.completada").value(true));

		enviar("otracosa")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.codigo").value("BUSQUEDA_COMPLETADA"));

		mockMvc.perform(get("/api/jugadores/{uuid}/progreso", UUID_STEVE))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pistas.length()").value(3))
				.andExpect(jsonPath("$.pistas[0].orden").value(1))
				.andExpect(jsonPath("$.pistas[2].orden").value(5));
	}

	@Test
	void jugadorNoRegistradoNoPuedeEnviarPalabras() throws Exception {
		enviar("creeper")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.codigo").value("JUGADOR_NO_REGISTRADO"));
	}

	private ResultActions registrar(String nombre) throws Exception {
		return mockMvc.perform(post("/api/jugadores")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"" + nombre + "\"}"));
	}

	private ResultActions enviar(String palabra) throws Exception {
		return mockMvc.perform(post("/api/jugadores/{uuid}/palabras-clave", UUID_STEVE)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"palabraClave\":\"" + palabra + "\"}"));
	}
}
