package com.busqueda.backend.repositorio;

import java.util.List;

import org.springframework.data.domain.Pageable;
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

	/**
	 * Jugadores con más pistas desbloqueadas. A igual cantidad, va primero quien
	 * llegó antes a su última pista.
	 */
	@Query("""
			select new com.busqueda.backend.repositorio.FilaRanking(
				j.uuid, j.nombre, count(d), max(d.descubiertoEn))
			from Descubrimiento d
			join d.jugador j
			group by j.id, j.uuid, j.nombre
			order by count(d) desc, max(d.descubiertoEn) asc
			""")
	List<FilaRanking> findRanking(Pageable pagina);
}
