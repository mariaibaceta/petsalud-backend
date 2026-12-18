package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.dto.UsuarioDtos.ActualizarUsuarioRequest;
import com.petsalud.backendpetsalud.dto.UsuarioDtos.CambioRolRequest;
import com.petsalud.backendpetsalud.dto.UsuarioDtos.RegistroRequest;
import com.petsalud.backendpetsalud.dto.UsuarioDtos.UsuarioResponse;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.Respuestas;
import com.petsalud.backendpetsalud.hateoas.UsuarioEnsamblador;
import com.petsalud.backendpetsalud.security.AuditoriaSeguridad;
import com.petsalud.backendpetsalud.security.AuditoriaSeguridad.Evento;
import com.petsalud.backendpetsalud.security.Permisos;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import com.petsalud.backendpetsalud.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Registro, perfil y administración de usuarios. */
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioEnsamblador ensamblador;
    private final AuditoriaSeguridad auditoria;

    /** Crea el controlador con sus dependencias, inyectadas por Spring. */
    public UsuarioController(UsuarioService usuarioService, UsuarioEnsamblador ensamblador, AuditoriaSeguridad auditoria) {
        this.usuarioService = usuarioService;
        this.ensamblador = ensamblador;
        this.auditoria = auditoria;
    }

    /** Público. El rol se fuerza a CLIENTE y la contraseña se almacena con BCrypt. */
    @Operation(operationId = "registrarUsuario", summary = "Registrar un cliente",
            description = "Endpoint público. La cuenta se crea siempre con rol CLIENTE; el correo debe ser único.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario registrado",
                    headers = @Header(name = "Location", description = "URI del recurso creado",
                            schema = @Schema(type = "string", format = "uri"))),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS)
    })
    @PostMapping("/registro")
    @PreAuthorize("permitAll()")
    @SecurityRequirements
    public ResponseEntity<EntityModel<UsuarioResponse>> registrarUsuario(@Valid @RequestBody RegistroRequest solicitud,
                                                                         HttpServletRequest request) {
        Usuario nuevo = usuarioService.registrarUsuario(solicitud);
        auditoria.registrar(Evento.REGISTRO_USUARIO, nuevo.getEmail(), request, "rol=CLIENTE");
        return Respuestas.creado(ensamblador.toModel(nuevo));
    }

    /**
     * Devuelve el perfil de un usuario, sin la contraseña.
     *
     * @param id identificador del usuario
     * @return el usuario con sus enlaces
     * @throws RecursoNoEncontradoException si el usuario no existe (solo lo ve el personal)
     */
    @Operation(operationId = "obtenerUsuarioPorId", summary = "Consultar un usuario",
            description = "Devuelve el perfil con enlaces a sus mascotas, ventas, recompensas y notificaciones. Un "
                    + "CLIENTE solo ve su perfil.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @GetMapping("/{id}")
    @PreAuthorize(Permisos.PERSONAL + " or @authz.esUsuarioActual(#id)")
    public ResponseEntity<EntityModel<UsuarioResponse>> obtenerUsuarioPorId(
            @Parameter(description = "Identificador del usuario", example = "3") @PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id).map(ensamblador::toModel).map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    /**
     * Actualiza nombre, apellido, teléfono y dirección. El correo, la contraseña y el rol no cambian por esta vía.
     *
     * @param id identificador del usuario
     * @param solicitud nuevos datos personales
     * @return el usuario actualizado
     */
    @Operation(operationId = "actualizarUsuario", summary = "Actualizar los datos personales",
            description = "No modifica el correo, la contraseña ni el rol. Puede hacerlo el propio usuario o un ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PutMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN + " or @authz.esUsuarioActual(#id)")
    public ResponseEntity<EntityModel<UsuarioResponse>> actualizarUsuario(
            @Parameter(description = "Identificador del usuario", example = "3") @PathVariable Long id,
            @Valid @RequestBody ActualizarUsuarioRequest solicitud) {
        return ResponseEntity.ok(ensamblador.toModel(usuarioService.actualizarUsuario(id, solicitud)));
    }

    /** Asignación de roles (CLIENTE, VETERINARIO, ADMIN): exclusiva del administrador. */
    @Operation(operationId = "cambiarRol", summary = "Asignar un rol",
            description = "Cambia el rol del usuario. Solo ADMIN, que no puede modificar el suyo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rol actualizado"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO)
    })
    @PutMapping("/{id}/rol")
    @PreAuthorize(Permisos.ADMIN)
    public ResponseEntity<EntityModel<UsuarioResponse>> cambiarRol(
            @Parameter(description = "Identificador del usuario", example = "4") @PathVariable Long id,
            @Valid @RequestBody CambioRolRequest solicitud,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioDetails actual, HttpServletRequest request) {
        Usuario usuario = usuarioService.cambiarRol(id, solicitud.rol(), actual.getId());
        auditoria.registrar(Evento.CAMBIO_ROL, actual.getUsername(), request,
                "usuarioId=" + id + " nuevoRol=" + solicitud.rol());
        return ResponseEntity.ok(ensamblador.toModel(usuario));
    }

    /**
     * Elimina un usuario y registra el evento en el log de seguridad. Si tiene historial, la base de datos rechaza el
     * borrado (409).
     *
     * @param id identificador del usuario
     * @param actual administrador autenticado, que no puede eliminarse a sí mismo
     * @param request solicitud HTTP, para la auditoría
     * @return 204 sin cuerpo
     */
    @Operation(operationId = "eliminarUsuario", summary = "Eliminar un usuario",
            description = "Solo si no tiene historial: si hay citas, expedientes u otros datos relacionados, responde "
                    + "409. Solo ADMIN, que no puede eliminarse a sí mismo.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado, sin cuerpo", content = @Content),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO),
            @ApiResponse(responseCode = "404", ref = RespuestasApi.NO_ENCONTRADO),
            @ApiResponse(responseCode = "409", ref = RespuestasApi.CONFLICTO)
    })
    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.ADMIN)
    public ResponseEntity<Void> eliminarUsuario(
            @Parameter(description = "Identificador del usuario", example = "4") @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioDetails actual, HttpServletRequest request) {
        usuarioService.eliminarUsuario(id, actual.getId());
        auditoria.registrar(Evento.USUARIO_ELIMINADO, actual.getUsername(), request, "usuarioId=" + id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lista todos los usuarios, sin datos sensibles.
     *
     * @return colección HAL de usuarios
     */
    @Operation(operationId = "listarUsuarios", summary = "Listar los usuarios",
            description = "Todos los usuarios, sin datos sensibles. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuarios registrados"),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.NO_AUTENTICADO),
            @ApiResponse(responseCode = "403", ref = RespuestasApi.ACCESO_DENEGADO)
    })
    @GetMapping
    @PreAuthorize(Permisos.PERSONAL)
    public ResponseEntity<CollectionModel<EntityModel<UsuarioResponse>>> listarUsuarios() {
        return ResponseEntity.ok(ensamblador.toCollectionModel(usuarioService.listarUsuarios())
                .add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withSelfRel()));
    }
}
