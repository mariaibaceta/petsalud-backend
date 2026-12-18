package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Records de entrada y salida de los expedientes médicos. La entrada se valida con Bean Validation y la salida no expone la entidad JPA.
 */
public final class ExpedienteDtos {

    private ExpedienteDtos() {
    }

    /** Datos clínicos de un registro. La mascota, el veterinario y la fecha no vienen aquí: los fija el servidor. */
    public record ExpedienteRequest(
            @Schema(description = "Descripción de la atención", example = "Vacunación anual")
            @NotBlank @Size(max = 500) @TextoSeguro String descripcion,
            @Schema(description = "Diagnóstico", example = "Sano")
            @NotBlank @Size(max = 500) @TextoSeguro String diagnostico,
            @Schema(description = "Tratamiento indicado (opcional)", example = "Vacuna óctuple")
            @Size(max = 500) @TextoSeguro String tratamiento,
            @Schema(description = "Observaciones adicionales (opcional)", example = "Repetir el control en un año")
            @Size(max = 500) @TextoSeguro String observaciones) {

        /**
         * Crea la entidad sin mascota, veterinario ni fecha, que asigna el servicio.
         *
         * @return expediente sin persistir
         */
        public ExpedienteMedico aEntidad() {
            return ExpedienteMedico.builder().descripcion(descripcion).diagnostico(diagnostico)
                    .tratamiento(tratamiento).observaciones(observaciones).build();
        }
    }

    /** Expediente médico tal como lo expone la API. */
    @Relation(collectionRelation = "expedientes", itemRelation = "expediente")
    public record ExpedienteResponse(
            @Schema(description = "Identificador del expediente", example = "1")
            Long id,
            @Schema(description = "Fecha del registro, asignada por el servidor", example = "2026-11-14T09:30:00")
            LocalDateTime fecha,
            @Schema(description = "Descripción de la atención", example = "Vacunación anual")
            String descripcion,
            @Schema(description = "Diagnóstico", example = "Sano")
            String diagnostico,
            @Schema(description = "Tratamiento indicado", example = "Vacuna óctuple")
            String tratamiento,
            @Schema(description = "Observaciones adicionales", example = "Repetir el control en un año")
            String observaciones,
            @Schema(description = "Mascota atendida", example = "1")
            Long mascotaId,
            @Schema(description = "Veterinario responsable", example = "2")
            Long veterinarioId) {
        /**
         * Convierte la entidad en la respuesta.
         *
         * @param e expediente
         * @return respuesta del expediente
         */
        public static ExpedienteResponse de(ExpedienteMedico e) {
            return new ExpedienteResponse(e.getId(), e.getFecha(), e.getDescripcion(), e.getDiagnostico(),
                    e.getTratamiento(), e.getObservaciones(), e.getMascota() != null ? e.getMascota().getId() : null,
                    e.getVeterinario() != null ? e.getVeterinario().getId() : null);
        }
    }
}
