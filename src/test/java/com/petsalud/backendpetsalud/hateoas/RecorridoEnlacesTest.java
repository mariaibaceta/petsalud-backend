package com.petsalud.backendpetsalud.hateoas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.petsalud.backendpetsalud.seguridad.PruebaIntegracionBase;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Recorre la API como lo haría un cliente HATEOAS: parte en GET /api y sigue todos los enlaces que encuentra.
 * Comprueba que ninguno esté roto y que ninguna acción ofrecida sea rechazada por permisos.
 */
@DisplayName("HATEOAS: recorrido completo de los enlaces")
class RecorridoEnlacesTest extends PruebaIntegracionBase {

    private record Accion(String relacion, String metodo, String href) {
    }

    @Autowired
    private PlatformTransactionManager transacciones;

    private final JsonMapper json = JsonMapper.builder().build();
    private final Set<String> visitados = new LinkedHashSet<>();
    private final Set<Accion> acciones = new LinkedHashSet<>();
    private final Deque<String> pendientes = new ArrayDeque<>();

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {ADMIN, VETERINARIO, ANA, BRUNO})
    @DisplayName("Desde GET /api, cada enlace responde 2xx y cada acción ofrecida está permitida")
    void recorrer(String usuario) throws Exception {
        pendientes.add("http://localhost/api");
        while (!pendientes.isEmpty()) {
            String href = pendientes.poll();
            if (!visitados.add(href)) {
                continue;
            }
            var respuesta = mvc.perform(get(URI.create(href)).header("Authorization", bearer(usuario)))
                    .andReturn().getResponse();
            assertThat(respuesta.getStatus()).as("GET %s como %s", href, usuario).isBetween(200, 299);
            recolectar(json.readTree(respuesta.getContentAsByteArray()));
        }
        for (Accion accion : acciones) {
            int estado = ejecutar(accion, usuario);
            // Los títulos de estos DELETE avisan que dependen del historial del recurso
            boolean condicionada = accion.relacion().equals("eliminar") && accion.href().matches(".*/(mascotas|productos|usuarios)/\\d+");
            if (!(condicionada && (estado == 400 || estado == 409))) {
                assertThat(estado).as("%s como %s", accion, usuario).isBetween(200, 299);
            }
        }
        assertThat(visitados).hasSizeGreaterThan(10);
        assertThat(acciones).isNotEmpty();
    }

    private void recolectar(JsonNode nodo) {
        if (nodo.has("_links")) {
            nodo.get("_links").properties().forEach(enlace -> {
                JsonNode valor = enlace.getValue();
                if (valor.has("title")) {
                    String metodo = valor.get("title").asString().split(":")[0];
                    acciones.add(new Accion(enlace.getKey(), metodo, valor.get("href").asString()));
                } else {
                    pendientes.add(valor.get("href").asString());
                }
            });
        }
        nodo.forEach(this::recolectar);
    }

    /** Cada acción corre en su propia transacción, que se revierte, para no afectar a las siguientes. */
    private int ejecutar(Accion accion, String usuario) {
        TransactionTemplate transaccion = new TransactionTemplate(transacciones);
        transaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        Integer estado = transaccion.execute(t -> {
            t.setRollbackOnly();
            try {
                URI uri = UriComponentsBuilder.fromUriString(accion.href().replace("{&veterinarioId}", "&veterinarioId=2")).build(true).toUri();
                var solicitud = request(HttpMethod.valueOf(accion.metodo()), uri).header("Authorization", bearer(usuario));
                String cuerpo = cuerpo(accion, usuario);
                if (cuerpo != null) {
                    solicitud.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
                }
                return mvc.perform(solicitud).andReturn().getResponse().getStatus();
            } catch (Exception e) {
                throw new IllegalStateException(accion.toString(), e);
            }
        });
        return estado;
    }

    private static String cuerpo(Accion accion, String usuario) {
        String ruta = URI.create(accion.href().replaceAll("\\{.*}", "")).getPath();
        if (accion.metodo().equals("DELETE") || ruta.endsWith("/estado") || ruta.endsWith("/leida")) {
            return null;
        }
        Map<String, String> cuerpos = Map.of(
                "mascotas", "{\"nombre\":\"Toby\",\"especie\":\"Perro\"}",
                "citas", "{\"mascotaId\":" + (usuario.equals(BRUNO) ? 2 : 1)
                        + ",\"veterinarioId\":2,\"fechaHora\":\"2030-05-01T10:00:00\",\"motivo\":\"Control\"}",
                "expedientes", "{\"descripcion\":\"Control\",\"diagnostico\":\"Sano\"}",
                "productos", "{\"nombre\":\"Collar\",\"precio\":5990,\"stock\":10,\"categoria\":\"Accesorios\"}",
                "ventas", "[2]",
                "recompensas", "{\"puntos\":10,\"descripcion\":\"Bono\"}",
                "notificaciones", "{\"mensaje\":\"Hola\",\"tipo\":\"Evento\"}",
                "usuarios", ruta.endsWith("/rol") ? "{\"rol\":\"VETERINARIO\"}" : "{\"nombre\":\"Nombre\"}");
        return cuerpos.get(ruta.split("/")[2]);
    }
}
