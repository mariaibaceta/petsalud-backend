package com.petsalud.backendpetsalud.hateoas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;
import com.petsalud.backendpetsalud.seguridad.PruebaIntegracionBase;

/** Enlaces de cada recurso: los permanentes, los que dependen del rol o del estado, y los de las colecciones. */
@DisplayName("HATEOAS: enlaces por recurso, rol y estado")
class EnlacesTest extends PruebaIntegracionBase {

    private Set<String> enlaces(String uri, String usuario) throws Exception {
        String cuerpo = mvc.perform(get(uri).header("Authorization", bearer(usuario))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Map<String, Object>>read(cuerpo, "$._links").keySet();
    }

    @Test
    @DisplayName("Cita: el CLIENTE puede cancelar; completar, veterinario y la colección son solo del personal")
    void citaSegunRol() throws Exception {
        assertThat(enlaces("/api/citas/1", ANA)).containsExactlyInAnyOrder(
                "self", "mascota", "citas-mascota", "expedientes-mascota", "cancelar");
        assertThat(enlaces("/api/citas/1", VETERINARIO)).containsExactlyInAnyOrder("self", "mascota", "citas-mascota",
                "expedientes-mascota", "cancelar", "completar", "veterinario", "citas");
    }

    @Test
    @DisplayName("Cita: en un estado final desaparecen cancelar y completar")
    void citaSegunEstado() throws Exception {
        mvc.perform(delete("/api/citas/1").header("Authorization", bearer(VETERINARIO)))
                .andExpect(jsonPath("$._links.cancelar").doesNotExist())
                .andExpect(jsonPath("$._links.completar").doesNotExist())
                .andExpect(jsonPath("$._links.mascota.href", endsWith("/api/mascotas/1")));
    }

    @Test
    @DisplayName("Expediente: eliminar solo aparece para el ADMIN")
    void expediente() throws Exception {
        assertThat(enlaces("/api/expedientes/1", ANA)).containsExactlyInAnyOrder(
                "self", "mascota", "expedientes-mascota", "citas-mascota");
        assertThat(enlaces("/api/expedientes/1", VETERINARIO)).contains("veterinario", "expedientes").doesNotContain("eliminar");
        assertThat(enlaces("/api/expedientes/1", ADMIN)).contains("eliminar");
    }

    @Test
    @DisplayName("Mascota: la eliminan el dueño o el ADMIN, no el VETERINARIO")
    void mascota() throws Exception {
        assertThat(enlaces("/api/mascotas/1", ANA)).contains("propietario", "agendar-cita", "actualizar", "eliminar");
        assertThat(enlaces("/api/mascotas/1", VETERINARIO)).contains("actualizar").doesNotContain("eliminar");
    }

    @Test
    @DisplayName("Producto: el CLIENTE no ve acciones; el VETERINARIO actualiza y el ADMIN además elimina")
    void producto() throws Exception {
        assertThat(enlaces("/api/productos/1", ANA)).containsExactlyInAnyOrder("self", "productos", "categoria");
        assertThat(enlaces("/api/productos/1", VETERINARIO)).contains("actualizar").doesNotContain("eliminar");
        assertThat(enlaces("/api/productos/1", ADMIN)).contains("actualizar", "eliminar");
    }

    @Test
    @DisplayName("Venta: cada línea enlaza a su producto y el reporte solo aparece para el ADMIN")
    void venta() throws Exception {
        mvc.perform(get("/api/ventas/1").header("Authorization", bearer(BRUNO)))
                .andExpect(jsonPath("$.detalle[0]._links.producto.href", endsWith("/api/productos/1")))
                .andExpect(jsonPath("$._links.cliente.href", endsWith("/api/usuarios/4")))
                .andExpect(jsonPath("$._links.ventas").doesNotExist());
        assertThat(enlaces("/api/ventas/1", ADMIN)).contains("ventas");
    }

    @Test
    @DisplayName("Saldo: canjear solo aparece si hay puntos disponibles")
    void saldo() throws Exception {
        assertThat(enlaces("/api/recompensas/usuario/4/saldo", BRUNO)).contains("canjear");
        assertThat(enlaces("/api/recompensas/usuario/3/saldo", ANA)).doesNotContain("canjear");
    }

    @Test
    @DisplayName("Notificación: el VETERINARIO la lee sin acciones; marcar-leida desaparece al leerla")
    void notificacion() throws Exception {
        assertThat(enlaces("/api/notificaciones/1", VETERINARIO)).doesNotContain("marcar-leida", "eliminar");
        assertThat(enlaces("/api/notificaciones/1", ANA)).contains("marcar-leida", "eliminar");
        mvc.perform(put("/api/notificaciones/1/leida").header("Authorization", bearer(ANA)))
                .andExpect(jsonPath("$._links.marcar-leida").doesNotExist())
                .andExpect(jsonPath("$._links.eliminar").exists());
    }

    @Test
    @DisplayName("Usuario: cambiar-rol y eliminar solo para el ADMIN y nunca sobre sí mismo")
    void usuario() throws Exception {
        assertThat(enlaces("/api/usuarios/3", ANA)).contains("actualizar").doesNotContain("usuarios", "cambiar-rol", "eliminar");
        assertThat(enlaces("/api/usuarios/3", ADMIN)).contains("actualizar", "usuarios", "cambiar-rol", "eliminar");
        assertThat(enlaces("/api/usuarios/1", ADMIN)).doesNotContain("cambiar-rol", "eliminar");
    }

    @Test
    @DisplayName("Índice: cada rol ve las colecciones que puede usar")
    void indice() throws Exception {
        assertThat(enlaces("/api", ANA)).contains("mascotas-propietario", "ventas-cliente", "saldo")
                .doesNotContain("usuarios", "citas", "expedientes", "ventas");
        assertThat(enlaces("/api", VETERINARIO)).contains("usuarios", "citas", "expedientes").doesNotContain("ventas");
        assertThat(enlaces("/api", ADMIN)).contains("ventas");
    }

    @Test
    @DisplayName("Login y registro: el primero lleva al perfil y al índice; el segundo, al login")
    void publicos() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ANA + "\",\"password\":\"" + CLAVE + "\"}"))
                .andExpect(jsonPath("$._links.usuario.href", endsWith("/api/usuarios/3")))
                .andExpect(jsonPath("$._links.api.href", endsWith("/api")));
        mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nueva@cliente.cl\",\"password\":\"Clave12345\",\"nombre\":\"Nueva\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$._links.length()").value(2))
                .andExpect(jsonPath("$._links.login.href", endsWith("/api/auth/login")));
    }

    @Test
    @DisplayName("Paginación: next y last en la primera página; first y prev en la última")
    void paginacion() throws Exception {
        assertThat(enlaces("/api/citas?size=1", VETERINARIO)).contains("self", "first", "next", "last").doesNotContain("prev");
        assertThat(enlaces("/api/citas?size=1&page=1", VETERINARIO)).contains("first", "prev", "last").doesNotContain("next");
    }

    @Test
    @DisplayName("Una colección vacía no trae _embedded, pero sí sus enlaces")
    void coleccionVacia() throws Exception {
        mvc.perform(get("/api/ventas/usuario/3").header("Authorization", bearer(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").doesNotExist())
                .andExpect(jsonPath("$._links.self").exists())
                .andExpect(jsonPath("$._links.crear").exists());
    }

    @ParameterizedTest(name = "GET {0}")
    @ValueSource(strings = {"/api/citas/mascota/1", "/api/citas/veterinario/2",
            "/api/citas/entre-fechas?inicio=2020-01-01T00:00:00&fin=2035-01-01T00:00:00", "/api/expedientes/mascota/1",
            "/api/mascotas/propietario/3", "/api/productos", "/api/productos/categoria?categoria=Juguetes",
            "/api/productos/stock-bajo?cantidad=10", "/api/ventas/usuario/4", "/api/recompensas/usuario/4",
            "/api/notificaciones/usuario/3", "/api/notificaciones/usuario/3/no-leidas", "/api/usuarios"})
    @DisplayName("El enlace self de cada colección es la URI que se consultó")
    void selfDeColecciones(String uri) throws Exception {
        String cuerpo = mvc.perform(get(uri).header("Authorization", bearer(ADMIN)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // El enlace va codificado (%3A): se decodifica para comparar la misma URI
        String self = JsonPath.read(cuerpo, "$._links.self.href");
        assertThat(URLDecoder.decode(self, StandardCharsets.UTF_8)).isEqualTo("http://localhost" + uri);
    }

    @ParameterizedTest(name = "POST {0}")
    @CsvSource(delimiter = '|', value = {
            "/api/mascotas/propietario/3 | {\"nombre\":\"Toby\",\"especie\":\"Perro\"}",
            "/api/citas | {\"mascotaId\":1,\"veterinarioId\":2,\"fechaHora\":\"2030-01-15T10:00:00\",\"motivo\":\"Control\"}",
            "/api/expedientes?mascotaId=1&veterinarioId=2 | {\"descripcion\":\"Control\",\"diagnostico\":\"Sano\"}",
            "/api/productos | {\"nombre\":\"Collar\",\"precio\":5990,\"stock\":10,\"categoria\":\"Accesorios\"}",
            "/api/ventas?usuarioId=4 | [2]",
            "/api/recompensas/usuario/4 | {\"puntos\":10,\"descripcion\":\"Bono\"}",
            "/api/recompensas/usuario/4/canjes | {\"puntos\":10,\"descripcion\":\"Baño\"}",
            "/api/notificaciones/usuario/3 | {\"mensaje\":\"Hola\",\"tipo\":\"Evento\"}",
            "/api/usuarios/registro | {\"email\":\"otra@cliente.cl\",\"password\":\"Clave12345\",\"nombre\":\"Otra\"}"})
    @DisplayName("Todo 201 trae Location, igual al enlace self, y la URI responde 200")
    void location(String uri, String cuerpo) throws Exception {
        var respuesta = mvc.perform(post(uri).header("Authorization", bearer(ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String location = respuesta.getHeader("Location");
        assertThat(location).isEqualTo(JsonPath.<String>read(respuesta.getContentAsString(), "$._links.self.href"));
        mvc.perform(get(location).header("Authorization", bearer(ADMIN))).andExpect(status().isOk());
    }
}
