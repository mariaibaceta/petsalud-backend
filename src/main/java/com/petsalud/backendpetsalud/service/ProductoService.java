package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;

import java.util.List;
import java.util.Optional;

/** Casos de uso del catálogo: alta con nombre único, actualización, eliminación y consultas de stock. */
public interface ProductoService {
    /**
     * Agrega un producto al catálogo.
     *
     * @param producto datos del producto
     * @return el producto guardado
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si ya existe un producto con ese nombre
     */
    Producto agregarProducto(Producto producto);

    /**
     * Busca un producto.
     *
     * @param id identificador del producto
     * @return el producto, o vacío si no existe
     */
    Optional<Producto> obtenerProductoPorId(Long id);

    /**
     * Reemplaza los datos de un producto.
     *
     * @param id identificador del producto
     * @param producto nuevos datos
     * @return el producto actualizado
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el producto no existe
     */
    Producto actualizarProducto(Long id, Producto producto);

    /**
     * Elimina un producto. Si tiene ventas, la base de datos rechaza el borrado.
     *
     * @param id identificador del producto
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el producto no existe
     */
    void eliminarProducto(Long id);

    /**
     * Lista el catálogo completo.
     *
     * @return todos los productos
     */
    List<Producto> listarProductos();

    /**
     * Lista los productos de una categoría.
     *
     * @param categoria nombre exacto de la categoría
     * @return productos de la categoría
     */
    List<Producto> listarProductosPorCategoria(String categoria);

    /**
     * Lista los productos con stock menor que la cantidad indicada.
     *
     * @param cantidad límite de unidades, no incluido
     * @return productos con stock bajo
     */
    List<Producto> listarProductosConStockBajo(Integer cantidad);
}
