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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.RecompensaDtos.RecompensaRequest;
import com.petsalud.backendpetsalud.dto.RecompensaDtos.RecompensaResponse;
import com.petsalud.backendpetsalud.dto.RecompensaDtos.SaldoResponse;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.RecompensaEnsamblador;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.SesionActual;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.service.RecompensaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Puntos acumulados y canjeados por los clientes. */
@RestController
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas")
public class RecompensaController {

    private final RecompensaService recompensaService;
    private final RecompensaEnsamblador ensamblador;
    private final SesionActual sesion;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public RecompensaController(RecompensaService recompensaService, RecompensaEnsamblador ensamblador, SesionActual sesion) {
        this.recompensaService = recompensaService;
        this.ensamblador = ensamblador;
        this.sesion = sesion;
    }

    /**
     * Registra una acumulación de puntos para un cliente.
     *
     * @param usuarioId cliente que recibe los puntos
     * @param solicitud puntos y motivo
     * @return 201 con el movimiento creado
     */
    @Operation(operationId = "agregarRecompensa", summary = "Acumular puntos",
            description = "Registra una acumulación de puntos para el cliente. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Puntos acumulados",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping("/usuario/{usuarioId}")
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<EntityModel<RecompensaResponse>> agregarRecompensa(
            @Parameter(description = "Cliente que recibe los puntos", example = "4") @PathVariable Long usuarioId,
            @Valid @RequestBody RecompensaRequest solicitud) {
        return Respuestas.creado(ensamblador.toModel(
                recompensaService.agregarRecompensa(usuarioId, solicitud.aEntidad())));
    }

    /**
     * Registra un canje de puntos. Si supera el saldo, responde 400 y no guarda nada.
     *
     * @param usuarioId cliente que canjea
     * @param solicitud puntos y motivo
     * @return 201 con el canje registrado
     */
    @Operation(operationId = "canjearPuntos", summary = "Canjear puntos",
            description = "Registra un canje y lo descuenta del saldo. Si supera el saldo, responde 400 y no guarda "
                    + "nada. Un CLIENTE solo canjea sus puntos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Puntos canjeados",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PostMapping("/usuario/{usuarioId}/canjes")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<EntityModel<RecompensaResponse>> canjearPuntos(
            @Parameter(description = "Cliente que canjea sus puntos", example = "4") @PathVariable Long usuarioId,
            @Valid @RequestBody RecompensaRequest solicitud) {
        return Respuestas.creado(ensamblador.toModel(recompensaService.canjearPuntos(usuarioId, solicitud.aEntidad())));
    }

    /**
     * Devuelve el saldo de puntos. El enlace {@code canjear} solo aparece si hay saldo, para no ofrecer una acción
     * que fallaría.
     *
     * @param usuarioId cliente dueño de los puntos
     * @return saldo con sus enlaces
     */
    @Operation(operationId = "obtenerSaldo", summary = "Consultar el saldo de puntos",
            description = "Puntos acumulados, canjeados y disponibles. Un CLIENTE solo consulta su saldo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saldo del cliente"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/usuario/{usuarioId}/saldo")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<EntityModel<SaldoResponse>> obtenerSaldo(
            @Parameter(description = "Cliente dueño de los puntos", example = "4") @PathVariable Long usuarioId) {
        SaldoResponse saldo = recompensaService.obtenerSaldo(usuarioId);
        EntityModel<SaldoResponse> modelo = EntityModel.of(saldo,
                linkTo(methodOn(RecompensaController.class).obtenerSaldo(usuarioId)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel(Relaciones.USUARIO),
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                        .withRel(Relaciones.RECOMPENSAS_USUARIO));
        if (saldo.saldo() > 0) {
            modelo.add(linkTo(methodOn(RecompensaController.class).canjearPuntos(usuarioId, null))
                    .withRel(Relaciones.CANJEAR).withTitle("POST: canjear puntos"));
        }
        return ResponseEntity.ok(modelo);
    }

    /**
     * Devuelve un movimiento de puntos (acumulación o canje).
     *
     * @param id identificador del movimiento
     * @return el movimiento con sus enlaces
     * @throws RecursoNoEncontradoException si no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerRecompensaPorId", summary = "Consultar un movimiento de puntos",
            description = "Devuelve una acumulación o un canje. Un CLIENTE solo ve sus movimientos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movimiento encontrado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esPropietarioRecompensa(#id)")
    public ResponseEntity<EntityModel<RecompensaResponse>> obtenerRecompensaPorId(
            @Parameter(description = "Identificador del movimiento", example = "1") @PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Recompensa no encontrada"));
    }

    /**
     * Lista los movimientos de puntos de un cliente.
     *
     * @param usuarioId cliente dueño de los puntos
     * @return colección HAL de movimientos
     */
    @Operation(operationId = "listarRecompensasPorUsuario", summary = "Listar los movimientos de puntos de un cliente",
            description = "Acumulaciones y canjes del usuario. Un CLIENTE solo consulta los suyos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movimientos del cliente"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<RecompensaResponse>>> listarRecompensasPorUsuario(
            @Parameter(description = "Cliente dueño de los puntos", example = "4") @PathVariable Long usuarioId) {
        CollectionModel<EntityModel<RecompensaResponse>> modelo = ensamblador
                .toCollectionModel(recompensaService.listarRecompensasPorUsuario(usuarioId))
                .add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel(),
                        linkTo(methodOn(RecompensaController.class).obtenerSaldo(usuarioId)).withRel(Relaciones.SALDO));
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(RecompensaController.class).agregarRecompensa(usuarioId, null))
                    .withRel(Relaciones.CREAR).withTitle("POST: acumular puntos"));
        }
        return ResponseEntity.ok(modelo);
    }

    /**
     * Elimina un movimiento registrado por error. El saldo se corrige solo, porque se calcula desde los movimientos.
     *
     * @param id identificador del movimiento
     * @return 204 sin cuerpo
     */
    @Operation(operationId = "eliminarRecompensa", summary = "Eliminar un movimiento de puntos",
            description = "Elimina una acumulación o un canje registrado por error; el saldo se recalcula. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Movimiento eliminado, sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    public ResponseEntity<Void> eliminarRecompensa(@Parameter(description = "Identificador del movimiento", example = "1") @PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}
