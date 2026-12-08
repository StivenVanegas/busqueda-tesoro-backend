package com.busqueda.backend.api;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.busqueda.backend.config.AppProperties;

/**
 * Endpoint simple para comprobar que el frontend se comunica con el backend.
 */
@RestController
@RequestMapping("/api/status")
public class StatusController {

	private final AppProperties properties;

	public StatusController(AppProperties properties) {
		this.properties = properties;
	}

	@GetMapping
	public StatusResponse status() {
		return new StatusResponse("ok", Instant.now(), properties.twitch().isConfigured());
	}

	public record StatusResponse(String status, Instant serverTime, boolean twitchConfigured) {
	}
}
