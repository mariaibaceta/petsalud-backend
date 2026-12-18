package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a los expedientes médicos. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface ExpedienteMedicoRepository extends JpaRepository<ExpedienteMedico, Long> {
    /** Historial clínico de una mascota. */
    List<ExpedienteMedico> findByMascotaId(Long mascotaId);

    /** Indica si la mascota tiene expedientes; impide eliminarla con historial (D5). */
    boolean existsByMascotaId(Long mascotaId);

    /**
     * Indica si el expediente es de una mascota del usuario; la usa {@code @authz} para verificar propiedad en una sola consulta.
     */
    boolean existsByIdAndMascotaPropietarioId(Long id, Long propietarioId);
}
