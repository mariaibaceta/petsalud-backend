package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Acceso al catálogo de productos. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    /** Producto con ese nombre exacto; se usa para impedir duplicados. */
    Optional<Producto> findByNombre(String nombre);

    /** Productos de una categoría (coincidencia exacta). */
    List<Producto> findByCategoria(String categoria);

    /** Productos con stock menor que la cantidad indicada. */
    List<Producto> findByStockLessThan(Integer cantidad);
}
