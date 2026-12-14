package com.petsalud.backendpetsalud.seguridad;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Criterio 4: TODOS los endpoints tienen regla de acceso y se comportan según la matriz de roles.
 * <p>
 * Cada fila se ejecuta con los 4 usuarios (D = administrador, V = veterinario, A = Ana, B = Bruno) y sin token.
 * <ul>
 *   <li>Usuario permitido: respuesta 2xx (sin 401/403 y sin errores 4xx/5xx).</li>
 *   <li>Usuario no permitido: 403 Forbidden.</li>
 *   <li>Sin token: 401 Unauthorized.</li>
 * </ul>
 * Las filas "propio" usan recursos de Ana o de Bruno, por lo que también verifican IDOR en ambos sentidos.
 */
class MatrizAutorizacionTest extends PruebaIntegracionBase {

    private static final String MASCOTA = "{\"nombre\":\"Toby\",\"especie\":\"Perro\",\"raza\":\"Beagle\",\"sexo\":\"M\"}";
    private static final String USUARIO = "{\"nombre\":\"Nombre\",\"apellido\":\"Apellido\",\"telefono\":\"+56911112222\",\"direccion\":\"Santiago\"}";
    private static final String EXPEDIENTE = "{\"descripcion\":\"Control\",\"diagnostico\":\"Sano\",\"tratamiento\":\"Ninguno\"}";
    private static final String PRODUCTO = "{\"nombre\":\"Collar reflectante\",\"descripcion\":\"Talla M\",\"precio\":5990,\"stock\":10,\"categoria\":\"Accesorios\"}";
    private static final String RECOMPENSA = "{\"puntos\":100,\"descripcion\":\"Bono de bienvenida\"}";
    private static final String NOTIFICACION = "{\"mensaje\":\"Jornada de adopción el sábado\",\"tipo\":\"Evento\"}";

    private static String cita(int mascotaId, String fechaHora) {
        return "{\"mascotaId\":%d,\"veterinarioId\":2,\"fechaHora\":\"%s\",\"motivo\":\"Control\"}"
                .formatted(mascotaId, fechaHora);
    }

    record Caso(String metodo, String uri, String cuerpo, Set<Character> permitidos) {
        @Override
        public String toString() {
            return metodo + " " + uri + " permitido=" + permitidos;
        }
    }

    private static Caso c(String metodo, String uri, String cuerpo, String permitidos) {
        Set<Character> roles = new java.util.HashSet<>();
        for (char r : permitidos.toCharArray()) {
            roles.add(r);
        }
        return new Caso(metodo, uri, cuerpo, roles);
    }

    /** Matriz de la sección 7.3 (A = recurso de Ana, B = recurso de Bruno). */
    static List<Caso> matriz() {
        String futuro = "2030-01-15T10:00:00";
        return List.of(
                // ---------- Usuarios ----------
                c("GET", "/api/usuarios/3", null, "DVA"),
                c("GET", "/api/usuarios/4", null, "DVB"),
                c("PUT", "/api/usuarios/3", USUARIO, "DA"),
                c("PUT", "/api/usuarios/2", USUARIO, "DV"),
                c("PUT", "/api/usuarios/4/rol", "{\"rol\":\"VETERINARIO\"}", "D"),
                c("DELETE", "/api/usuarios/4", null, "D"),
                c("GET", "/api/usuarios", null, "DV"),
                // ---------- Mascotas ----------
                c("POST", "/api/mascotas/propietario/3", MASCOTA, "DVA"),
                c("POST", "/api/mascotas/propietario/4", MASCOTA, "DVB"),
                c("GET", "/api/mascotas/1", null, "DVA"),
                c("GET", "/api/mascotas/2", null, "DVB"),
                c("PUT", "/api/mascotas/1", MASCOTA, "DVA"),
                c("PUT", "/api/mascotas/2", MASCOTA, "DVB"),
                c("DELETE", "/api/mascotas/3", null, "DA"),
                c("DELETE", "/api/mascotas/4", null, "DB"),
                c("GET", "/api/mascotas/propietario/3", null, "DVA"),
                c("GET", "/api/mascotas/propietario/4", null, "DVB"),
                // ---------- Citas ----------
                c("GET", "/api", null, "DVAB"),
                c("GET", "/api/citas", null, "DV"),
                c("POST", "/api/citas", cita(1, futuro), "DVA"),
                c("POST", "/api/citas", cita(2, futuro), "DVB"),
                c("GET", "/api/citas/1", null, "DVA"),
                c("GET", "/api/citas/2", null, "DVB"),
                c("PUT", "/api/citas/1/estado?estado=Completada", null, "DV"),
                c("DELETE", "/api/citas/1", null, "DVA"),
                c("DELETE", "/api/citas/2", null, "DVB"),
                c("GET", "/api/citas/mascota/1", null, "DVA"),
                c("GET", "/api/citas/mascota/2", null, "DVB"),
                c("GET", "/api/citas/veterinario/2", null, "DV"),
                c("GET", "/api/citas/entre-fechas?inicio=2020-01-01T00:00:00&fin=2035-01-01T00:00:00", null, "DV"),
                // ---------- Expedientes médicos ----------
                c("POST", "/api/expedientes?mascotaId=1&veterinarioId=2", EXPEDIENTE, "DV"),
                c("GET", "/api/expedientes", null, "DV"),
                c("GET", "/api/expedientes/1", null, "DVA"),
                c("GET", "/api/expedientes/2", null, "DVB"),
                c("GET", "/api/expedientes/mascota/1", null, "DVA"),
                c("GET", "/api/expedientes/mascota/2", null, "DVB"),
                c("DELETE", "/api/expedientes/1", null, "D"),
                // ---------- Productos ----------
                c("POST", "/api/productos", PRODUCTO, "DV"),
                c("GET", "/api/productos/1", null, "DVAB"),
                c("PUT", "/api/productos/1", PRODUCTO, "DV"),
                c("DELETE", "/api/productos/3", null, "D"),
                c("GET", "/api/productos", null, "DVAB"),
                c("GET", "/api/productos/categoria?categoria=Juguetes", null, "DVAB"),
                c("GET", "/api/productos/stock-bajo?cantidad=10", null, "DV"),
                // ---------- Ventas ----------
                c("POST", "/api/ventas?usuarioId=3", "[2]", "DVA"),
                c("POST", "/api/ventas?usuarioId=4", "[2]", "DVB"),
                c("GET", "/api/ventas/1", null, "DVB"),
                c("GET", "/api/ventas/usuario/3", null, "DVA"),
                c("GET", "/api/ventas/usuario/4", null, "DVB"),
                c("GET", "/api/ventas", null, "D"),
                // ---------- Recompensas ----------
                c("POST", "/api/recompensas/usuario/4", RECOMPENSA, "DV"),
                c("GET", "/api/recompensas/1", null, "DVB"),
                c("GET", "/api/recompensas/usuario/4", null, "DVB"),
                c("GET", "/api/recompensas/usuario/4/saldo", null, "DVB"),
                c("POST", "/api/recompensas/usuario/4/canjes", RECOMPENSA, "DVB"),
                c("DELETE", "/api/recompensas/1", null, "D"),
                // ---------- Notificaciones ----------
                c("POST", "/api/notificaciones/usuario/3", NOTIFICACION, "DV"),
                c("GET", "/api/notificaciones/1", null, "DVA"),
                c("GET", "/api/notificaciones/2", null, "DVB"),
                c("GET", "/api/notificaciones/usuario/3", null, "DVA"),
                c("GET", "/api/notificaciones/usuario/4/no-leidas", null, "DVB"),
                c("PUT", "/api/notificaciones/1/leida", null, "DA"),
                c("DELETE", "/api/notificaciones/2", null, "DB")
        );
    }

    static Stream<Arguments> casosPorRol() {
        List<Arguments> args = new ArrayList<>();
        for (Caso caso : matriz()) {
            args.add(Arguments.of('D', ADMIN, caso));
            args.add(Arguments.of('V', VETERINARIO, caso));
            args.add(Arguments.of('A', ANA, caso));
            args.add(Arguments.of('B', BRUNO, caso));
        }
        return args.stream();
    }

    static Stream<Caso> casos() {
        return matriz().stream();
    }

    @ParameterizedTest(name = "[{0}] {2}")
    @MethodSource("casosPorRol")
    @DisplayName("Cada rol obtiene 2xx si está permitido y 403 si no")
    void cadaRolRecibeLaRespuestaEsperada(char rol, String email, Caso caso) throws Exception {
        int status = mvc.perform(construir(caso).header("Authorization", bearer(email)))
                .andReturn().getResponse().getStatus();
        if (caso.permitidos().contains(rol)) {
            assertThat(status).as("%s debería estar PERMITIDO para %s", caso, email).isBetween(200, 299);
        } else {
            assertThat(status).as("%s debería estar DENEGADO para %s", caso, email).isEqualTo(403);
        }
    }

    @ParameterizedTest(name = "sin token: {0}")
    @MethodSource("casos")
    @DisplayName("Ningún endpoint protegido responde sin JWT (401)")
    void sinTokenSiempre401(Caso caso) throws Exception {
        int status = mvc.perform(construir(caso)).andReturn().getResponse().getStatus();
        assertThat(status).as("%s sin token", caso).isEqualTo(401);
    }

    @org.junit.jupiter.api.Test
    @DisplayName("La matriz cubre los 47 endpoints protegidos")
    void laMatrizCubreTodosLosEndpoints() {
        long distintos = matriz().stream()
                .map(c -> c.metodo() + " " + c.uri()
                        .replaceAll("\\?.*", "")
                        .replaceAll("/\\d+", "/{id}"))
                .distinct().count();
        // 42 protegidos hasta la semana 6 + 5 de la semana 8: índice, GET /citas, GET /expedientes, saldo y canje.
        // Los públicos (registro y login) se prueban en AutenticacionJwtTest.
        assertThat(distintos).isEqualTo(47);
    }

    private static MockHttpServletRequestBuilder construir(Caso caso) {
        MockHttpServletRequestBuilder req = request(HttpMethod.valueOf(caso.metodo()), caso.uri());
        if (caso.cuerpo() != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(caso.cuerpo());
        }
        return req;
    }
}
