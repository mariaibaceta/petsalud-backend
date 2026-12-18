package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a las notificaciones. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    /** Notificaciones de un usuario. */
    List<Notificacion> findByUsuarioId(Long usuarioId);

    /**
     * Indica si la notificación es del usuario; la usa {@code @authz} para verificar propiedad en una sola consulta.
     */
    boolean existsByIdAndUsuarioId(Long id, Long usuarioId);

    /** Notificaciones no leídas de un usuario. */
    List<Notificacion> findByLeidaFalseAndUsuarioId(Long usuarioId);
}
