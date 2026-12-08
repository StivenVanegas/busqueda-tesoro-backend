package com.busqueda.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegistroJugadorRequest(
		@NotBlank(message = "Escribe tu nombre de Minecraft.")
		@Pattern(regexp = "^[A-Za-z0-9_]{3,16}$",
				message = "Un nombre de Minecraft tiene de 3 a 16 caracteres: letras, números o guion bajo.")
		String nombre) {
}
