package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.util.List;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.ProductoDtos.ProductoRequest;
import com.petsalud.backendpetsalud.dto.ProductoDtos.ProductoResponse;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.ProductoEnsamblador;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.SesionActual;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.service.ProductoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Administración de los productos a la venta. */
@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos")
public class ProductoController {

    private final ProductoService productoService;
    private final ProductoEnsamblador ensamblador;
    private final SesionActual sesion;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public ProductoController(ProductoService productoService, ProductoEnsamblador ensamblador, SesionActual sesion) {
        this.productoService = productoService;
        this.ensamblador = ensamblador;
        this.sesion = sesion;
    }

    /**
     * Agrega un producto al catálogo.
     *
     * @param solicitud datos del producto; el nombre debe ser único
     * @return 201 con el producto creado
     */
    @Operation(operationId = "agregarProducto", summary = "Agregar un producto",
            description = "Crea un producto con nombre único. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @PostMapping
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<EntityModel<ProductoResponse>> agregarProducto(@Valid @RequestBody ProductoRequest solicitud) {
        return Respuestas.creado(ensamblador.toModel(productoService.agregarProducto(solicitud.aEntidad())));
    }

    /**
     * Devuelve un producto del catálogo.
     *
     * @param id identificador del producto
     * @return el producto con sus enlaces
     * @throws RecursoNoEncontradoException si el producto no existe
     */
    @Operation(operationId = "obtenerProductoPorId", summary = "Consultar un producto",
            description = "Disponible para cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.AUTENTICADO)
    public ResponseEntity<EntityModel<ProductoResponse>> obtenerProductoPorId(
            @Parameter(description = "Identificador del producto", example = "1") @PathVariable Long id) {
        return productoService.obtenerProductoPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
    }

    /**
     * Reemplaza los datos de un producto. Las ventas anteriores conservan su precio histórico.
     *
     * @param id identificador del producto
     * @param solicitud nuevos datos
     * @return el producto actualizado
     */
    @Operation(operationId = "actualizarProducto", summary = "Actualizar un producto",
            description = "Reemplaza los datos del producto. Un cambio de precio no altera las ventas anteriores. Solo "
                    + "VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PutMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<EntityModel<ProductoResponse>> actualizarProducto(
            @Parameter(description = "Identificador del producto", example = "1") @PathVariable Long id,
            @Valid @RequestBody ProductoRequest solicitud) {
        return ResponseEntity.ok(ensamblador.toModel(productoService.actualizarProducto(id, solicitud.aEntidad())));
    }

    /**
     * Elimina un producto. Si tiene ventas, la base de datos rechaza el borrado y la respuesta es 409.
     *
     * @param id identificador del producto
     * @return 204 sin cuerpo
     */
    @Operation(operationId = "eliminarProducto", summary = "Eliminar un producto",
            description = "Solo si no tiene ventas; si las tiene, responde 409. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado, sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO),
            @ApiResponse(responseCode = "409", ref = RespuestasApi.CONFLICTO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    public ResponseEntity<Void> eliminarProducto(@Parameter(description = "Identificador del producto", example = "3") @PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista el catálogo completo.
     *
     * @return colección HAL de productos
     */
    @Operation(operationId = "listarProductos", summary = "Listar los productos",
            description = "Catálogo completo, para cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Catálogo de productos"),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO)
    })
    @GetMapping
    @PreAuthorize(Permisos.AUTENTICADO)
    public ResponseEntity<CollectionModel<EntityModel<ProductoResponse>>> listarProductos() {
        return coleccion(productoService.listarProductos(), linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel());
    }

    /** El valor se usa en una consulta derivada de Spring Data (parametrizada): no es concatenado en SQL. */
    @Operation(operationId = "listarProductosPorCategoria", summary = "Listar los productos de una categoría",
            description = "Coincidencia exacta con el nombre de la categoría, para cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos de la categoría"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO)
    })
    @GetMapping("/categoria")
    @PreAuthorize(Permisos.AUTENTICADO)
    public ResponseEntity<CollectionModel<EntityModel<ProductoResponse>>> listarProductosPorCategoria(
            @Parameter(description = "Nombre de la categoría", example = "Juguetes") @RequestParam @NotBlank @Size(max = 50) String categoria) {
        return coleccion(productoService.listarProductosPorCategoria(categoria),
                linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel());
    }

    /**
     * Lista los productos con menos unidades que la cantidad indicada (el límite no se incluye).
     *
     * @param cantidad límite de unidades, entre 0 y 100000
     * @return colección HAL de productos
     */
    @Operation(operationId = "listarProductosConStockBajo", summary = "Listar los productos con stock bajo",
            description = "Productos con menos unidades que la cantidad indicada. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos con stock bajo"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/stock-bajo")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<CollectionModel<EntityModel<ProductoResponse>>> listarProductosConStockBajo(
            @Parameter(description = "Límite de unidades (no incluido)", example = "10") @RequestParam @Min(0) @Max(100000) Integer cantidad) {
        return coleccion(productoService.listarProductosConStockBajo(cantidad),
                linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel());
    }

    /** Recibe el Link ya construido: methodOn reutiliza su proxy por hilo y una invocación posterior lo pisaría. */
    private ResponseEntity<CollectionModel<EntityModel<ProductoResponse>>> coleccion(List<Producto> productos, Link self) {
        CollectionModel<EntityModel<ProductoResponse>> modelo = ensamblador.toCollectionModel(productos)
                .add(self);
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(ProductoController.class).agregarProducto(null)).withRel(Relaciones.CREAR)
                            .withTitle("POST: agregar un producto"),
                    linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(10))
                            .withRel(Relaciones.STOCK_BAJO));
        }
        return ResponseEntity.ok(modelo);
    }
}
