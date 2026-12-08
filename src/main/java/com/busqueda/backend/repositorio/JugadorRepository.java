package com.busqueda.backend.repositorio;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.busqueda.backend.dominio.Jugador;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {

	Optional<Jugador> findByUuid(UUID uuid);
}
