package com.petsalud.backendpetsalud.documentacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Revisa por reflexión, sin Spring, que el 100 % de los endpoints esté documentado. Falla si se agrega uno sin anotar. */
@DisplayName("Documentación completa de los controladores")
class DocumentacionCompletaTest {

    static Stream<Method> endpoints() throws ClassNotFoundException {
        var buscador = new ClassPathScanningCandidateComponentProvider(false);
        buscador.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        List<Method> metodos = new java.util.ArrayList<>();
        for (BeanDefinition definicion : buscador.findCandidateComponents("com.petsalud.backendpetsalud.controller")) {
            for (Method metodo : Class.forName(definicion.getBeanClassName()).getDeclaredMethods()) {
                if (AnnotatedElementUtils.hasAnnotation(metodo, RequestMapping.class)) {
                    metodos.add(metodo);
                }
            }
        }
        return metodos.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endpoints")
    @DisplayName("Cada endpoint tiene @Operation, @ApiResponses, tag y parámetros descritos")
    void documentado(Method metodo) {
        Operation operacion = metodo.getAnnotation(Operation.class);
        assertThat(operacion).as("@Operation").isNotNull();
        assertThat(operacion.operationId()).as("operationId").isEqualTo(metodo.getName());
        assertThat(operacion.summary()).as("resumen").isNotBlank();
        assertThat(operacion.description()).as("descripción").isNotBlank();
        assertThat(metodo.getDeclaringClass().getAnnotation(Tag.class)).as("@Tag del controlador").isNotNull();

        ApiResponses respuestas = metodo.getAnnotation(ApiResponses.class);
        assertThat(respuestas).as("@ApiResponses").isNotNull();
        assertThat(Arrays.stream(respuestas.value()).map(ApiResponse::responseCode))
                .as("una respuesta correcta").filteredOn(codigo -> codigo.startsWith("2")).hasSize(1);

        Arrays.stream(metodo.getParameters())
                .filter(p -> p.isAnnotationPresent(PathVariable.class) || p.isAnnotationPresent(RequestParam.class))
                .forEach(p -> {
                    assertThat(p.getAnnotation(Parameter.class)).as("@Parameter de %s", p.getName()).isNotNull();
                    assertThat(p.getAnnotation(Parameter.class).description()).isNotBlank();
                    assertThat(p.getAnnotation(Parameter.class).example()).isNotBlank();
                });
    }

    @Test
    @DisplayName("Son 49 endpoints y ningún operationId se repite")
    void totalDeEndpoints() throws ClassNotFoundException {
        List<String> ids = endpoints().map(m -> m.getAnnotation(Operation.class).operationId()).toList();
        Set<String> unicos = new HashSet<>(ids);
        assertThat(ids).hasSize(49);
        assertThat(unicos).hasSameSizeAs(ids);
    }
}
