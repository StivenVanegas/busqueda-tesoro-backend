package com.busqueda.backend.dominio;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Registro de que un jugador desbloqueó una pista. */
@Entity
@Table(name = "descubrimiento")
public class Descubrimiento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "jugador_id")
	private Jugador jugador;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "pista_id")
	private Pista pista;

	@Column(name = "descubierto_en", nullable = false)
	private Instant descubiertoEn;

	protected Descubrimiento() {
	}

	public Descubrimiento(Jugador jugador, Pista pista, Instant descubiertoEn) {
		this.jugador = jugador;
		this.pista = pista;
		this.descubiertoEn = descubiertoEn;
	}

	public Long getId() {
		return id;
	}

	public Jugador getJugador() {
		return jugador;
	}

	public Pista getPista() {
		return pista;
	}

	public Instant getDescubiertoEn() {
		return descubiertoEn;
	}
}
