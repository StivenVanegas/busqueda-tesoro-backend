package com.busqueda.backend.servicio;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.busqueda.backend.config.AppProperties;

/**
 * Convierte una IP en una huella (HMAC-SHA256 con un secreto). Dos intentos
 * desde la misma IP tienen la misma huella, pero la IP no se puede recuperar
 * sin el secreto. Sin secreto configurado no se guarda nada.
 */
@Component
public class HuellaIp {

	private static final Logger log = LoggerFactory.getLogger(HuellaIp.class);
	private static final String ALGORITMO = "HmacSHA256";
	/** 16 bytes de la huella: de sobra para comparar y no ocupa tanto. */
	private static final int BYTES_HUELLA = 16;

	private final SecretKeySpec clave;

	public HuellaIp(AppProperties properties) {
		String secreto = properties.seguimiento() != null ? properties.seguimiento().secreto() : null;
		if (secreto == null || secreto.isBlank()) {
			log.warn("APP_SEGUIMIENTO_SECRETO no está configurado: los intentos se guardan sin huella de IP");
			this.clave = null;
		}
		else {
			this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), ALGORITMO);
		}
	}

	/** @return la huella en hexadecimal, o null si no hay IP o no hay secreto */
	public String de(String ip) {
		if (clave == null || ip == null || ip.isBlank()) {
			return null;
		}
		try {
			Mac mac = Mac.getInstance(ALGORITMO);
			mac.init(clave);
			byte[] huella = mac.doFinal(ip.strip().getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(huella, 0, BYTES_HUELLA);
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("No se pudo calcular la huella de la IP", ex);
		}
	}
}
