package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Rol;

import io.swagger.v3.oas.annotations.media.Schema;

public final class IndiceDtos {

    private IndiceDtos() {
    }

    @Schema(description = "Punto de entrada de la API: sus enlaces dependen del rol autenticado")
    public record IndiceResponse(
            @Schema(description = "Nombre de la API", example = "API Clínica PetSalud")
            String nombre,
            @Schema(description = "Usuario autenticado", example = "3")
            Long usuarioId,
            @Schema(description = "Rol del usuario autenticado", example = "CLIENTE")
            Rol rol) {
    }
}
