package com.petsalud.backendpetsalud.unitarias.expediente;

import com.petsalud.backendpetsalud.dto.ExpedienteDtos.ExpedienteRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Validación del registro clínico (DTO de entrada) con Jakarta Bean Validation, sin Spring. */
@DisplayName("Expediente médico: validación de datos de entrada")
class ExpedienteValidacionTest {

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

    private static Set<String> camposInvalidos(ExpedienteRequest solicitud) {
        return validador.validate(solicitud).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(java.util.stream.Collectors.toSet());
    }

    @ParameterizedTest(name = "descripción = \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Error: descripción vacía o en blanco se rechaza (@NotBlank)")
    void descripcionVacia(String descripcion) {
        assertThat(camposInvalidos(new ExpedienteRequest(descripcion, "Sano", null, null))).containsExactly("descripcion");
    }

    @ParameterizedTest(name = "diagnóstico = \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Error: diagnóstico vacío o en blanco se rechaza (@NotBlank)")
    void diagnosticoVacio(String diagnostico) {
        assertThat(camposInvalidos(new ExpedienteRequest("Control", diagnostico, null, null))).containsExactly("diagnostico");
    }

    @Test
    @DisplayName("Límite: 500 caracteres se aceptan en los cuatro campos")
    void quinientosCaracteres() {
        String texto = "a".repeat(500);
        assertThat(camposInvalidos(new ExpedienteRequest(texto, texto, texto, texto))).isEmpty();
    }

    @Test
    @DisplayName("Límite: 501 caracteres se rechazan en los cuatro campos")
    void quinientosUnCaracteres() {
        String texto = "a".repeat(501);
        assertThat(camposInvalidos(new ExpedienteRequest(texto, texto, texto, texto)))
                .containsExactlyInAnyOrder("descripcion", "diagnostico", "tratamiento", "observaciones");
    }
}
