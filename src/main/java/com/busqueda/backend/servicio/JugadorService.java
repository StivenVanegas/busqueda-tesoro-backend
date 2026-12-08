package com.busqueda.backend.servicio;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.minecraft.MojangClient;
import com.busqueda.backend.minecraft.PerfilMinecraft;
import com.busqueda.backend.repositorio.JugadorRepository;

@Service
public class JugadorService {

	private final MojangClient mojangClient;
	private final JugadorRepository jugadorRepository;
	private final Clock clock;

	public JugadorService(MojangClient mojangClient, JugadorRepository jugadorRepository, Clock clock) {
		this.mojangClient = mojangClient;
		this.jugadorRepository = jugadorRepository;
		this.clock = clock;
	}

	/**
	 * Valida el nombre con Mojang y registra al jugador (o actualiza su nombre si
	 * ya existía y lo cambió en Minecraft).
	 */
	@Transactional
	public Jugador registrar(String nombre) {
		PerfilMinecraft perfil = mojangClient.buscarPerfil(nombre)
				.orElseThrow(() -> new BusquedaException(BusquedaException.Tipo.NOMBRE_NO_EXISTE,
						"No existe ninguna cuenta de Minecraft llamada \"" + nombre + "\"."));

		return jugadorRepository.findByUuid(perfil.uuid())
				.map(jugador -> {
					jugador.actualizarNombre(perfil.nombre());
					return jugador;
				})
				.orElseGet(() -> jugadorRepository.save(
						new Jugador(perfil.uuid(), perfil.nombre(), Instant.now(clock))));
	}

	@Transactional(readOnly = true)
	public Jugador buscar(UUID uuid) {
		return jugadorRepository.findByUuid(uuid)
				.orElseThrow(() -> new BusquedaException(BusquedaException.Tipo.JUGADOR_NO_REGISTRADO,
						"El jugador no está registrado. Vuelve a ingresar tu nombre de Minecraft."));
	}
}
