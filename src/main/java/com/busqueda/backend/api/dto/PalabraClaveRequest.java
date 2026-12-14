package com.busqueda.backend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PalabraClaveRequest(
		@NotBlank(message = "Escribe una palabra clave.")
		@Size(max = 100, message = "La palabra clave es demasiado larga.")
		// Una sola palabra: letras (con tildes y ñ), sin números, espacios ni símbolos
		@Pattern(regexp = "^\\s*[\\p{IsLatin}\\p{M}]+\\s*$", message = "La palabra clave solo puede tener letras.")
		String palabraClave) {
}
