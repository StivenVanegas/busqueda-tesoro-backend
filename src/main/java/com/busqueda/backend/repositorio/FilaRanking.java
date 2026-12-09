package com.busqueda.backend.repositorio;

import java.time.Instant;
import java.util.UUID;

/** Fila del ranking: un jugador con cuántas pistas lleva y cuándo desbloqueó la última. */
public record FilaRanking(UUID uuid, String nombre, long pistas, Instant ultimaPistaEn) {
}
