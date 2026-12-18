package com.petsalud.backendpetsalud.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Formato único de error de la API. Nunca incluye trazas, nombres de clases ni mensajes internos.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorRespuesta(
        @Schema(description = "Momento del error (UTC)", example = "2026-12-14T12:00:00Z")
        Instant timestamp,
        @Schema(description = "Código HTTP", example = "400")
        int status,
        @Schema(description = "Nombre del código HTTP", example = "Bad Request")
        String error,
        @Schema(description = "Explicación del error", example = "Datos de entrada inválidos")
        String mensaje,
        @Schema(description = "Ruta solicitada", example = "/api/citas")
        String ruta,
        @Schema(description = "Un mensaje por cada campo inválido (solo en validaciones)")
        List<String> detalles) {

    /**
     * Crea un error sin detalles de validación.
     *
     * @param status código HTTP
     * @param error nombre del código HTTP
     * @param mensaje explicación para el cliente
     * @param ruta ruta solicitada
     * @return error con la hora actual
     */
    public static ErrorRespuesta de(int status, String error, String mensaje, String ruta) {
        return new ErrorRespuesta(Instant.now(), status, error, mensaje, ruta, List.of());
    }

    /**
     * Crea un error con un mensaje por cada campo inválido.
     *
     * @param status código HTTP
     * @param error nombre del código HTTP
     * @param mensaje explicación para el cliente
     * @param ruta ruta solicitada
     * @param detalles mensajes por campo
     * @return error con la hora actual
     */
    public static ErrorRespuesta de(int status, String error, String mensaje, String ruta, List<String> detalles) {
        return new ErrorRespuesta(Instant.now(), status, error, mensaje, ruta, detalles);
    }
}
