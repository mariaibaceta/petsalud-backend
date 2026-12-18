package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Rol;

import io.swagger.v3.oas.annotations.media.Schema;

/** Record de salida del punto de entrada de la API. */
public final class IndiceDtos {

    private IndiceDtos() {
    }

    /**
     * Datos del punto de entrada: nombre de la API y usuario autenticado. Los enlaces se agregan en
     * {@code IndiceController}.
     */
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
