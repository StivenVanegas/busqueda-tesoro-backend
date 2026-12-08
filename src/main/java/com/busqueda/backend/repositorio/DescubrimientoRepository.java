package com.busqueda.backend.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.busqueda.backend.dominio.Descubrimiento;
import com.busqueda.backend.dominio.Jugador;

public interface DescubrimientoRepository extends JpaRepository<Descubrimiento, Long> {

	/** Pistas desbloqueadas por el jugador, en orden de la búsqueda. */
	@Query("""
			select d from Descubrimiento d
			join fetch d.pista p
			where d.jugador = :jugador
			order by p.orden
			""")
	List<Descubrimiento> findProgreso(Jugador jugador);
}
