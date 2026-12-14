package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.CLIENTE;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.PRODUCTO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.VENTAS;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.VENTAS_CLIENTE;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.util.List;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.dto.VentaDtos.DetalleVentaResponse;
import com.petsalud.backendpetsalud.dto.VentaDtos.VentaResponse;
import com.petsalud.backendpetsalud.entity.DetalleVenta;
import com.petsalud.backendpetsalud.entity.Venta;

/** Venta con enlaces al cliente y, en cada línea del detalle, al producto vendido. */
@Component
public class VentaEnsamblador implements RepresentationModelAssembler<Venta, EntityModel<VentaResponse>> {

    private final SesionActual sesion;

    public VentaEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    @Override
    public EntityModel<VentaResponse> toModel(Venta venta) {
        Long id = venta.getId();
        EntityModel<VentaResponse> modelo = EntityModel.of(VentaResponse.de(venta, lineas(venta)),
                linkTo(methodOn(VentaController.class).obtenerVentaPorId(id)).withSelfRel());
        if (venta.getUsuario() != null) {
            Long clienteId = venta.getUsuario().getId();
            modelo.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(clienteId)).withRel(CLIENTE),
                    linkTo(methodOn(VentaController.class).listarVentasPorUsuario(clienteId)).withRel(VENTAS_CLIENTE));
        }
        if (sesion.esAdmin()) {
            modelo.add(linkTo(methodOn(VentaController.class).listarTodasLasVentas(null)).withRel(VENTAS));
        }
        return modelo;
    }

    private static List<EntityModel<DetalleVentaResponse>> lineas(Venta venta) {
        List<DetalleVenta> detalles = venta.getDetalles() == null ? List.of() : venta.getDetalles();
        return detalles.stream().map(d -> EntityModel.of(DetalleVentaResponse.de(d),
                linkTo(methodOn(ProductoController.class).obtenerProductoPorId(d.getProducto().getId()))
                        .withRel(PRODUCTO))).toList();
    }
}
