package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import com.petsalud.backendpetsalud.entity.Cita;

import java.time.LocalDateTime;

/**
 * Records de entrada y salida de las citas. La entrada se valida con Bean Validation y la salida no expone la entidad JPA.
 */
public final class CitaDtos {

    private CitaDtos() {
    }

    /** Datos para agendar una cita. El estado no se recibe: toda cita nueva queda Agendada. */
    @Schema(description = "Datos para agendar una cita")
    public record CitaRequest(
            @Schema(description = "Mascota que se atenderá. Un CLIENTE solo puede indicar una suya", example = "1")
            @NotNull @Positive Long mascotaId,
            @Schema(description = "Usuario con rol VETERINARIO", example = "2")
            @NotNull @Positive Long veterinarioId,
            @Schema(description = "Fecha y hora futuras (ISO 8601)", example = "2030-01-15T10:00:00")
            @NotNull @Future LocalDateTime fechaHora,
            @Schema(description = "Motivo de la consulta, sin HTML", example = "Control general")
            @NotBlank @Size(max = 300) @TextoSeguro String motivo) {
    }

    /** Cita tal como la expone la API, con los nombres de la mascota y del veterinario para evitar otra consulta. */
    @Relation(collectionRelation = "citas", itemRelation = "cita")
    public record CitaResponse(
            @Schema(description = "Identificador de la cita", example = "1")
            Long id,
            @Schema(description = "Fecha y hora de la cita", example = "2030-01-15T10:00:00")
            LocalDateTime fechaHora,
            @Schema(description = "Estado: Agendada, Completada o Cancelada", example = "Agendada")
            String estado,
            @Schema(description = "Motivo de la consulta", example = "Control general")
            String motivo,
            @Schema(description = "Mascota que se atiende", example = "1")
            Long mascotaId,
            @Schema(description = "Nombre de la mascota", example = "Luna")
            String mascotaNombre,
            @Schema(description = "Veterinario que atiende", example = "2")
            Long veterinarioId,
            @Schema(description = "Nombre del veterinario", example = "Víctor Soto")
            String veterinarioNombre) {
        /**
         * Convierte la entidad en la respuesta; tolera relaciones nulas.
         *
         * @param c cita
         * @return respuesta de la cita
         */
        public static CitaResponse de(Cita c) {
            return new CitaResponse(c.getId(), c.getFechaHora(), c.getEstado(), c.getMotivo(),
                    c.getMascota() != null ? c.getMascota().getId() : null,
                    c.getMascota() != null ? c.getMascota().getNombre() : null,
                    c.getVeterinario() != null ? c.getVeterinario().getId() : null,
                    c.getVeterinario() != null ? c.getVeterinario().getNombre() + " "
                            + (c.getVeterinario().getApellido() == null ? "" : c.getVeterinario().getApellido()).trim() : null);
        }
    }
}
