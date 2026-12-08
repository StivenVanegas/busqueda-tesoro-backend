package com.busqueda.backend.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.busqueda.backend.dominio.Pista;

public interface PistaRepository extends JpaRepository<Pista, Long> {

	/** La primera pista posterior al orden dado (tolera huecos en la numeración). */
	Optional<Pista> findFirstByOrdenGreaterThanOrderByOrdenAsc(int orden);
}
