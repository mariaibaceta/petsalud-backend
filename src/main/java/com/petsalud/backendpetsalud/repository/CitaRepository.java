package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Acceso a las citas. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface CitaRepository extends JpaRepository<Cita, Long> {
    /** Citas de una mascota, en cualquier estado. */
    List<Cita> findByMascotaId(Long mascotaId);

    /** Indica si la mascota tiene citas; impide eliminarla con historial (D5). */
    boolean existsByMascotaId(Long mascotaId);

    /**
     * Indica si la cita es de una mascota del usuario; la usa {@code @authz} para verificar propiedad en una sola consulta.
     */
    boolean existsByIdAndMascotaPropietarioId(Long id, Long propietarioId);

    /** Agenda de un veterinario. */
    List<Cita> findByVeterinarioId(Long veterinarioId);

    /** Citas dentro de un rango, ambos extremos incluidos; también sirve para detectar choques de horario. */
    List<Cita> findByFechaHoraBetween(LocalDateTime inicio, LocalDateTime fin);
}
