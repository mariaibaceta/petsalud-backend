package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.entity.TipoMovimiento;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Records de entrada y salida de los puntos de fidelización. La entrada se valida con Bean Validation y la salida no expone la entidad JPA.
 */
public final class RecompensaDtos {

    private RecompensaDtos() {
    }

    /**
     * Puntos y motivo de un movimiento. Sirve para acumular y para canjear: el tipo lo decide el endpoint, no el
     * cliente.
     */
    public record RecompensaRequest(
            @Schema(description = "Cantidad de puntos (siempre positiva)", example = "100")
            @NotNull @Positive @Max(100000) Integer puntos,
            @Schema(description = "Motivo del movimiento", example = "Puntos por compra")
            @NotBlank @Size(max = 200) @TextoSeguro String descripcion) {

        /**
         * Crea la entidad sin tipo, usuario ni fecha, que asigna el servicio.
         *
         * @return movimiento sin persistir
         */
        public Recompensa aEntidad() {
            return Recompensa.builder().puntos(puntos).descripcion(descripcion).build();
        }
    }

    /** Movimiento de puntos tal como lo expone la API. */
    @Relation(collectionRelation = "recompensas", itemRelation = "recompensa")
    public record RecompensaResponse(
            @Schema(description = "Identificador del movimiento", example = "1")
            Long id,
            @Schema(description = "ACUMULACION suma al saldo; CANJE lo descuenta", example = "ACUMULACION")
            TipoMovimiento tipo,
            @Schema(description = "Cantidad de puntos (siempre positiva)", example = "100")
            Integer puntos,
            @Schema(description = "Motivo del movimiento", example = "Puntos por compra")
            String descripcion,
            @Schema(description = "Fecha del movimiento", example = "2026-12-12T18:00:00")
            LocalDateTime fecha,
            @Schema(description = "Cliente dueño de los puntos", example = "4")
            Long usuarioId) {
        /**
         * Convierte la entidad en la respuesta. Un movimiento antiguo sin tipo se informa como ACUMULACION.
         *
         * @param r movimiento
         * @return respuesta del movimiento
         */
        public static RecompensaResponse de(Recompensa r) {
            return new RecompensaResponse(r.getId(),
                    r.getTipo() != null ? r.getTipo() : TipoMovimiento.ACUMULACION, r.getPuntos(), r.getDescripcion(), r.getFecha(),
                    r.getUsuario() != null ? r.getUsuario().getId() : null);
        }
    }

    /** Saldo calculado a partir de los movimientos; no se guarda en la base de datos. */
    @Schema(description = "Saldo de puntos de un cliente: acumulados menos canjeados")
    public record SaldoResponse(
            @Schema(description = "Cliente dueño de los puntos", example = "4")
            Long usuarioId,
            @Schema(description = "Suma de las acumulaciones", example = "460")
            int puntosAcumulados,
            @Schema(description = "Suma de los canjes", example = "60")
            int puntosCanjeados,
            @Schema(description = "Puntos disponibles para canjear", example = "400")
            int saldo) {
    }
}
