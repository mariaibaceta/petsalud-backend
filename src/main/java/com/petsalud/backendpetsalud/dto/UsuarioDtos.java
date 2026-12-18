package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.validation.TextoSeguro;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** DTOs de usuario. El registro NO recibe rol ni id (evita escalada de privilegios y asignación masiva). */
public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    /** Datos del registro público. No incluye rol ni id: la cuenta siempre se crea como CLIENTE. */
    public record RegistroRequest(
            @Schema(description = "Correo, único en el sistema", example = "camila@cliente.cl")
            @NotBlank @Email @Size(max = 120) String email,
            @Schema(description = "Contraseña de 8 a 72 caracteres, con al menos una letra y un número", example = "MiClave2026")
            @NotBlank @Size(min = 8, max = 72)
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "debe contener al menos una letra y un número") String password,
            @Schema(description = "Nombre", example = "Ana")
            @NotBlank @Size(max = 60) @TextoSeguro String nombre,
            @Schema(description = "Apellido (opcional)", example = "Pérez")
            @Size(max = 60) @TextoSeguro String apellido,
            @Schema(description = "Teléfono: dígitos, espacios y + (opcional)", example = "+56900000000")
            @Size(max = 20) @Pattern(regexp = "^[+0-9 ]*$", message = "solo dígitos, espacios y +") String telefono,
            @Schema(description = "Dirección (opcional)", example = "Santiago")
            @Size(max = 150) @TextoSeguro String direccion) {
    }

    /** Datos personales que el usuario puede cambiar; el correo, la contraseña y el rol quedan fuera. */
    public record ActualizarUsuarioRequest(
            @Schema(description = "Nombre", example = "Ana")
            @NotBlank @Size(max = 60) @TextoSeguro String nombre,
            @Schema(description = "Apellido (opcional)", example = "Pérez")
            @Size(max = 60) @TextoSeguro String apellido,
            @Schema(description = "Teléfono: dígitos, espacios y + (opcional)", example = "+56900000000")
            @Size(max = 20) @Pattern(regexp = "^[+0-9 ]*$", message = "solo dígitos, espacios y +") String telefono,
            @Schema(description = "Dirección (opcional)", example = "Santiago")
            @Size(max = 150) @TextoSeguro String direccion) {
    }

    /** Nuevo rol que asigna un ADMIN. */
    public record CambioRolRequest(
            @Schema(description = "Nuevo rol del usuario", example = "VETERINARIO")
            @NotNull Rol rol) {
    }

    /** Vista pública del usuario: nunca incluye la contraseña ni sus relaciones. */
    @Relation(collectionRelation = "usuarios", itemRelation = "usuario")
    public record UsuarioResponse(
            @Schema(description = "Identificador del usuario", example = "3")
            Long id,
            @Schema(description = "Correo del usuario", example = "ana@cliente.cl")
            String email,
            @Schema(description = "Nombre", example = "Ana")
            String nombre,
            @Schema(description = "Apellido", example = "Pérez")
            String apellido,
            @Schema(description = "Teléfono: dígitos, espacios y +", example = "+56900000000")
            String telefono,
            @Schema(description = "Dirección", example = "Santiago")
            String direccion,
            @Schema(description = "Rol del usuario", example = "CLIENTE")
            Rol rol) {
        /**
         * Convierte la entidad en su vista pública.
         *
         * @param u usuario
         * @return respuesta sin contraseña ni relaciones
         */
        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getEmail(), u.getNombre(), u.getApellido(), u.getTelefono(),
                    u.getDireccion(), u.getRol());
        }
    }
}
