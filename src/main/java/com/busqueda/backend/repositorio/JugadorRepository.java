package com.busqueda.backend.repositorio;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.busqueda.backend.dominio.Jugador;

import jakarta.persistence.LockModeType;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {

	Optional<Jugador> findByUuid(UUID uuid);

	/**
	 * Busca al jugador bloqueando su fila hasta el final de la transacción: así,
	 * varios intentos enviados a la vez se procesan uno tras otro y no pueden
	 * saltarse el límite de errores.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select j from Jugador j where j.uuid = :uuid")
	Optional<Jugador> findParaActualizar(UUID uuid);

	/** Jugadores con una penalización activa; primero los que se liberan antes. */
	@Query("select j from Jugador j where j.penalizadoHasta > :ahora order by j.penalizadoHasta asc")
	List<Jugador> findPenalizados(Instant ahora);

	/** Jugadores con errores que todavía no llegan a la penalización. */
	@Query("""
			select j from Jugador j
			where j.errores > 0 and j.penalizadoHasta is null
			order by j.errores desc, j.nombre asc
			""")
	List<Jugador> findConErrores();
}
