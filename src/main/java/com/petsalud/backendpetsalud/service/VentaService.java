package com.petsalud.backendpetsalud.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.petsalud.backendpetsalud.entity.Venta;

import java.util.List;
import java.util.Optional;

/** Casos de uso de las ventas: registro con control de stock y consultas del historial. */
public interface VentaService {
    /**
     * Registra una venta: valida el stock de todas las líneas antes de descontar y guarda el precio vigente de cada
     * producto.
     *
     * @param usuarioId cliente que compra
     * @param productosIds identificadores de los productos; uno repetido suma una unidad
     * @return la venta guardada con su detalle y su total
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario o algún producto no existen
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si falta stock de algún producto (D6)
     */
    Venta realizarVenta(Long usuarioId, List<Long> productosIds);

    /**
     * Busca una venta.
     *
     * @param id identificador de la venta
     * @return la venta, o vacío si no existe
     */
    Optional<Venta> obtenerVentaPorId(Long id);

    /**
     * Lista las compras de un cliente.
     *
     * @param usuarioId cliente
     * @return ventas del cliente
     */
    List<Venta> listarVentasPorUsuario(Long usuarioId);

    /**
     * Lista todas las ventas.
     *
     * @param pagina página y orden solicitados
     * @return página de ventas
     */
    Page<Venta> listarTodasLasVentas(Pageable pagina);
}
