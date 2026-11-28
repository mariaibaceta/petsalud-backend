package com.petsalud.backendpetsalud.unitarias.mascota;

import com.petsalud.backendpetsalud.dto.MascotaDtos.MascotaRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Validación del perfil de la mascota (DTO de entrada) con Jakarta Bean Validation, sin Spring. */
@DisplayName("Mascota: validación de datos de entrada")
class MascotaValidacionTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    private static Set<String> camposInvalidos(LocalDate nacimiento, String sexo) {
        return validador.validate(new MascotaRequest("Luna", "Perro", "Quiltro", nacimiento, sexo)).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Éxito: perfil válido (hoy como fecha de nacimiento, sexo M o H, sexo omitido)")
    void perfilValido() {
        assertThat(camposInvalidos(LocalDate.now(), "M")).isEmpty();
        assertThat(camposInvalidos(LocalDate.of(2020, 1, 1), "H")).isEmpty();
        assertThat(camposInvalidos(null, null)).as("fecha y sexo son opcionales").isEmpty();
    }

    @Test
    @DisplayName("Error: fecha de nacimiento futura se rechaza (@PastOrPresent)")
    void fechaFutura() {
        assertThat(camposInvalidos(LocalDate.now().plusDays(1), "M")).containsExactly("fechaNacimiento");
    }

    @ParameterizedTest(name = "sexo = \"{0}\"")
    @ValueSource(strings = {"X", "m", "MH", "Macho"})
    @DisplayName("Error: sexo distinto de M o H se rechaza")
    void sexoInvalido(String sexo) {
        assertThat(camposInvalidos(null, sexo)).containsExactly("sexo");
    }

    @Test
    @DisplayName("Límite: sexo vacío (\"\") se rechaza; para omitirlo se envía null")
    void sexoVacio() {
        assertThat(camposInvalidos(null, ""))
                .as("un texto vacío no es un sexo válido")
                .containsExactly("sexo");
    }
}
