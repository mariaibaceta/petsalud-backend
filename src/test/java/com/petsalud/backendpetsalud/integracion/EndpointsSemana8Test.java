package com.petsalud.backendpetsalud.integracion;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import com.petsalud.backendpetsalud.seguridad.PruebaIntegracionBase;

/** Comportamiento de los endpoints agregados o modificados en la semana 8 (integración: MockMvc + H2). */
@DisplayName("Endpoints de la semana 8")
class EndpointsSemana8Test extends PruebaIntegracionBase {

    private static String cita(String fechaHora, String motivo) {
        return "{\"mascotaId\":1,\"veterinarioId\":2,\"fechaHora\":\"%s\",\"motivo\":\"%s\"}".formatted(fechaHora, motivo);
    }

    @Nested
    @DisplayName("Errores 404 con el formato único ErrorRespuesta")
    class NoEncontrado {

        @ParameterizedTest(name = "GET {0}")
        @ValueSource(strings = {"/api/usuarios/999", "/api/mascotas/999", "/api/citas/999", "/api/expedientes/999",
                "/api/productos/999", "/api/ventas/999", "/api/recompensas/999", "/api/notificaciones/999"})
        @DisplayName("Un recurso inexistente responde 404 con cuerpo JSON")
        void conCuerpo(String uri) throws Exception {
            mvc.perform(get(uri).header("Authorization", bearer(ADMIN)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.mensaje").isNotEmpty())
                    .andExpect(jsonPath("$.ruta").value(uri));
        }
    }

    @Nested
    @DisplayName("Citas")
    class Citas {

        @Test
        @DisplayName("POST /api/citas recibe los datos en el cuerpo JSON")
        void agendarConCuerpo() throws Exception {
            mvc.perform(post("/api/citas").header("Authorization", bearer(ANA))
                            .contentType(MediaType.APPLICATION_JSON).content(cita("2030-03-01T10:00:00", "Control anual")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.estado").value("Agendada"))
                    .andExpect(jsonPath("$.mascotaId").value(1))
                    .andExpect(jsonPath("$.motivo").value("Control anual"));
        }

        @Test
        @DisplayName("POST /api/citas valida el cuerpo: fecha pasada, motivo vacío y campos ausentes → 400")
        void cuerpoInvalido() throws Exception {
            for (String cuerpo : new String[]{cita("2020-01-01T10:00:00", "Control"), cita("2030-03-01T10:00:00", ""), "{}"}) {
                mvc.perform(post("/api/citas").header("Authorization", bearer(VETERINARIO))
                                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.detalles").isNotEmpty());
            }
        }

        @Test
        @DisplayName("GET /api/citas lista todas las citas de forma paginada")
        void listadoPaginado() throws Exception {
            mvc.perform(get("/api/citas?size=1").header("Authorization", bearer(VETERINARIO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.citas", hasSize(1)))
                    .andExpect(jsonPath("$.page.size").value(1))
                    .andExpect(jsonPath("$.page.totalElements").value(2));
        }

        @Test
        @DisplayName("El tamaño de página se acota a 100")
        void tamanoMaximo() throws Exception {
            mvc.perform(get("/api/citas?size=5000").header("Authorization", bearer(VETERINARIO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page.size").value(100));
        }

        @ParameterizedTest(name = "sort = {0}")
        @ValueSource(strings = {"noExiste", "veterinario.password", "mascota.propietario.email"})
        @DisplayName("Ordenar por un campo inexistente o sensible se rechaza con 400")
        void ordenNoPermitido(String campo) throws Exception {
            mvc.perform(get("/api/citas").param("sort", campo).header("Authorization", bearer(VETERINARIO)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje", containsString("ordenar")));
        }

        @Test
        @DisplayName("Cancelar devuelve la cita en estado Cancelada (no borra)")
        void cancelarDevuelveLaCita() throws Exception {
            mvc.perform(delete("/api/citas/1").header("Authorization", bearer(ANA)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.estado").value("Cancelada"));
        }
    }

    @Nested
    @DisplayName("Expedientes")
    class Expedientes {

        @Test
        @DisplayName("GET /api/expedientes lista todos los expedientes de forma paginada")
        void listadoPaginado() throws Exception {
            mvc.perform(get("/api/expedientes").header("Authorization", bearer(VETERINARIO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.expedientes", hasSize(2)))
                    .andExpect(jsonPath("$.page.totalElements").value(2));
        }

        @Test
        @DisplayName("El expediente guarda y devuelve las observaciones")
        void observaciones() throws Exception {
            mvc.perform(post("/api/expedientes?mascotaId=1").header("Authorization", bearer(VETERINARIO))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"descripcion\":\"Control\",\"diagnostico\":\"Sano\",\"observaciones\":\"Repetir en 6 meses\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.observaciones").value("Repetir en 6 meses"));
        }

        @Test
        @DisplayName("Observaciones con HTML o de más de 500 caracteres se rechazan con 400")
        void observacionesInvalidas() throws Exception {
            for (String valor : new String[]{"<script>alert(1)</script>", "a".repeat(501)}) {
                mvc.perform(post("/api/expedientes?mascotaId=1").header("Authorization", bearer(VETERINARIO))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"descripcion\":\"x\",\"diagnostico\":\"y\",\"observaciones\":\"" + valor + "\"}"))
                        .andExpect(status().isBadRequest());
            }
        }
    }

    @Nested
    @DisplayName("Ventas")
    class Ventas {

        @Test
        @DisplayName("La venta detalla cantidad, precio unitario y subtotal por producto")
        void detalle() throws Exception {
            mvc.perform(post("/api/ventas?usuarioId=3").header("Authorization", bearer(ANA))
                            .contentType(MediaType.APPLICATION_JSON).content("[2,1,2]"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.total").value(53970))
                    .andExpect(jsonPath("$.detalle", hasSize(2)))
                    .andExpect(jsonPath("$.detalle[0].productoId").value(2))
                    .andExpect(jsonPath("$.detalle[0].cantidad").value(2))
                    .andExpect(jsonPath("$.detalle[0].precioUnitario").value(3990))
                    .andExpect(jsonPath("$.detalle[0].subtotal").value(7980));
        }

        @Test
        @DisplayName("Cambiar el precio del producto no altera las ventas anteriores")
        void precioHistorico() throws Exception {
            mvc.perform(put("/api/productos/1").header("Authorization", bearer(ADMIN))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\":\"Alimento\",\"precio\":99990,\"stock\":5,\"categoria\":\"Alimentos\"}"))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/ventas/1").header("Authorization", bearer(BRUNO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.detalle[0].precioUnitario").value(45990));
        }
    }

    @Nested
    @DisplayName("Recompensas: saldo y canje")
    class Recompensas {

        private static String canje(int puntos) {
            return "{\"puntos\":" + puntos + ",\"descripcion\":\"Descuento en baño\"}";
        }

        @Test
        @DisplayName("Canjear parte del saldo lo descuenta")
        void canjear() throws Exception {
            mvc.perform(post("/api/recompensas/usuario/4/canjes").header("Authorization", bearer(BRUNO))
                            .contentType(MediaType.APPLICATION_JSON).content(canje(60)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.tipo").value("CANJE"))
                    .andExpect(jsonPath("$.puntos").value(60));
            mvc.perform(get("/api/recompensas/usuario/4/saldo").header("Authorization", bearer(BRUNO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.puntosAcumulados").value(460))
                    .andExpect(jsonPath("$.puntosCanjeados").value(60))
                    .andExpect(jsonPath("$.saldo").value(400));
        }

        @Test
        @DisplayName("Canjear más que el saldo responde 400 y no guarda nada")
        void saldoInsuficiente() throws Exception {
            mvc.perform(post("/api/recompensas/usuario/4/canjes").header("Authorization", bearer(BRUNO))
                            .contentType(MediaType.APPLICATION_JSON).content(canje(461)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensaje", containsString("Saldo insuficiente")));
            mvc.perform(get("/api/recompensas/usuario/4/saldo").header("Authorization", bearer(BRUNO)))
                    .andExpect(jsonPath("$.saldo").value(460));
        }
    }

    @Test
    @DisplayName("Marcar una notificación como leída devuelve la notificación actualizada")
    void marcarLeidaDevuelveElRecurso() throws Exception {
        mvc.perform(put("/api/notificaciones/1/leida").header("Authorization", bearer(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leida").value(true));
    }
}
