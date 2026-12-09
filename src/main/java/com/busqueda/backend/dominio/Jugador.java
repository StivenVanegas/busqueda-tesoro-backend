package com.busqueda.backend.dominio;

import java.time.Duration;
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

	/** Errores seguidos desde la última pista desbloqueada o la última penalización. */
	@Column(nullable = false)
	private int errores;

	@Column(name = "penalizado_hasta")
	private Instant penalizadoHasta;

	/** Veces que ha sido penalizado en total. */
	@Column(nullable = false)
	private int penalizaciones;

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

	public boolean penalizadoEn(Instant ahora) {
		return penalizadoHasta != null && penalizadoHasta.isAfter(ahora);
	}

	/** Si la penalización ya venció, el jugador empieza de cero. */
	public void cerrarPenalizacionVencida(Instant ahora) {
		if (penalizadoHasta != null && !penalizadoHasta.isAfter(ahora)) {
			penalizadoHasta = null;
			errores = 0;
		}
	}

	/**
	 * Suma un error y, si llega al máximo, penaliza al jugador.
	 *
	 * @return true si el jugador quedó penalizado con este error
	 */
	public boolean registrarError(Instant ahora, int maxErrores, Duration duracion) {
		errores++;
		if (errores >= maxErrores) {
			penalizadoHasta = ahora.plus(duracion);
			penalizaciones++;
			return true;
		}
		return false;
	}

	/** Al desbloquear una pista los errores vuelven a cero. */
	public void reiniciarErrores() {
		errores = 0;
	}

	/** Errores que cuentan ahora (una penalización vencida ya no cuenta). */
	public int erroresVigentes(Instant ahora) {
		return penalizadoHasta != null && !penalizadoHasta.isAfter(ahora) ? 0 : errores;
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

	public int getErrores() {
		return errores;
	}

	public Instant getPenalizadoHasta() {
		return penalizadoHasta;
	}

	public int getPenalizaciones() {
		return penalizaciones;
	}
}
