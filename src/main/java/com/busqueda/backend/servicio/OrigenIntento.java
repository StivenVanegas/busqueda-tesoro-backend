package com.busqueda.backend.servicio;

import java.util.UUID;

/**
 * De dónde viene un intento. Todo lo envía el navegador, así que sirve para
 * hacer seguimiento, no como prueba: se puede borrar o falsificar.
 *
 * @param dispositivo     ID aleatorio guardado en el navegador (o null)
 * @param jugadorAnterior UUID del jugador que usó ese navegador antes (o null)
 * @param ip              dirección IP de la petición (o null); nunca se guarda tal cual
 */
public record OrigenIntento(UUID dispositivo, UUID jugadorAnterior, String ip) {

	public static final OrigenIntento DESCONOCIDO = new OrigenIntento(null, null, null);
}
