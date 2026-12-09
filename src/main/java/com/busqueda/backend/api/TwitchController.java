package com.busqueda.backend.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.busqueda.backend.servicio.EstadoTwitchService;
import com.busqueda.backend.servicio.EstadoTwitchService.EstadoTwitch;

/** Estado del canal de Twitch del evento: en vivo u offline. */
@RestController
@RequestMapping("/api/twitch")
public class TwitchController {

	private final EstadoTwitchService estadoTwitchService;

	public TwitchController(EstadoTwitchService estadoTwitchService) {
		this.estadoTwitchService = estadoTwitchService;
	}

	@GetMapping("/estado")
	public EstadoTwitch estado() {
		return estadoTwitchService.estado();
	}
}
