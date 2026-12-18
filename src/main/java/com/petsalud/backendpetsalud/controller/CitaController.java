package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.time.LocalDateTime;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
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
import com.petsalud.backendpetsalud.dto.CitaDtos.CitaRequest;
import com.petsalud.backendpetsalud.dto.CitaDtos.CitaResponse;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.CitaEnsamblador;
import com.petsalud.backendpetsalud.hateoas.Paginacion;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.SesionActual;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.service.CitaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Agendamiento y seguimiento de citas. */
@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas")
public class CitaController {

    private final CitaService citaService;
    private final CitaEnsamblador ensamblador;
    private final PagedResourcesAssembler<Cita> paginador;
    private final SesionActual sesion;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public CitaController(CitaService citaService, CitaEnsamblador ensamblador, PagedResourcesAssembler<Cita> paginador,
            SesionActual sesion) {
        this.citaService = citaService;
        this.ensamblador = ensamblador;
        this.paginador = paginador;
        this.sesion = sesion;
    }

    /** Un CLIENTE solo puede agendar para sus propias mascotas; el veterinario debe tener rol VETERINARIO. */
    @Operation(operationId = "agendarCita", summary = "Agendar una cita",
            description = "Crea una cita en estado Agendada. Un CLIENTE solo agenda para sus mascotas; el personal, "
                    + "para cualquiera. Cada cita dura 30 minutos y no puede superponerse con otra del mismo "
                    + "veterinario.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita agendada",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioMascota(#solicitud.mascotaId())")
    public ResponseEntity<EntityModel<CitaResponse>> agendarCita(@Valid @RequestBody CitaRequest solicitud) {
        return Respuestas.creado(ensamblador.toModel(citaService.agendarCita(solicitud.mascotaId(),
                solicitud.veterinarioId(), solicitud.fechaHora(), solicitud.motivo())));
    }

    /**
     * Lista todas las citas, paginadas, para el personal de la clínica.
     *
     * @param pagina número, tamaño y orden; solo se ordena por id, fechaHora o estado
     * @return página HAL de citas con enlaces de navegación y el enlace para agendar
     */
    @Operation(operationId = "listarCitas", summary = "Listar todas las citas",
            description = "Listado paginado de todas las citas. Solo VETERINARIO y ADMIN. Se puede ordenar por id, "
                    + "fechaHora o estado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de citas"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<PagedModel<EntityModel<CitaResponse>>> listarCitas(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pagina) {
        PagedModel<EntityModel<CitaResponse>> modelo = paginador.toModel(
                citaService.listarCitas(Paginacion.validar(pagina, "id", "fechaHora", "estado")), ensamblador);
        modelo.add(linkTo(methodOn(CitaController.class).agendarCita(null)).withRel(Relaciones.CREAR)
                .withTitle("POST: agendar una cita"));
        return ResponseEntity.ok(modelo);
    }

    /**
     * Devuelve una cita.
     * <p>
     * Para un CLIENTE, una cita ajena y una inexistente responden igual (403), porque {@code @authz} rechaza antes
     * de llegar aquí; así no se revela qué identificadores existen.
     *
     * @param id identificador de la cita
     * @return la cita con sus enlaces
     * @throws RecursoNoEncontradoException si la cita no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerCitaPorId", summary = "Consultar una cita",
            description = "Devuelve la cita con enlaces a su mascota, a los expedientes de la mascota y a las acciones "
                    + "posibles. Un CLIENTE solo ve las citas de sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioCita(#id)")
    public ResponseEntity<EntityModel<CitaResponse>> obtenerCitaPorId(
            @Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id) {
        return citaService.obtenerCitaPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
    }

    /**
     * Cambia el estado de una cita Agendada a Completada o Cancelada. El patrón del parámetro rechaza otros valores
     * con 400 antes de llegar al servicio, que además valida la transición.
     *
     * @param id identificador de la cita
     * @param estado nuevo estado: Completada o Cancelada
     * @return la cita actualizada
     */
    @Operation(operationId = "actualizarEstadoCita", summary = "Cambiar el estado de una cita",
            description = "Pasa una cita Agendada a Completada o Cancelada, que son estados finales. Solo VETERINARIO y "
                    + "ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita actualizada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PutMapping("/{id}/estado")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<EntityModel<CitaResponse>> actualizarEstadoCita(
            @Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id,
            @Parameter(description = "Nuevo estado: Completada o Cancelada", example = "Completada")
            @RequestParam @Pattern(regexp = "^(Completada|Cancelada)$",
                    message = "debe ser Completada o Cancelada") String estado) {
        return ResponseEntity.ok(ensamblador.toModel(citaService.actualizarEstadoCita(id, estado)));
    }

    /** Cancela la cita (estado Cancelada): no la borra, así se conserva el historial. Por eso devuelve el recurso. */
    @Operation(operationId = "cancelarCita", summary = "Cancelar una cita",
            description = "Cambia el estado a Cancelada y devuelve la cita: no la borra, para conservar el historial. "
                    + "Un CLIENTE solo cancela las citas de sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita cancelada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioCita(#id)")
    public ResponseEntity<EntityModel<CitaResponse>> cancelarCita(
            @Parameter(description = "Identificador de la cita", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(ensamblador.toModel(citaService.cancelarCita(id)));
    }

    /**
     * Lista las citas de una mascota, en cualquier estado.
     *
     * @param mascotaId identificador de la mascota
     * @return colección HAL de citas
     */
    @Operation(operationId = "listarCitasPorMascota", summary = "Listar las citas de una mascota",
            description = "Todas las citas de la mascota, en cualquier estado. Un CLIENTE solo consulta sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas de la mascota"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/mascota/{mascotaId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioMascota(#mascotaId)")
    public ResponseEntity<CollectionModel<EntityModel<CitaResponse>>> listarCitasPorMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long mascotaId) {
        return coleccion(citaService.listarCitasPorMascota(mascotaId),
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel());
    }

    /**
     * Lista la agenda de un veterinario.
     *
     * @param veterinarioId identificador del veterinario
     * @return colección HAL de citas
     */
    @Operation(operationId = "listarCitasPorVeterinario", summary = "Listar las citas de un veterinario",
            description = "Agenda del veterinario indicado. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas del veterinario"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/veterinario/{veterinarioId}")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<CollectionModel<EntityModel<CitaResponse>>> listarCitasPorVeterinario(
            @Parameter(description = "Identificador del veterinario", example = "2") @PathVariable Long veterinarioId) {
        return coleccion(citaService.listarCitasPorVeterinario(veterinarioId),
                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel());
    }

    /**
     * Lista las citas cuya fecha y hora está dentro del rango, ambos extremos incluidos.
     *
     * @param inicio inicio del rango (ISO 8601)
     * @param fin fin del rango (ISO 8601)
     * @return colección HAL de citas
     */
    @Operation(operationId = "listarCitasEntreFechas", summary = "Listar las citas entre dos fechas",
            description = "Citas cuya fecha y hora está dentro del rango. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas del rango"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/entre-fechas")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<CollectionModel<EntityModel<CitaResponse>>> listarCitasEntreFechas(
            @Parameter(description = "Inicio del rango (ISO 8601)", example = "2026-01-01T00:00:00")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @Parameter(description = "Fin del rango (ISO 8601)", example = "2030-12-31T23:59:59")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return coleccion(citaService.listarCitasEntreFechas(inicio, fin),
                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel());
    }

    /** Recibe el Link ya construido: methodOn reutiliza su proxy por hilo y una invocación posterior lo pisaría. */
    private ResponseEntity<CollectionModel<EntityModel<CitaResponse>>> coleccion(List<Cita> citas, Link self) {
        CollectionModel<EntityModel<CitaResponse>> modelo = ensamblador.toCollectionModel(citas)
                .add(self, linkTo(methodOn(CitaController.class).agendarCita(null))
                        .withRel(Relaciones.CREAR).withTitle("POST: agendar una cita"));
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(CitaController.class).listarCitas(null)).withRel(Relaciones.CITAS));
        }
        return ResponseEntity.ok(modelo);
    }
}
