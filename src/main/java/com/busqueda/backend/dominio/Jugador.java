package com.busqueda.backend.dominio;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Jugador de Minecraft validado con la API de Mojang. Se identifica por su UUID,
 * que no cambia aunque el jugador se cambie el nombre.
 */
@Entity
@Table(name = "jugador")
public class Jugador {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private UUID uuid;

	@Column(nullable = false, length = 16)
	private String nombre;

	@Column(name = "registrado_en", nullable = false)
	private Instant registradoEn;

	protected Jugador() {
	}

	public Jugador(UUID uuid, String nombre, Instant registradoEn) {
		this.uuid = uuid;
		this.nombre = nombre;
		this.registradoEn = registradoEn;
	}

	/** Mantiene el nombre al día si el jugador lo cambió en Minecraft. */
	public void actualizarNombre(String nombre) {
		this.nombre = nombre;
	}

	public Long getId() {
		return id;
	}

	public UUID getUuid() {
		return uuid;
	}

	public String getNombre() {
		return nombre;
	}

	public Instant getRegistradoEn() {
		return registradoEn;
	}
}
