package com.petsalud.backendpetsalud.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;

/**
 * Muestra en Swagger UI los enlaces de cada recurso. springdoc solo sabe que {@code _links} es un mapa de enlaces;
 * aquí se agrega el ejemplo con las relaciones que ve un ADMIN. ContratoOpenApiTest comprueba que coincidan con las
 * respuestas reales. También traduce los parámetros de paginación.
 */
@Configuration
public class EjemplosEnlaces {

    private static final String BASE = "http://localhost:8080";

    /** Por esquema: pares relación, ruta. */
    private static final Map<String, String[]> ENLACES = Map.ofEntries(
            Map.entry("EntityModelLoginResponse", new String[]{"usuario", "/api/usuarios/3", "api", "/api"}),
            Map.entry("EntityModelIndiceResponse", new String[]{"self", "/api", "usuario", "/api/usuarios/1",
                    "productos", "/api/productos", "notificaciones-usuario", "/api/notificaciones/usuario/1",
                    "usuarios", "/api/usuarios", "citas", "/api/citas", "expedientes", "/api/expedientes",
                    "stock-bajo", "/api/productos/stock-bajo?cantidad=10", "ventas", "/api/ventas"}),
            Map.entry("EntityModelCitaResponse", new String[]{"self", "/api/citas/1", "mascota", "/api/mascotas/1",
                    "citas-mascota", "/api/citas/mascota/1", "expedientes-mascota", "/api/expedientes/mascota/1",
                    "veterinario", "/api/usuarios/2", "citas", "/api/citas", "cancelar", "/api/citas/1",
                    "completar", "/api/citas/1/estado?estado=Completada"}),
            Map.entry("EntityModelExpedienteResponse", new String[]{"self", "/api/expedientes/1",
                    "mascota", "/api/mascotas/1", "expedientes-mascota", "/api/expedientes/mascota/1",
                    "citas-mascota", "/api/citas/mascota/1", "veterinario", "/api/usuarios/2",
                    "expedientes", "/api/expedientes", "eliminar", "/api/expedientes/1"}),
            Map.entry("EntityModelMascotaResponse", new String[]{"self", "/api/mascotas/1",
                    "citas-mascota", "/api/citas/mascota/1", "expedientes-mascota", "/api/expedientes/mascota/1",
                    "propietario", "/api/usuarios/3", "mascotas-propietario", "/api/mascotas/propietario/3",
                    "agendar-cita", "/api/citas", "actualizar", "/api/mascotas/1", "eliminar", "/api/mascotas/1"}),
            Map.entry("EntityModelProductoResponse", new String[]{"self", "/api/productos/2",
                    "productos", "/api/productos", "categoria", "/api/productos/categoria?categoria=Juguetes",
                    "actualizar", "/api/productos/2", "eliminar", "/api/productos/2"}),
            Map.entry("EntityModelVentaResponse", new String[]{"self", "/api/ventas/1", "cliente", "/api/usuarios/4",
                    "ventas-cliente", "/api/ventas/usuario/4", "ventas", "/api/ventas"}),
            Map.entry("EntityModelDetalleVentaResponse", new String[]{"producto", "/api/productos/1"}),
            Map.entry("EntityModelRecompensaResponse", new String[]{"self", "/api/recompensas/1",
                    "usuario", "/api/usuarios/4", "recompensas-usuario", "/api/recompensas/usuario/4",
                    "saldo", "/api/recompensas/usuario/4/saldo", "eliminar", "/api/recompensas/1"}),
            Map.entry("EntityModelSaldoResponse", new String[]{"self", "/api/recompensas/usuario/4/saldo",
                    "usuario", "/api/usuarios/4", "recompensas-usuario", "/api/recompensas/usuario/4",
                    "canjear", "/api/recompensas/usuario/4/canjes"}),
            Map.entry("EntityModelNotificacionResponse", new String[]{"self", "/api/notificaciones/1",
                    "usuario", "/api/usuarios/3", "notificaciones-usuario", "/api/notificaciones/usuario/3",
                    "no-leidas", "/api/notificaciones/usuario/3/no-leidas",
                    "marcar-leida", "/api/notificaciones/1/leida", "eliminar", "/api/notificaciones/1"}),
            Map.entry("EntityModelUsuarioResponse", new String[]{"self", "/api/usuarios/3",
                    "mascotas-propietario", "/api/mascotas/propietario/3", "ventas-cliente", "/api/ventas/usuario/3",
                    "recompensas-usuario", "/api/recompensas/usuario/3", "saldo", "/api/recompensas/usuario/3/saldo",
                    "notificaciones-usuario", "/api/notificaciones/usuario/3", "usuarios", "/api/usuarios",
                    "actualizar", "/api/usuarios/3", "cambiar-rol", "/api/usuarios/3/rol",
                    "eliminar", "/api/usuarios/3"}),
            Map.entry("CollectionModelEntityModelCitaResponse", new String[]{"self", "/api/citas/mascota/1",
                    "crear", "/api/citas", "citas", "/api/citas"}),
            Map.entry("CollectionModelEntityModelExpedienteResponse", new String[]{"self", "/api/expedientes/mascota/1",
                    "crear", "/api/expedientes?mascotaId=1{&veterinarioId}", "expedientes", "/api/expedientes"}),
            Map.entry("CollectionModelEntityModelMascotaResponse", new String[]{"self", "/api/mascotas/propietario/3",
                    "crear", "/api/mascotas/propietario/3"}),
            Map.entry("CollectionModelEntityModelProductoResponse", new String[]{"self", "/api/productos",
                    "crear", "/api/productos", "stock-bajo", "/api/productos/stock-bajo?cantidad=10"}),
            Map.entry("CollectionModelEntityModelVentaResponse", new String[]{"self", "/api/ventas/usuario/4",
                    "crear", "/api/ventas?usuarioId=4"}),
            Map.entry("CollectionModelEntityModelRecompensaResponse", new String[]{"self", "/api/recompensas/usuario/4",
                    "saldo", "/api/recompensas/usuario/4/saldo", "crear", "/api/recompensas/usuario/4"}),
            Map.entry("CollectionModelEntityModelNotificacionResponse", new String[]{"self",
                    "/api/notificaciones/usuario/3", "crear", "/api/notificaciones/usuario/3"}),
            Map.entry("CollectionModelEntityModelUsuarioResponse", new String[]{"self", "/api/usuarios"}),
            Map.entry("PagedModelEntityModelCitaResponse", paginas("/api/citas")),
            Map.entry("PagedModelEntityModelExpedienteResponse", paginas("/api/expedientes")),
            Map.entry("PagedModelEntityModelVentaResponse", paginas("/api/ventas")));

    private static final Map<String, String> PAGINACION = Map.of(
            "page", "Número de página, desde 0",
            "size", "Elementos por página (máximo 100)",
            "sort", "Orden: campo,asc o campo,desc. Los campos permitidos están en la descripción del endpoint");

    /**
     * Agrega a cada esquema con {@code _links} su ejemplo de enlaces y traduce los parámetros de paginación.
     *
     * @return personalizador que springdoc aplica a todos los grupos
     */
    @Bean
    public GlobalOpenApiCustomizer ejemplosDeEnlaces() {
        return api -> {
            api.getComponents().getSchemas().forEach(this::documentarEnlaces);
            traducirPaginacion(api);
        };
    }

    private void documentarEnlaces(String nombre, Schema<?> esquema) {
        if (esquema.getProperties() == null || !esquema.getProperties().containsKey("_links")) {
            return;
        }
        Schema<?> enlaces = new Schema<>().addAllOfItem(new Schema<>().$ref("#/components/schemas/Links"));
        if (!ENLACES.containsKey(nombre)) {
            throw new IllegalStateException("Falta el ejemplo de enlaces de " + nombre);
        }
        enlaces.description(nombre.startsWith("PagedModel")
                ? "Enlaces de paginación: first, prev, next y last aparecen cuando corresponden"
                : "Enlaces HATEOAS. El ejemplo muestra los que ve un ADMIN: varían según el rol y el estado");
        enlaces.example(ejemplo(ENLACES.get(nombre)));
        if (esquema.getProperties().containsKey("page")) {
            esquema.getProperties().get("page").setExample(Map.of("number", 0, "size", 20, "totalElements", 45, "totalPages", 3));
        }
        esquema.addProperty("_links", enlaces);
    }

    /** Primera de tres páginas. */
    private static String[] paginas(String ruta) {
        String consulta = ruta + "?page=%d&size=20&sort=id,asc";
        return new String[]{"first", consulta.formatted(0), "self", consulta.formatted(0),
                "next", consulta.formatted(1), "last", consulta.formatted(2)};
    }

    private static Map<String, Object> ejemplo(String... pares) {
        Map<String, Object> enlaces = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            enlaces.put(pares[i], Map.of("href", BASE + pares[i + 1]));
        }
        return enlaces;
    }

    private static void traducirPaginacion(OpenAPI api) {
        api.getPaths().values().stream().flatMap(ruta -> ruta.readOperations().stream())
                .filter(operacion -> operacion.getParameters() != null)
                .flatMap(operacion -> operacion.getParameters().stream())
                .filter(parametro -> PAGINACION.containsKey(parametro.getName()))
                .forEach(parametro -> {
                    parametro.setDescription(PAGINACION.get(parametro.getName()));
                    if ("size".equals(parametro.getName())) {
                        parametro.getSchema().setMaximum(java.math.BigDecimal.valueOf(100));
                    }
                });
    }
}
