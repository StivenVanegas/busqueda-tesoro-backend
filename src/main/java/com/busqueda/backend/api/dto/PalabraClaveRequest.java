package com.busqueda.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PalabraClaveRequest(
		@NotBlank(message = "Escribe una palabra clave.")
		@Size(max = 100, message = "La palabra clave es demasiado larga.")
		String palabraClave) {
}
