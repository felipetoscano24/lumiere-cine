package com.uade.tpo.demo.repository;

import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.Modifying;

import org.springframework.data.jpa.repository.Query;

import com.uade.tpo.demo.entity.Funcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface FuncionRepository extends JpaRepository<Funcion, Long> {

    // Funciones de un dia: [desde, hasta) para no depender de la hora 23:59:59.
    List<Funcion> findByHorarioGreaterThanEqualAndHorarioLessThanOrderByHorarioAsc(LocalDateTime desde,
            LocalDateTime hasta);

    // Para no borrar una pelicula que todavia tiene funciones (la FK lo impediria con un 500).
    boolean existsByPeliculaId(Long peliculaId);

    boolean existsBySalaIdAndHorarioGreaterThanEqualAndHorarioLessThan(Long salaId, LocalDateTime desde,
            LocalDateTime hasta);

    // Funciones viejas que nadie compro ni tiene en el carrito: no hace falta guardarlas.
    @Modifying
    @Query("DELETE FROM Funcion f WHERE f.horario < :limite"
            + " AND NOT EXISTS (SELECT e.id FROM Entrada e WHERE e.funcion.id = f.id)"
            + " AND NOT EXISTS (SELECT c.id FROM Carrito c WHERE c.funcion.id = f.id)")
    int borrarViejasSinEntradas(@Param("limite") LocalDateTime limite);

    // Para validar que la sala no tenga funciones superpuestas.
    List<Funcion> findBySalaId(Long salaId);
}
