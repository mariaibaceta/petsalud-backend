package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.MascotaDtos.MascotaRequest;
import com.petsalud.backendpetsalud.dto.MascotaDtos.MascotaResponse;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.MascotaEnsamblador;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.service.MascotaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Información de las mascotas de los clientes. */
@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas")
public class MascotaController {

    private final MascotaService mascotaService;
    private final MascotaEnsamblador ensamblador;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public MascotaController(MascotaService mascotaService, MascotaEnsamblador ensamblador) {
        this.mascotaService = mascotaService;
        this.ensamblador = ensamblador;
    }

    /**
     * Registra una mascota para un propietario. Un CLIENTE solo puede indicarse a sí mismo como propietario.
     *
     * @param propietarioId usuario dueño de la mascota
     * @param solicitud datos de la mascota
     * @return 201 con la mascota creada y la cabecera Location
     */
    @Operation(operationId = "registrarMascota", summary = "Registrar una mascota",
            description = "Crea una mascota para el propietario indicado. Un CLIENTE solo registra mascotas propias.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota registrada",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping("/propietario/{propietarioId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#propietarioId)")
    public ResponseEntity<EntityModel<MascotaResponse>> registrarMascota(
            @Parameter(description = "Usuario dueño de la mascota", example = "3") @PathVariable Long propietarioId,
            @Valid @RequestBody MascotaRequest solicitud) {
        return Respuestas.creado(ensamblador.toModel(
                mascotaService.registrarMascota(solicitud.aEntidad(), propietarioId)));
    }

    /**
     * Devuelve una mascota.
     *
     * @param id identificador de la mascota
     * @return la mascota con enlaces a su dueño, sus citas y sus expedientes
     * @throws RecursoNoEncontradoException si la mascota no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerMascotaPorId", summary = "Consultar una mascota",
            description = "Devuelve la mascota con enlaces a su dueño, sus citas y sus expedientes. Un CLIENTE solo ve "
                    + "sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioMascota(#id)")
    public ResponseEntity<EntityModel<MascotaResponse>> obtenerMascotaPorId(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));
    }

    /**
     * Reemplaza los datos de una mascota; el propietario no cambia.
     *
     * @param id identificador de la mascota
     * @param solicitud nuevos datos
     * @return la mascota actualizada
     */
    @Operation(operationId = "actualizarMascota", summary = "Actualizar una mascota",
            description = "Reemplaza los datos de la mascota; el propietario no cambia. Un CLIENTE solo actualiza las "
                    + "suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PutMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioMascota(#id)")
    public ResponseEntity<EntityModel<MascotaResponse>> actualizarMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id,
            @Valid @RequestBody MascotaRequest solicitud) {
        return ResponseEntity.ok(ensamblador.toModel(mascotaService.actualizarMascota(id, solicitud.aEntidad())));
    }

    /**
     * Elimina una mascota sin historial clínico. La regla es ADMIN o el dueño: un VETERINARIO no elimina mascotas.
     *
     * @param id identificador de la mascota
     * @return 204 sin cuerpo
     */
    @Operation(operationId = "eliminarMascota", summary = "Eliminar una mascota",
            description = "Solo si no tiene citas ni expedientes; con historial clínico responde 400. Puede hacerlo un "
                    + "ADMIN o el dueño.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada, sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN + " or @authz.esPropietarioMascota(#id)")
    public ResponseEntity<Void> eliminarMascota(@Parameter(description = "Identificador de la mascota", example = "3") @PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista las mascotas de un propietario.
     *
     * @param propietarioId usuario dueño
     * @return colección HAL de mascotas
     */
    @Operation(operationId = "listarMascotasPorPropietario", summary = "Listar las mascotas de un propietario",
            description = "Mascotas del usuario indicado. Un CLIENTE solo consulta las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascotas del propietario"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/propietario/{propietarioId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#propietarioId)")
    public ResponseEntity<CollectionModel<EntityModel<MascotaResponse>>> listarMascotasPorPropietario(
            @Parameter(description = "Usuario dueño de las mascotas", example = "3") @PathVariable Long propietarioId) {
        return ResponseEntity.ok(ensamblador.toCollectionModel(mascotaService.listarMascotasPorPropietario(propietarioId))
                .add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withSelfRel(),
                        linkTo(methodOn(MascotaController.class).registrarMascota(propietarioId, null))
                                .withRel(Relaciones.CREAR).withTitle("POST: registrar una mascota")));
    }
}
