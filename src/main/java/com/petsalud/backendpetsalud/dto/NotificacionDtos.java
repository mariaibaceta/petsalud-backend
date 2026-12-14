package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class NotificacionDtos {

    private NotificacionDtos() {
    }

    public record NotificacionRequest(
            @Schema(description = "Texto de la notificación", example = "Recuerde la cita de control de Luna")
            @NotBlank @Size(max = 300) @TextoSeguro String mensaje,
            @Schema(description = "Promoción, Recordatorio, Evento o Adopción", example = "Recordatorio")
            @NotBlank @Pattern(regexp = "^(Promoción|Recordatorio|Evento|Adopción)$",
                    message = "debe ser Promoción, Recordatorio, Evento o Adopción") String tipo) {

        public Notificacion aEntidad() {
            return Notificacion.builder().mensaje(mensaje).tipo(tipo).build();
        }
    }

    @Relation(collectionRelation = "notificaciones", itemRelation = "notificacion")
    public record NotificacionResponse(
            @Schema(description = "Identificador de la notificación", example = "1")
            Long id,
            @Schema(description = "Texto de la notificación", example = "Recuerde la cita de control de Luna")
            String mensaje,
            @Schema(description = "Promoción, Recordatorio, Evento o Adopción", example = "Recordatorio")
            String tipo,
            @Schema(description = "Fecha de envío", example = "2026-12-14T09:00:00")
            LocalDateTime fecha,
            @Schema(description = "Indica si el usuario ya la leyó", example = "false")
            Boolean leida,
            @Schema(description = "Usuario destinatario", example = "3")
            Long usuarioId) {
        public static NotificacionResponse de(Notificacion n) {
            return new NotificacionResponse(n.getId(), n.getMensaje(), n.getTipo(), n.getFecha(), n.getLeida(),
                    n.getUsuario() != null ? n.getUsuario().getId() : null);
        }
    }
}
