package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.IndiceDtos.IndiceResponse;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.SesionActual;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.security.UsuarioDetails;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Punto de entrada de la API: a partir de aquí un cliente descubre el resto siguiendo enlaces. */
@RestController
@RequestMapping("/api")
@Tag(name = "Índice")
public class IndiceController {

    private final SesionActual sesion;

    /** Crea el controlador con el acceso a la sesión actual, que decide los enlaces según el rol. */
    public IndiceController(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Devuelve el punto de entrada de la API con los enlaces que el usuario autenticado puede usar.
     * <p>
     * El personal recibe las colecciones globales; un CLIENTE, sus propios datos (mascotas, compras y puntos); solo
     * el ADMIN ve el reporte de ventas.
     *
     * @param actual usuario autenticado, que Spring toma del JWT
     * @return índice HAL según el rol
     */
    @Operation(operationId = "obtenerIndice", summary = "Punto de entrada de la API",
            description = "Enlaces a las colecciones y recursos que el usuario autenticado puede usar. Cambian según el "
                    + "rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enlaces disponibles"),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO)
    })
    @GetMapping
    @PreAuthorize(Permisos.AUTENTICADO)
    public ResponseEntity<EntityModel<IndiceResponse>> obtenerIndice(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioDetails actual) {
        Long id = actual.getId();
        EntityModel<IndiceResponse> modelo = EntityModel.of(
                new IndiceResponse("API Clínica PetSalud", id, actual.getRol()),
                linkTo(methodOn(IndiceController.class).obtenerIndice(null)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(id)).withRel(Relaciones.USUARIO),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel(Relaciones.PRODUCTOS),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(id))
                        .withRel(Relaciones.NOTIFICACIONES_USUARIO));
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel(Relaciones.USUARIOS),
                    linkTo(methodOn(CitaController.class).listarCitas(null)).withRel(Relaciones.CITAS),
                    linkTo(methodOn(ExpedienteMedicoController.class).listarRegistros(null))
                            .withRel(Relaciones.EXPEDIENTES),
                    linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(10))
                            .withRel(Relaciones.STOCK_BAJO));
        } else {
            modelo.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id))
                            .withRel(Relaciones.MASCOTAS_PROPIETARIO),
                    linkTo(methodOn(VentaController.class).listarVentasPorUsuario(id)).withRel(Relaciones.VENTAS_CLIENTE),
                    linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(id))
                            .withRel(Relaciones.RECOMPENSAS_USUARIO),
                    linkTo(methodOn(RecompensaController.class).obtenerSaldo(id)).withRel(Relaciones.SALDO));
        }
        if (sesion.esAdmin()) {
            modelo.add(linkTo(methodOn(VentaController.class).listarTodasLasVentas(null)).withRel(Relaciones.VENTAS));
        }
        return ResponseEntity.ok(modelo);
    }
}
