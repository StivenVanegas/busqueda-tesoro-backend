package com.busqueda.backend.dominio;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Una palabra que un jugador envió, con su resultado y de dónde vino, para
 * revisar intentos y detectar a quien adivina con varios nombres.
 */
@Entity
@Table(name = "intento")
public class Intento {

	public enum Resultado {
		/** Desbloqueó la siguiente pista */
		CORRECTA,
		/** Repitió una palabra que ya había resuelto */
		REPETIDA,
		/** Palabra errada */
		INCORRECTA,
		/** Palabra errada que provocó la penalización */
		PENALIZADO,
		/** Enviada mientras estaba penalizado: no se revisó */
		BLOQUEADO,
		/** Enviada después de completar la búsqueda */
		COMPLETADA
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "jugador_id")
	private Jugador jugador;

	@Column(name = "nombre_jugador", nullable = false, length = 16)
	private String nombreJugador;

	@Column(nullable = false, length = 100)
	private String palabra;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Resultado resultado;

	@Column(name = "pista_orden")
	private Integer pistaOrden;

	private UUID dispositivo;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "jugador_anterior_id")
	private Jugador jugadorAnterior;

	@Column(name = "nombre_anterior", length = 16)
	private String nombreAnterior;

	@Column(name = "huella_ip", length = 64)
	private String huellaIp;

	@Column(name = "creado_en", nullable = false)
	private Instant creadoEn;

	protected Intento() {
	}

	public Intento(Jugador jugador, String palabra, Resultado resultado, Integer pistaOrden, UUID dispositivo,
			Jugador jugadorAnterior, String huellaIp, Instant creadoEn) {
		this.jugador = jugador;
		this.nombreJugador = jugador.getNombre();
		this.palabra = palabra;
		this.resultado = resultado;
		this.pistaOrden = pistaOrden;
		this.dispositivo = dispositivo;
		this.jugadorAnterior = jugadorAnterior;
		this.nombreAnterior = jugadorAnterior != null ? jugadorAnterior.getNombre() : null;
		this.huellaIp = huellaIp;
		this.creadoEn = creadoEn;
	}

	public Long getId() {
		return id;
	}

	public Jugador getJugador() {
		return jugador;
	}

	public String getNombreJugador() {
		return nombreJugador;
	}

	public String getPalabra() {
		return palabra;
	}

	public Resultado getResultado() {
		return resultado;
	}

	public Integer getPistaOrden() {
		return pistaOrden;
	}

	public UUID getDispositivo() {
		return dispositivo;
	}

	public Jugador getJugadorAnterior() {
		return jugadorAnterior;
	}

	public String getNombreAnterior() {
		return nombreAnterior;
	}

	public String getHuellaIp() {
		return huellaIp;
	}

	public Instant getCreadoEn() {
		return creadoEn;
	}
}
