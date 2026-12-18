package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a las mascotas. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface MascotaRepository extends JpaRepository<Mascota, Long> {
    /** Mascotas de un usuario. */
    List<Mascota> findByPropietarioId(Long propietarioId);

    /**
     * Indica si la mascota pertenece al usuario; la usa {@code @authz} para verificar propiedad en una sola consulta.
     */
    boolean existsByIdAndPropietarioId(Long id, Long propietarioId);
}
