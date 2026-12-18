package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.ExpedienteDtos.ExpedienteRequest;
import com.petsalud.backendpetsalud.dto.ExpedienteDtos.ExpedienteResponse;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.ExpedienteMedicoEnsamblador;
import com.petsalud.backendpetsalud.hateoas.Paginacion;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.SesionActual;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Datos clínicos: solo el personal escribe; el CLIENTE únicamente lee los expedientes de sus mascotas. */
@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes médicos")
public class ExpedienteMedicoController {

    private final ExpedienteMedicoService expedienteMedicoService;
    private final ExpedienteMedicoEnsamblador ensamblador;
    private final PagedResourcesAssembler<ExpedienteMedico> paginador;
    private final SesionActual sesion;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public ExpedienteMedicoController(ExpedienteMedicoService expedienteMedicoService, ExpedienteMedicoEnsamblador ensamblador,
            PagedResourcesAssembler<ExpedienteMedico> paginador, SesionActual sesion) {
        this.expedienteMedicoService = expedienteMedicoService;
        this.ensamblador = ensamblador;
        this.paginador = paginador;
        this.sesion = sesion;
    }

    /** El veterinario autenticado registra a su nombre; el ADMIN indica el veterinario responsable. */
    @Operation(operationId = "agregarRegistro", summary = "Registrar un expediente",
            description = "Agrega un registro clínico a la mascota. Un VETERINARIO registra a su propio nombre y puede "
                    + "omitir veterinarioId; un ADMIN debe indicar un usuario con rol VETERINARIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Expediente registrado",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<EntityModel<ExpedienteResponse>> agregarRegistro(
            @Parameter(description = "Mascota atendida", example = "1") @RequestParam Long mascotaId,
            @Parameter(description = "Veterinario responsable (obligatorio para ADMIN)", example = "2")
            @RequestParam(required = false) Long veterinarioId,
            @Valid @RequestBody ExpedienteRequest solicitud,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioDetails actual) {
        return Respuestas.creado(ensamblador.toModel(
                expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, solicitud.aEntidad(), actual.getId())));
    }

    /**
     * Lista todos los expedientes, paginados, para el personal de la clínica.
     *
     * @param pagina número, tamaño y orden; solo se ordena por id o fecha
     * @return página HAL de expedientes
     */
    @Operation(operationId = "listarRegistros", summary = "Listar todos los expedientes",
            description = "Listado paginado de todos los expedientes. Solo VETERINARIO y ADMIN. Se puede ordenar por id "
                    + "o fecha.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de expedientes"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<PagedModel<EntityModel<ExpedienteResponse>>> listarRegistros(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pagina) {
        PagedModel<EntityModel<ExpedienteResponse>> modelo = paginador.toModel(
                expedienteMedicoService.listarRegistros(Paginacion.validar(pagina, "id", "fecha")), ensamblador);
        return ResponseEntity.ok(modelo);
    }

    /**
     * Devuelve un expediente médico. Es información sensible: un CLIENTE solo accede a los de sus mascotas y, si el
     * expediente no es suyo o no existe, recibe 403.
     *
     * @param id identificador del expediente
     * @return el expediente con sus enlaces
     * @throws RecursoNoEncontradoException si el expediente no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerRegistroPorId", summary = "Consultar un expediente",
            description = "Devuelve el expediente con enlaces a la mascota y a su historial. Un CLIENTE solo ve los "
                    + "expedientes de sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expediente encontrado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioExpediente(#id)")
    public ResponseEntity<EntityModel<ExpedienteResponse>> obtenerRegistroPorId(
            @Parameter(description = "Identificador del expediente", example = "1") @PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Registro médico no encontrado"));
    }

    /**
     * Lista el historial clínico de una mascota. Los enlaces para registrar y al listado global solo se ofrecen al
     * personal.
     *
     * @param mascotaId identificador de la mascota
     * @return colección HAL de expedientes
     */
    @Operation(operationId = "listarRegistrosPorMascota", summary = "Listar los expedientes de una mascota",
            description = "Historial clínico de la mascota. Un CLIENTE solo consulta sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expedientes de la mascota"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/mascota/{mascotaId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioMascota(#mascotaId)")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteResponse>>> listarRegistrosPorMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long mascotaId) {
        CollectionModel<EntityModel<ExpedienteResponse>> modelo = ensamblador
                .toCollectionModel(expedienteMedicoService.listarRegistrosPorMascota(mascotaId))
                .add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel());
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).agregarRegistro(mascotaId, null, null, null))
                            .withRel(Relaciones.CREAR).withTitle("POST: registrar un expediente"),
                    linkTo(methodOn(ExpedienteMedicoController.class).listarRegistros(null))
                            .withRel(Relaciones.EXPEDIENTES));
        }
        return ResponseEntity.ok(modelo);
    }

    /**
     * Elimina un expediente de forma definitiva. Solo ADMIN.
     *
     * @param id identificador del expediente
     * @return 204 sin cuerpo
     */
    @Operation(operationId = "eliminarRegistro", summary = "Eliminar un expediente",
            description = "Elimina el registro clínico de forma definitiva. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Expediente eliminado, sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    public ResponseEntity<Void> eliminarRegistro(@Parameter(description = "Identificador del expediente", example = "1") @PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }
}
