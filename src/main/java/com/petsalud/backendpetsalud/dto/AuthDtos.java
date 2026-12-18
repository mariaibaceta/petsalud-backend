package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTOs del flujo de autenticación. */
public final class AuthDtos {

    private AuthDtos() {
    }

    /** Credenciales del login. El máximo de 72 caracteres de la contraseña es el límite que procesa BCrypt. */
    public record LoginRequest(
            @Schema(description = "Correo del usuario", example = "ana@cliente.cl")
            @NotBlank @Email @Size(max = 120) String email,
            @Schema(description = "Contraseña", example = "MiClave2026")
            @NotBlank @Size(max = 72) String password) {
    }

    /** Respuesta del login: token Bearer, expiración (segundos) y datos mínimos del usuario. */
    public record LoginResponse(
            @Schema(description = "JWT firmado (HS256). Se envía en la cabecera Authorization: Bearer", example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhbmFAY2xpZW50ZS5jbCJ9.firma")
            String token,
            @Schema(description = "Tipo de token", example = "Bearer")
            String tipo,
            @Schema(description = "Vigencia del token en segundos", example = "3600")
            long expiraEnSegundos,
            @Schema(description = "Identificador del usuario autenticado", example = "3")
            Long usuarioId,
            @Schema(description = "Correo del usuario", example = "ana@cliente.cl")
            String email,
            @Schema(description = "Rol del usuario", example = "CLIENTE")
            String rol) {
    }
}
