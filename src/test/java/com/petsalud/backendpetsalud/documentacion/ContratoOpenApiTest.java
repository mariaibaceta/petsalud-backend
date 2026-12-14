package com.petsalud.backendpetsalud.documentacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.petsalud.backendpetsalud.seguridad.PruebaIntegracionBase;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compara el documento OpenAPI con la aplicación real y con el contrato versionado en docs/openapi.json.
 * Para regenerar el archivo después de un cambio intencional:
 * {@code ./mvnw test -Dtest=ContratoOpenApiTest -Dopenapi.actualizar=true}
 */
@DisplayName("Contrato OpenAPI")
class ContratoOpenApiTest extends PruebaIntegracionBase {

    private static final Path CONTRATO = Path.of("docs/openapi.json");
    private static final Set<String> PUBLICAS = Set.of("POST /api/auth/login", "POST /api/usuarios/registro");

    private final JsonMapper json = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapeos;

    private JsonNode api;

    @BeforeEach
    void leerDocumento() throws Exception {
        api = json.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private Set<String> operaciones() {
        Set<String> operaciones = new TreeSet<>();
        api.get("paths").properties().forEach(ruta -> ruta.getValue().propertyNames()
                .forEach(metodo -> operaciones.add(metodo.toUpperCase() + " " + ruta.getKey())));
        return operaciones;
    }

    private JsonNode operacion(String operacion) {
        String[] partes = operacion.split(" ");
        return api.get("paths").get(partes[1]).get(partes[0].toLowerCase());
    }

    @Test
    @DisplayName("Todas las rutas registradas en Spring MVC están en el documento, y ninguna sobra")
    void todasLasRutas() {
        Set<String> registradas = new TreeSet<>();
        mapeos.getHandlerMethods().forEach((info, metodo) -> {
            if (metodo.getBeanType().getPackageName().endsWith(".controller")) {
                info.getPatternValues().forEach(ruta -> info.getMethodsCondition().getMethods()
                        .forEach(verbo -> registradas.add(verbo + " " + ruta)));
            }
        });
        assertThat(operaciones()).hasSize(49).isEqualTo(registradas);
    }

    @Test
    @DisplayName("Esquema bearerAuth global; solo login y registro son públicos, y el resto declara 401")
    void seguridad() {
        JsonNode esquema = api.at("/components/securitySchemes/bearerAuth");
        assertThat(esquema.get("scheme").asString()).isEqualTo("bearer");
        assertThat(esquema.get("bearerFormat").asString()).isEqualTo("JWT");
        assertThat(api.get("security").get(0).has("bearerAuth")).isTrue();
        for (String operacion : operaciones()) {
            JsonNode nodo = operacion(operacion);
            if (PUBLICAS.contains(operacion)) {
                assertThat(nodo.get("security")).as("%s es público", operacion).isEmpty();
            } else {
                assertThat(nodo.has("security")).as("%s hereda bearerAuth", operacion).isFalse();
                assertThat(nodo.get("responses").has("401")).as("%s declara 401", operacion).isTrue();
            }
        }
    }

    @Test
    @DisplayName("Toda respuesta con cuerpo es application/hal+json y su esquema incluye _links; un 204 no tiene cuerpo")
    void respuestasConEnlaces() {
        for (String operacion : operaciones()) {
            operacion(operacion).get("responses").properties().stream().filter(r -> r.getKey().startsWith("2")).forEach(r -> {
                if (r.getKey().equals("204")) {
                    assertThat(r.getValue().has("content")).as("%s sin cuerpo", operacion).isFalse();
                    return;
                }
                String referencia = r.getValue().at("/content/application~1hal+json/schema/$ref").asString();
                JsonNode esquema = api.at(referencia.substring(1));
                assertThat(esquema.at("/properties/_links").isMissingNode()).as("%s: _links en %s", operacion, referencia).isFalse();
            });
        }
    }

    @Test
    @DisplayName("Las fechas sin zona horaria se declaran date-time-local; solo el timestamp de los errores es date-time")
    void formatoDeFechas() {
        assertThat(api.at("/components/schemas/CitaRequest/properties/fechaHora/format").asString()).isEqualTo("date-time-local");
        assertThat(api.at("/paths/~1api~1citas~1entre-fechas/get/parameters/0/schema/format").asString()).isEqualTo("date-time-local");
        assertThat(api.findValues("format").stream().filter(f -> f.asString().equals("date-time"))).hasSize(1);
        assertThat(api.at("/components/schemas/ErrorRespuesta/properties/timestamp/format").asString()).isEqualTo("date-time");
    }

    @Test
    @DisplayName("Todas las referencias $ref del documento existen")
    void referenciasValidas() {
        for (JsonNode ref : api.findValues("$ref")) {
            assertThat(api.at(ref.asString().substring(1)).isMissingNode()).as(ref.asString()).isFalse();
        }
    }

    @ParameterizedTest(name = "{0} = enlaces de {1}")
    @CsvSource({
            "EntityModelIndiceResponse, /api", "EntityModelCitaResponse, /api/citas/1", "EntityModelExpedienteResponse, /api/expedientes/1",
            "EntityModelMascotaResponse, /api/mascotas/1", "EntityModelProductoResponse, /api/productos/2", "EntityModelVentaResponse, /api/ventas/1",
            "EntityModelRecompensaResponse, /api/recompensas/1", "EntityModelSaldoResponse, /api/recompensas/usuario/4/saldo",
            "EntityModelNotificacionResponse, /api/notificaciones/1", "EntityModelUsuarioResponse, /api/usuarios/3",
            "CollectionModelEntityModelCitaResponse, /api/citas/mascota/1",
            "CollectionModelEntityModelExpedienteResponse, /api/expedientes/mascota/1",
            "CollectionModelEntityModelMascotaResponse, /api/mascotas/propietario/3",
            "CollectionModelEntityModelProductoResponse, /api/productos",
            "CollectionModelEntityModelVentaResponse, /api/ventas/usuario/4",
            "CollectionModelEntityModelRecompensaResponse, /api/recompensas/usuario/4",
            "CollectionModelEntityModelNotificacionResponse, /api/notificaciones/usuario/3",
            "CollectionModelEntityModelUsuarioResponse, /api/usuarios"})
    @DisplayName("Los enlaces de ejemplo de Swagger son los que devuelve la API a un ADMIN")
    void ejemplosReales(String esquema, String uri) throws Exception {
        JsonNode real = json.readTree(mvc.perform(get(uri).header("Authorization", bearer(ADMIN)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).get("_links");
        JsonNode ejemplo = api.at("/components/schemas/" + esquema + "/properties/_links/example");
        assertThat(ejemplo.propertyNames()).containsExactlyInAnyOrderElementsOf(real.propertyNames());
        ejemplo.properties().forEach(e -> assertThat(e.getValue().get("href").asString().replace("localhost:8080", "localhost"))
                .as(e.getKey()).isEqualTo(real.get(e.getKey()).get("href").asString()));
    }

    @Test
    @DisplayName("docs/openapi.json está al día con el código")
    void contratoVersionado() throws Exception {
        if (Boolean.getBoolean("openapi.actualizar")) {
            Files.createDirectories(CONTRATO.getParent());
            Files.writeString(CONTRATO, json.writeValueAsString(api) + "\n");
        }
        assertThat(json.readTree(Files.readString(CONTRATO)))
                .as("la API cambió: regenere el contrato con -Dopenapi.actualizar=true").isEqualTo(api);
    }
}
