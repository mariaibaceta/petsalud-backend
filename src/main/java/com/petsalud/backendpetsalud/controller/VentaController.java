package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.VentaDtos.VentaResponse;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.Paginacion;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.VentaEnsamblador;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.service.VentaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Registro de ventas y su detalle. */
@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Ventas")
public class VentaController {

    private final VentaService ventaService;
    private final VentaEnsamblador ensamblador;
    private final PagedResourcesAssembler<Venta> paginador;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public VentaController(VentaService ventaService, VentaEnsamblador ensamblador, PagedResourcesAssembler<Venta> paginador) {
        this.ventaService = ventaService;
        this.ensamblador = ensamblador;
        this.paginador = paginador;
    }

    /** Un CLIENTE solo puede comprar a su nombre (usuarioId = su propio id). */
    @Operation(operationId = "realizarVenta", summary = "Registrar una venta",
            description = "Recibe la lista de identificadores de productos; un identificador repetido cuenta como una "
                    + "unidad más. Valida el stock de todas las líneas antes de descontar y guarda el precio "
                    + "vigente. Un CLIENTE solo compra a su nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<EntityModel<VentaResponse>> realizarVenta(
            @Parameter(description = "Cliente que compra", example = "4") @RequestParam Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Identificadores de los productos (máximo 50). El ejemplo compra 1 unidad del producto 1 y 2 del producto 2",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject("[1, 2, 2]")))
            @RequestBody @NotEmpty @Size(max = 50) List<@NotNull @Positive Long> productosIds) {
        return Respuestas.creado(ensamblador.toModel(ventaService.realizarVenta(usuarioId, productosIds)));
    }

    /**
     * Devuelve una venta con su detalle.
     *
     * @param id identificador de la venta
     * @return la venta con sus enlaces
     * @throws RecursoNoEncontradoException si la venta no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerVentaPorId", summary = "Consultar una venta",
            description = "Devuelve la venta con su detalle; cada línea enlaza a su producto. Un CLIENTE solo ve sus "
                    + "compras.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioVenta(#id)")
    public ResponseEntity<EntityModel<VentaResponse>> obtenerVentaPorId(
            @Parameter(description = "Identificador de la venta", example = "1") @PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta no encontrada"));
    }

    /**
     * Lista el historial de compras de un cliente.
     *
     * @param usuarioId cliente
     * @return colección HAL de ventas
     */
    @Operation(operationId = "listarVentasPorUsuario", summary = "Listar las ventas de un cliente",
            description = "Historial de compras del usuario. Un CLIENTE solo consulta las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ventas del cliente"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<VentaResponse>>> listarVentasPorUsuario(
            @Parameter(description = "Cliente que compró", example = "4") @PathVariable Long usuarioId) {
        return ResponseEntity.ok(ensamblador.toCollectionModel(ventaService.listarVentasPorUsuario(usuarioId))
                .add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withSelfRel(),
                        linkTo(methodOn(VentaController.class).realizarVenta(usuarioId, null))
                                .withRel(Relaciones.CREAR).withTitle("POST: registrar una venta")));
    }

    /** Reporte comercial de todas las ventas: exclusivo de administración. */
    @Operation(operationId = "listarTodasLasVentas", summary = "Listar todas las ventas",
            description = "Reporte comercial paginado. Solo ADMIN. Se puede ordenar por id, fecha o total.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de ventas"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping
    @PreAuthorize(Permisos.ADMIN)
    public ResponseEntity<PagedModel<EntityModel<VentaResponse>>> listarTodasLasVentas(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pagina) {
        return ResponseEntity.ok(paginador.toModel(
                ventaService.listarTodasLasVentas(Paginacion.validar(pagina, "id", "fecha", "total")), ensamblador));
    }
}
