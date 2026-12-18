package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Recompensa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a los movimientos de puntos. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface RecompensaRepository extends JpaRepository<Recompensa, Long> {
    /** Movimientos de puntos de un usuario; con ellos se calcula el saldo. */
    List<Recompensa> findByUsuarioId(Long usuarioId);

    /** Indica si el movimiento es del usuario; la usa {@code @authz} para verificar propiedad en una sola consulta. */
    boolean existsByIdAndUsuarioId(Long id, Long usuarioId);
}
