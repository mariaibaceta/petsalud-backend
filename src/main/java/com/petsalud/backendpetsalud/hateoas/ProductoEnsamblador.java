package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.ACTUALIZAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.CATEGORIA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.ELIMINAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.PRODUCTOS;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.dto.ProductoDtos.ProductoResponse;
import com.petsalud.backendpetsalud.entity.Producto;

/** Producto con enlaces al catálogo y a su categoría. */
@Component
public class ProductoEnsamblador implements RepresentationModelAssembler<Producto, EntityModel<ProductoResponse>> {

    private final SesionActual sesion;

    /** Crea el ensamblador con el acceso a la sesión actual, que decide qué enlaces mostrar. */
    public ProductoEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Convierte el producto en un modelo HAL. Actualizar se ofrece al personal y eliminar, solo al ADMIN.
     *
     * @param producto entidad que se representa
     * @return modelo con los enlaces que corresponden
     */
    @Override
    public EntityModel<ProductoResponse> toModel(Producto producto) {
        Long id = producto.getId();
        EntityModel<ProductoResponse> modelo = EntityModel.of(ProductoResponse.de(producto),
                linkTo(methodOn(ProductoController.class).obtenerProductoPorId(id)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel(PRODUCTOS));
        if (producto.getCategoria() != null) {
            modelo.add(linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(producto.getCategoria()))
                    .withRel(CATEGORIA));
        }
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(ProductoController.class).actualizarProducto(id, null)).withRel(ACTUALIZAR)
                    .withTitle("PUT: actualizar el producto"));
        }
        if (sesion.esAdmin()) {
            modelo.add(linkTo(methodOn(ProductoController.class).eliminarProducto(id)).withRel(ELIMINAR)
                    .withTitle("DELETE: eliminar el producto (solo si no tiene ventas)"));
        }
        return modelo;
    }
}
