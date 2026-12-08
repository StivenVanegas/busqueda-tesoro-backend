package com.busqueda.backend.minecraft;

import java.util.UUID;

/** Cuenta de Minecraft según Mojang: UUID y nombre con mayúsculas correctas. */
public record PerfilMinecraft(UUID uuid, String nombre) {
}
