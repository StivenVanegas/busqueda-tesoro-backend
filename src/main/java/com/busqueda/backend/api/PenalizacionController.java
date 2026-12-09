package com.busqueda.backend.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.busqueda.backend.api.dto.PenalizacionesResponse;
import com.busqueda.backend.servicio.PenalizacionService;

@RestController
@RequestMapping("/api/penalizaciones")
public class PenalizacionController {

	private final PenalizacionService penalizacionService;

	public PenalizacionController(PenalizacionService penalizacionService) {
		this.penalizacionService = penalizacionService;
	}

	/** Jugadores penalizados ahora y jugadores con al menos un error. */
	@GetMapping
	public PenalizacionesResponse penalizaciones() {
		return PenalizacionesResponse.de(penalizacionService.penalizaciones());
	}
}
