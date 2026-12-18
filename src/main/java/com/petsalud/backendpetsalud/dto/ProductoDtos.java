package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Records de entrada y salida del catálogo. La entrada se valida con Bean Validation y la salida no expone la entidad JPA.
 */
public final class ProductoDtos {

    private ProductoDtos() {
    }

    /** Datos de un producto del catálogo. El precio se expresa en pesos chilenos. */
    public record ProductoRequest(
            @Schema(description = "Nombre del producto", example = "Pelota de caucho")
            @NotBlank @Size(max = 100) @TextoSeguro String nombre,
            @Schema(description = "Descripción (opcional)", example = "Juguete resistente")
            @Size(max = 300) @TextoSeguro String descripcion,
            @Schema(description = "Precio en pesos chilenos", example = "3990")
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal precio,
            @Schema(description = "Unidades disponibles", example = "50")
            @NotNull @PositiveOrZero Integer stock,
            @Schema(description = "Categoría", example = "Juguetes")
            @NotBlank @Size(max = 50) @TextoSeguro String categoria) {

        /**
         * Crea la entidad a partir de los datos validados.
         *
         * @return producto sin persistir
         */
        public Producto aEntidad() {
            return Producto.builder().nombre(nombre).descripcion(descripcion).precio(precio).stock(stock)
                    .categoria(categoria).build();
        }
    }

    /** Producto tal como lo expone la API. */
    @Relation(collectionRelation = "productos", itemRelation = "producto")
    public record ProductoResponse(
            @Schema(description = "Identificador del producto", example = "2")
            Long id,
            @Schema(description = "Nombre del producto", example = "Pelota de caucho")
            String nombre,
            @Schema(description = "Descripción", example = "Juguete resistente")
            String descripcion,
            @Schema(description = "Precio en pesos chilenos", example = "3990")
            BigDecimal precio,
            @Schema(description = "Unidades disponibles", example = "50")
            Integer stock,
            @Schema(description = "Categoría", example = "Juguetes")
            String categoria) {
        /**
         * Convierte la entidad en la respuesta.
         *
         * @param p producto
         * @return respuesta del producto
         */
        public static ProductoResponse de(Producto p) {
            return new ProductoResponse(p.getId(), p.getNombre(), p.getDescripcion(), p.getPrecio(), p.getStock(),
                    p.getCategoria());
        }
    }
}
