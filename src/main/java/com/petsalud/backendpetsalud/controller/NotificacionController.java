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
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.NotificacionDtos.NotificacionRequest;
import com.petsalud.backendpetsalud.dto.NotificacionDtos.NotificacionResponse;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.NotificacionEnsamblador;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.SesionActual;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.service.NotificacionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Avisos personalizados para los usuarios. */
@RestController
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;
    private final NotificacionEnsamblador ensamblador;
    private final SesionActual sesion;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public NotificacionController(NotificacionService notificacionService, NotificacionEnsamblador ensamblador, SesionActual sesion) {
        this.notificacionService = notificacionService;
        this.ensamblador = ensamblador;
        this.sesion = sesion;
    }

    /**
     * Envía una notificación al usuario; queda no leída y con la fecha del servidor.
     *
     * @param usuarioId destinatario
     * @param solicitud mensaje y tipo
     * @return 201 con la notificación creada
     */
    @Operation(operationId = "enviarNotificacion", summary = "Enviar una notificación",
            description = "Crea una notificación no leída para el usuario. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notificación enviada",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping("/usuario/{usuarioId}")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<EntityModel<NotificacionResponse>> enviarNotificacion(
            @Parameter(description = "Usuario destinatario", example = "3") @PathVariable Long usuarioId,
            @Valid @RequestBody NotificacionRequest solicitud) {
        return Respuestas.creado(ensamblador.toModel(
                notificacionService.enviarNotificacion(usuarioId, solicitud.aEntidad())));
    }

    /**
     * Devuelve una notificación.
     *
     * @param id identificador de la notificación
     * @return la notificación con sus enlaces
     * @throws RecursoNoEncontradoException si no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerNotificacionPorId", summary = "Consultar una notificación",
            description = "Un CLIENTE solo ve las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación encontrada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioNotificacion(#id)")
    public ResponseEntity<EntityModel<NotificacionResponse>> obtenerNotificacionPorId(
            @Parameter(description = "Identificador de la notificación", example = "1") @PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada"));
    }

    /**
     * Lista las notificaciones de un usuario, leídas y no leídas.
     *
     * @param usuarioId destinatario
     * @return colección HAL de notificaciones
     */
    @Operation(operationId = "listarNotificacionesPorUsuario", summary = "Listar las notificaciones de un usuario",
            description = "Leídas y no leídas. Un CLIENTE solo consulta las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones del usuario"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<NotificacionResponse>>> listarNotificacionesPorUsuario(
            @Parameter(description = "Usuario destinatario", example = "3") @PathVariable Long usuarioId) {
        return coleccion(notificacionService.listarNotificacionesPorUsuario(usuarioId), usuarioId,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withSelfRel());
    }

    /**
     * Lista solo las notificaciones no leídas de un usuario.
     *
     * @param usuarioId destinatario
     * @return colección HAL de notificaciones
     */
    @Operation(operationId = "listarNotificacionesNoLeidas", summary = "Listar las notificaciones no leídas de un usuario",
            description = "Un CLIENTE solo consulta las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones no leídas"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/usuario/{usuarioId}/no-leidas")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<NotificacionResponse>>> listarNotificacionesNoLeidas(
            @Parameter(description = "Usuario destinatario", example = "3") @PathVariable Long usuarioId) {
        return coleccion(notificacionService.listarNotificacionesNoLeidas(usuarioId), usuarioId,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withSelfRel());
    }

    /**
     * Marca una notificación como leída. Un VETERINARIO puede consultarla, pero solo el destinatario o un ADMIN la
     * modifican.
     *
     * @param id identificador de la notificación
     * @return la notificación actualizada
     */
    @Operation(operationId = "marcarComoLeida", summary = "Marcar una notificación como leída",
            description = "Devuelve la notificación actualizada. Puede hacerlo el destinatario o un ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación marcada como leída"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PutMapping("/{id}/leida")
    @PreAuthorize(Permisos.ADMIN + " or @authz.esPropietarioNotificacion(#id)")
    public ResponseEntity<EntityModel<NotificacionResponse>> marcarComoLeida(
            @Parameter(description = "Identificador de la notificación", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(ensamblador.toModel(notificacionService.marcarComoLeida(id)));
    }

    /**
     * Elimina una notificación. Solo el destinatario o un ADMIN.
     *
     * @param id identificador de la notificación
     * @return 204 sin cuerpo
     */
    @Operation(operationId = "eliminarNotificacion", summary = "Eliminar una notificación",
            description = "Puede hacerlo el destinatario o un ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificación eliminada, sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN + " or @authz.esPropietarioNotificacion(#id)")
    public ResponseEntity<Void> eliminarNotificacion(@Parameter(description = "Identificador de la notificación", example = "1") @PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }

    /** Recibe el Link ya construido: methodOn reutiliza su proxy por hilo y una invocación posterior lo pisaría. */
    private ResponseEntity<CollectionModel<EntityModel<NotificacionResponse>>> coleccion(
            List<Notificacion> notificaciones, Long usuarioId, Link self) {
        CollectionModel<EntityModel<NotificacionResponse>> modelo = ensamblador.toCollectionModel(notificaciones)
                .add(self);
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(NotificacionController.class).enviarNotificacion(usuarioId, null))
                    .withRel(Relaciones.CREAR).withTitle("POST: enviar una notificación"));
        }
        return ResponseEntity.ok(modelo);
    }
}
