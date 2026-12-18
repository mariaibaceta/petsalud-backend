package com.petsalud.backendpetsalud.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.core.Relation;

import com.petsalud.backendpetsalud.entity.DetalleVenta;
import com.petsalud.backendpetsalud.entity.Venta;

import io.swagger.v3.oas.annotations.media.Schema;

/** Records de salida de las ventas. La entrada es una lista de identificadores que se valida en el controlador. */
public final class VentaDtos {

    private VentaDtos() {
    }

    /** Línea de una venta con su precio histórico. */
    @Schema(description = "Línea de una venta, con el precio vigente al momento de la compra")
    public record DetalleVentaResponse(
            @Schema(description = "Producto vendido", example = "1")
            Long productoId,
            @Schema(description = "Nombre del producto", example = "Alimento Premium Adulto 15 kg")
            String nombre,
            @Schema(description = "Unidades vendidas", example = "2")
            Integer cantidad,
            @Schema(description = "Precio unitario al momento de la compra", example = "45990")
            BigDecimal precioUnitario,
            @Schema(description = "Cantidad por precio unitario", example = "91980")
            BigDecimal subtotal) {

        /**
         * Convierte una línea de la venta.
         *
         * @param d línea de la venta
         * @return respuesta de la línea
         */
        public static DetalleVentaResponse de(DetalleVenta d) {
            return new DetalleVentaResponse(d.getProducto().getId(), d.getProducto().getNombre(), d.getCantidad(),
                    d.getPrecioUnitario(), d.getSubtotal());
        }
    }

    /**
     * Venta tal como la expone la API. El detalle es una lista de {@link EntityModel} para que cada línea lleve el
     * enlace a su producto.
     */
    @Relation(collectionRelation = "ventas", itemRelation = "venta")
    public record VentaResponse(
            @Schema(description = "Identificador de la venta", example = "1")
            Long id,
            @Schema(description = "Fecha de la venta", example = "2026-12-12T18:00:00")
            LocalDateTime fecha,
            @Schema(description = "Suma de los subtotales", example = "91980")
            BigDecimal total,
            @Schema(description = "Cliente que compró", example = "4")
            Long usuarioId,
            @Schema(description = "Una línea por producto, cada una con su enlace al producto")
            List<EntityModel<DetalleVentaResponse>> detalle) {

        /**
         * Arma la respuesta con el detalle ya ensamblado por {@code VentaEnsamblador}.
         *
         * @param v venta
         * @param detalle líneas con sus enlaces
         * @return respuesta de la venta
         */
        public static VentaResponse de(Venta v, List<EntityModel<DetalleVentaResponse>> detalle) {
            return new VentaResponse(v.getId(), v.getFecha(), v.getTotal(),
                    v.getUsuario() != null ? v.getUsuario().getId() : null, detalle);
        }
    }
}
