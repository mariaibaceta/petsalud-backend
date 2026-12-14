package com.petsalud.backendpetsalud.unitarias.venta;

import com.petsalud.backendpetsalud.controller.VentaController;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.executable.ExecutableValidator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La lista de productos de una venta no es un DTO: sus restricciones están en el parámetro del controlador
 * ({@code @NotEmpty @Size(max = 50) List<@NotNull @Positive Long>}). Se validan con el
 * {@link ExecutableValidator} de Jakarta Validation, sin levantar Spring.
 */
@DisplayName("Venta: validación de la lista de productos")
class VentaValidacionTest {

    private static ValidatorFactory fabrica;
    private static ExecutableValidator validador;
    private static Method realizarVenta;
    private final VentaController controlador = new VentaController(null, null, null);

    @BeforeAll
    static void preparar() throws NoSuchMethodException {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator().forExecutables();
        realizarVenta = VentaController.class.getMethod("realizarVenta", Long.class, List.class);
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    private Set<ConstraintViolation<VentaController>> validar(List<Long> productos) {
        return validador.validateParameters(controlador, realizarVenta, new Object[]{4L, productos});
    }

    private static List<Long> ids(int cantidad) {
        return LongStream.rangeClosed(1, cantidad).boxed().toList();
    }

    @Test
    @DisplayName("Límite: lista vacía se rechaza")
    void listaVacia() {
        assertThat(validar(List.of())).hasSize(1);
    }

    @Test
    @DisplayName("Límite: 50 productos se aceptan y 51 se rechazan")
    void limiteCincuenta() {
        assertThat(validar(ids(50))).as("50 ítems").isEmpty();
        assertThat(validar(ids(51))).as("51 ítems").hasSize(1);
    }

    @Test
    @DisplayName("Error: ids nulos, cero o negativos se rechazan")
    void idsInvalidos() {
        List<Long> conNulo = new ArrayList<>(List.of(1L));
        conNulo.add(null);
        assertThat(validar(conNulo)).as("id nulo").hasSize(1);
        assertThat(validar(List.of(0L))).as("id cero").hasSize(1);
        assertThat(validar(List.of(-5L))).as("id negativo").hasSize(1);
        assertThat(validar(Collections.nCopies(3, 7L))).as("ids repetidos válidos").isEmpty();
    }
}
