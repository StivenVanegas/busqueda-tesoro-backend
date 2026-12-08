package com.busqueda.backend.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.busqueda.backend.api.dto.PalabraClaveRequest;
import com.busqueda.backend.api.dto.ProgresoResponse;
import com.busqueda.backend.api.dto.RegistroJugadorRequest;
import com.busqueda.backend.api.dto.ResultadoClaveResponse;
import com.busqueda.backend.dominio.Jugador;
import com.busqueda.backend.servicio.BusquedaService;
import com.busqueda.backend.servicio.JugadorService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/jugadores")
public class JugadorController {

	private final JugadorService jugadorService;
	private final BusquedaService busquedaService;

	public JugadorController(JugadorService jugadorService, BusquedaService busquedaService) {
		this.jugadorService = jugadorService;
		this.busquedaService = busquedaService;
	}

	/** Ingreso: valida el nombre con Mojang y devuelve el progreso del jugador. */
	@PostMapping
	public ProgresoResponse registrar(@Valid @RequestBody RegistroJugadorRequest request) {
		Jugador jugador = jugadorService.registrar(request.nombre());
		return ProgresoResponse.de(busquedaService.progreso(jugador.getUuid()));
	}

	@GetMapping("/{uuid}/progreso")
	public ProgresoResponse progreso(@PathVariable UUID uuid) {
		return ProgresoResponse.de(busquedaService.progreso(uuid));
	}

	@PostMapping("/{uuid}/palabras-clave")
	public ResultadoClaveResponse enviarPalabraClave(@PathVariable UUID uuid,
			@Valid @RequestBody PalabraClaveRequest request) {
		return ResultadoClaveResponse.de(busquedaService.enviarPalabra(uuid, request.palabraClave()));
	}
}
