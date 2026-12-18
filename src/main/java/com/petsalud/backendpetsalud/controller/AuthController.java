package com.petsalud.backendpetsalud.controller;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import com.petsalud.backendpetsalud.config.RespuestasApi;
import com.petsalud.backendpetsalud.hateoas.Relaciones;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.EntityModel;
import com.petsalud.backendpetsalud.dto.AuthDtos.LoginRequest;
import com.petsalud.backendpetsalud.dto.AuthDtos.LoginResponse;
import com.petsalud.backendpetsalud.exception.CuentaBloqueadaException;
import com.petsalud.backendpetsalud.security.AuditoriaSeguridad;
import com.petsalud.backendpetsalud.security.AuditoriaSeguridad.Evento;
import com.petsalud.backendpetsalud.security.IntentosLoginService;
import com.petsalud.backendpetsalud.security.JwtUtil;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * Inicio de sesión: valida credenciales contra la BD (UsuarioDetailsService + BCrypt) y emite un JWT.
 * Incluye bloqueo temporal por intentos fallidos y registro de cada intento en el log de seguridad.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final IntentosLoginService intentos;
    private final AuditoriaSeguridad auditoria;

    /** Crea el controlador con el gestor de autenticación, el emisor de JWT, el control de intentos y la auditoría. */
    public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil,
                          IntentosLoginService intentos, AuditoriaSeguridad auditoria) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.intentos = intentos;
        this.auditoria = auditoria;
    }

    /**
     * Autentica al usuario y emite su JWT.
     * <p>
     * El bloqueo por intentos se revisa antes de validar la contraseña: así, quien está bloqueado no puede seguir
     * probando claves. Cualquier fallo se convierte en el mismo {@link BadCredentialsException} genérico, para no
     * revelar si el correo existe.
     *
     * @param solicitud correo y contraseña
     * @param request solicitud HTTP, de la que se toma la IP para el bloqueo y la auditoría
     * @return token Bearer con su vigencia y enlaces al perfil y al punto de entrada
     * @throws CuentaBloqueadaException si el correo o la IP están bloqueados (429)
     */
    @Operation(operationId = "login", summary = "Iniciar sesión",
            description = "Endpoint público. Devuelve un JWT y enlaces al perfil y al punto de entrada. 5 intentos "
                    + "fallidos por correo, o 20 por IP, bloquean el acceso 15 minutos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión iniciada"),
            @ApiResponse(responseCode = "400", ref = RespuestasApi.DATOS_INVALIDOS),
            @ApiResponse(responseCode = "401", ref = RespuestasApi.CREDENCIALES_INVALIDAS),
            @ApiResponse(responseCode = "429", ref = RespuestasApi.DEMASIADOS_INTENTOS)
    })
    @PostMapping("/login")
    @SecurityRequirements
    @PreAuthorize("permitAll()")
    public ResponseEntity<EntityModel<LoginResponse>> login(@Valid @RequestBody LoginRequest solicitud,
                                                            HttpServletRequest request) {
        String email = solicitud.email().trim().toLowerCase(Locale.ROOT);
        String ip = AuditoriaSeguridad.ipCliente(request);

        long bloqueo = intentos.segundosBloqueoRestantes(email, ip);
        if (bloqueo > 0) {
            auditoria.registrar(Evento.CUENTA_BLOQUEADA, email, request, "bloqueo activo, " + bloqueo + "s restantes");
            throw new CuentaBloqueadaException(bloqueo);
        }

        Authentication autenticacion;
        try {
            autenticacion = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, solicitud.password()));
        } catch (AuthenticationException e) {
            intentos.registrarFallo(email, ip);
            auditoria.registrar(Evento.LOGIN_FALLIDO, email, request, "credenciales inválidas");
            throw new BadCredentialsException("Credenciales inválidas");
        }

        intentos.registrarExito(email);
        UsuarioDetails usuario = (UsuarioDetails) autenticacion.getPrincipal();
        auditoria.registrar(Evento.LOGIN_EXITOSO, email, request, "rol=" + usuario.getRol());
        String token = jwtUtil.generarToken(usuario);
        LoginResponse respuesta = new LoginResponse(token, "Bearer", jwtUtil.getExpiracionSegundos(),
                usuario.getId(), usuario.getUsername(), usuario.getRol().name());
        return ResponseEntity.ok(EntityModel.of(respuesta,
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuario.getId())).withRel(Relaciones.USUARIO),
                linkTo(methodOn(IndiceController.class).obtenerIndice(null)).withRel(Relaciones.API)));
    }
}
