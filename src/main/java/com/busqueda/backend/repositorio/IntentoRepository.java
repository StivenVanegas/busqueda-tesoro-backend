package com.busqueda.backend.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.busqueda.backend.dominio.Intento;
import com.busqueda.backend.dominio.Jugador;

public interface IntentoRepository extends JpaRepository<Intento, Long> {

	List<Intento> findByJugadorOrderByIdAsc(Jugador jugador);
}
