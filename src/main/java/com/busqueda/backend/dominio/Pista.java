package com.busqueda.backend.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Una pista de la búsqueda. Se desbloquea escribiendo su palabra clave, y solo
 * después de haber desbloqueado la pista anterior (según {@link #orden}).
 */
@Entity
@Table(name = "pista")
public class Pista {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private int orden;

	@Column(name = "palabra_clave", nullable = false, length = 100)
	private String palabraClave;

	@Column(nullable = false, length = 4000)
	private String mensaje;

	protected Pista() {
	}

	public Pista(int orden, String palabraClave, String mensaje) {
		this.orden = orden;
		this.palabraClave = palabraClave;
		this.mensaje = mensaje;
	}

	public Long getId() {
		return id;
	}

	public int getOrden() {
		return orden;
	}

	public String getPalabraClave() {
		return palabraClave;
	}

	public String getMensaje() {
		return mensaje;
	}
}
