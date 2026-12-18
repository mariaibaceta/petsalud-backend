package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Records de entrada y salida de las mascotas. La entrada se valida con Bean Validation y la salida no expone la entidad JPA.
 */
public final class MascotaDtos {

    private MascotaDtos() {
    }

    /**
     * Datos de una mascota. El propietario no viene en el cuerpo: se toma de la ruta y lo controla
     * {@code @PreAuthorize}.
     */
    public record MascotaRequest(
            @Schema(description = "Nombre", example = "Luna")
            @NotBlank @Size(max = 50) @TextoSeguro String nombre,
            @Schema(description = "Especie", example = "Perro")
            @NotBlank @Size(max = 30) @TextoSeguro String especie,
            @Schema(description = "Raza (opcional)", example = "Quiltro")
            @Size(max = 50) @TextoSeguro String raza,
            @Schema(description = "Fecha de nacimiento, no futura (opcional)", example = "2021-03-14")
            @PastOrPresent LocalDate fechaNacimiento,
            // D8: "" no es un sexo válido; el campo es opcional enviándolo como null u omitiéndolo
            @Schema(description = "Sexo: M (macho) o H (hembra) (opcional)", example = "H")
            @Pattern(regexp = "^[MH]$", message = "debe ser M o H") String sexo) {

        /**
         * Crea la entidad sin propietario, que asigna el servicio.
         *
         * @return mascota sin persistir
         */
        public Mascota aEntidad() {
            return Mascota.builder().nombre(nombre).especie(especie).raza(raza)
                    .fechaNacimiento(fechaNacimiento).sexo(sexo).build();
        }
    }

    /** Mascota tal como la expone la API. */
    @Relation(collectionRelation = "mascotas", itemRelation = "mascota")
    public record MascotaResponse(
            @Schema(description = "Identificador de la mascota", example = "1")
            Long id,
            @Schema(description = "Nombre", example = "Luna")
            String nombre,
            @Schema(description = "Especie", example = "Perro")
            String especie,
            @Schema(description = "Raza", example = "Quiltro")
            String raza,
            @Schema(description = "Fecha de nacimiento, no futura", example = "2021-03-14")
            LocalDate fechaNacimiento,
            @Schema(description = "Sexo: M (macho) o H (hembra)", example = "H")
            String sexo,
            @Schema(description = "Usuario dueño de la mascota", example = "3")
            Long propietarioId) {
        /**
         * Convierte la entidad en la respuesta.
         *
         * @param m mascota
         * @return respuesta de la mascota
         */
        public static MascotaResponse de(Mascota m) {
            return new MascotaResponse(m.getId(), m.getNombre(), m.getEspecie(), m.getRaza(), m.getFechaNacimiento(),
                    m.getSexo(), m.getPropietario() != null ? m.getPropietario().getId() : null);
        }
    }
}
