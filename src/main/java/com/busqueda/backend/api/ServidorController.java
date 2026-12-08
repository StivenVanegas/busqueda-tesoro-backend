package com.busqueda.backend.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.busqueda.backend.servicio.EstadoServidorService;
import com.busqueda.backend.servicio.EstadoServidorService.EstadoServidor;

/** Estado del servidor de Minecraft del evento (no expone su dirección). */
@RestController
@RequestMapping("/api/servidor")
public class ServidorController {

	private final EstadoServidorService estadoServidorService;

	public ServidorController(EstadoServidorService estadoServidorService) {
		this.estadoServidorService = estadoServidorService;
	}

	@GetMapping("/estado")
	public EstadoServidor estado() {
		return estadoServidorService.estado();
	}
}
