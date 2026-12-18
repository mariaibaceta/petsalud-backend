package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Acceso a las ventas. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
    /** Compras de un usuario. */
    List<Venta> findByUsuarioId(Long usuarioId);

    /** Indica si la venta es del usuario; la usa {@code @authz} para verificar propiedad en una sola consulta. */
    boolean existsByIdAndUsuarioId(Long id, Long usuarioId);

    /** Ventas dentro de un rango de fechas, ambos extremos incluidos. */
    List<Venta> findByFechaBetween(LocalDateTime inicio, LocalDateTime fin);
}
