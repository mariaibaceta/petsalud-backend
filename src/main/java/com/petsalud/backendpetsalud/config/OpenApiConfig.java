package com.petsalud.backendpetsalud.config;

import java.util.List;
import java.util.Map;

import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.petsalud.backendpetsalud.exception.ErrorRespuesta;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;

/** Información general de la API, esquema de seguridad, errores reutilizables y grupos por dominio. */
@Configuration
public class OpenApiConfig {

    /** Nombre del esquema de seguridad Bearer JWT que usan las operaciones protegidas. */
    public static final String ESQUEMA_JWT = "bearerAuth";

    private static final String DESCRIPCION = """
            Backend REST de Clínica PetSalud: usuarios, mascotas, citas, expedientes médicos, productos, ventas, \
            recompensas y notificaciones.

            **Autenticación:** obtenga un token en `POST /api/auth/login`, pulse **Authorize** y péguelo. \
            Roles: CLIENTE (solo sus propios datos), VETERINARIO y ADMIN.

            **Navegación (HATEOAS):** las respuestas usan el formato HAL. `_links` contiene los enlaces que el usuario \
            autenticado puede usar, según su rol y el estado del recurso; `_embedded`, los elementos de una colección \
            (no aparece si está vacía). `GET /api` es el punto de entrada. En los enlaces de acción, `title` indica el método HTTP.

            **403 y 404:** para un CLIENTE, un recurso ajeno y uno inexistente responden igual (403), \
            para no revelar qué identificadores existen.""";

    /**
     * Información general, servidor fijo, esquema JWT, respuestas de error reutilizables y etiquetas de la API.
     *
     * @return documento base sobre el que springdoc agrega las rutas
     */
    @Bean
    public OpenAPI openApi() {
        Components componentes = new Components()
                .addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme().type(SecurityScheme.Type.HTTP)
                        .scheme("bearer").bearerFormat("JWT").description("Token obtenido en POST /api/auth/login"));
        errores().forEach(componentes::addResponses);
        return new OpenAPI()
                .info(new Info().title("API Clínica PetSalud").version("1.0.0").description(DESCRIPCION)
                        .contact(new Contact().name("María Ibaceta Jofre")
                                .url("https://github.com/mariaibaceta/petsalud-backend")))
                // Servidor fijo: docs/openapi.json no cambia según el equipo que lo genere
                .servers(List.of(new Server().url("http://localhost:8080").description("Entorno local")))
                .components(componentes)
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT))
                .tags(List.of(
                        etiqueta("Índice", "Punto de entrada: enlaces disponibles según el rol"),
                        etiqueta("Autenticación", "Inicio de sesión y emisión del JWT"),
                        etiqueta("Usuarios", "Registro, perfil y administración de usuarios y roles"),
                        etiqueta("Mascotas", "Información de las mascotas"),
                        etiqueta("Citas", "Agendamiento y seguimiento de citas"),
                        etiqueta("Expedientes médicos", "Diagnósticos, tratamientos y observaciones"),
                        etiqueta("Productos", "Administración de los productos a la venta"),
                        etiqueta("Ventas", "Registro de ventas y su detalle"),
                        etiqueta("Recompensas", "Puntos acumulados, canjes y saldo"),
                        etiqueta("Notificaciones", "Avisos personalizados para los usuarios")));
    }

    /** Agrega a cada operación los errores que cualquier endpoint puede devolver: 415 (si recibe cuerpo) y 500. */
    @Bean
    public GlobalOpenApiCustomizer erroresComunes() {
        return api -> {
            ModelConverters.getInstance(true).read(ErrorRespuesta.class).forEach(api.getComponents()::addSchemas);
            api.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(operacion -> {
                if (operacion.getRequestBody() != null) {
                    operacion.getResponses().addApiResponse("415", new ApiResponse().$ref(RespuestasApi.TIPO_NO_SOPORTADO));
                }
                operacion.getResponses().addApiResponse("500", new ApiResponse().$ref(RespuestasApi.ERROR_INTERNO));
            }));
        };
    }

    /**
     * Las fechas de la API son LocalDateTime, sin zona horaria. springdoc las declara date-time, que la exige;
     * el formato correcto es date-time-local. El timestamp de los errores es un Instant y no cambia.
     */
    @Bean
    public GlobalOpenApiCustomizer fechasLocales() {
        return api -> {
            api.getComponents().getSchemas().forEach((nombre, esquema) -> {
                if (!"ErrorRespuesta".equals(nombre) && esquema.getProperties() != null) {
                    ((Map<?, ?>) esquema.getProperties()).values().forEach(p -> usarFechaLocal((Schema<?>) p));
                }
            });
            api.getPaths().values().stream().flatMap(ruta -> ruta.readOperations().stream())
                    .filter(operacion -> operacion.getParameters() != null)
                    .flatMap(operacion -> operacion.getParameters().stream())
                    .forEach(parametro -> usarFechaLocal(parametro.getSchema()));
        };
    }

    private static void usarFechaLocal(Schema<?> esquema) {
        if (esquema != null && "date-time".equals(esquema.getFormat())) {
            esquema.setFormat("date-time-local");
        }
    }

    private static Map<String, ApiResponse> errores() {
        return Map.of(
                "DatosInvalidos", error(400, "Bad Request", "Datos inválidos o regla de negocio incumplida",
                        "Datos de entrada inválidos"),
                "NoAutenticado", error(401, "Unauthorized", "Falta el token, o es inválido o expiró",
                        "Token inválido o expirado"),
                "CredencialesInvalidas", error(401, "Unauthorized", "Correo o contraseña incorrectos",
                        "Credenciales inválidas"),
                "AccesoDenegado", error(403, "Forbidden",
                        "El rol no lo permite, o el recurso no existe o no pertenece al CLIENTE",
                        "No tiene permisos para acceder a este recurso"),
                "NoEncontrado", error(404, "Not Found", "El recurso no existe", "Recurso no encontrado"),
                "Conflicto", error(409, "Conflict", "El recurso tiene datos relacionados y no se puede eliminar",
                        "La operación entra en conflicto con datos relacionados"),
                "TipoNoSoportado", error(415, "Unsupported Media Type", "El cuerpo debe ser application/json",
                        "Content-Type no soportado (use application/json)"),
                "DemasiadosIntentos", error(429, "Too Many Requests", "Bloqueo temporal por intentos fallidos",
                        "Demasiados intentos fallidos. Intente nuevamente más tarde.")
                        .addHeaderObject("Retry-After", new Header().description("Segundos hasta poder reintentar")
                                .schema(new IntegerSchema())),
                "ErrorInterno", error(500, "Internal Server Error", "Error inesperado, sin detalles internos",
                        "Error interno. Contacte al administrador."));
    }

    private static ApiResponse error(int status, String nombre, String descripcion, String mensaje) {
        Map<String, Object> ejemplo = new java.util.LinkedHashMap<>();
        ejemplo.put("timestamp", "2026-12-14T12:00:00Z");
        ejemplo.put("status", status);
        ejemplo.put("error", nombre);
        ejemplo.put("mensaje", mensaje);
        ejemplo.put("ruta", "/api/...");
        return new ApiResponse().description(descripcion).content(new Content().addMediaType("application/json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorRespuesta")).example(ejemplo)));
    }

    private static Tag etiqueta(String nombre, String descripcion) {
        return new Tag().name(nombre).description(descripcion);
    }

    // ---- Grupos: un documento por microservicio lógico, más el completo ----

    /** Documento con todos los endpoints de la API. */
    @Bean
    public GroupedOpenApi grupoCompleto() {
        return grupo("completo", "/api/**");
    }

    /** Microservicio lógico de identidad: punto de entrada, autenticación y usuarios. */
    @Bean
    public GroupedOpenApi grupoUsuarios() {
        return grupo("usuarios", "/api", "/api/auth/**", "/api/usuarios/**");
    }

    /** Microservicio lógico de mascotas. */
    @Bean
    public GroupedOpenApi grupoMascotas() {
        return grupo("mascotas", "/api/mascotas/**");
    }

    /** Microservicio lógico de citas. */
    @Bean
    public GroupedOpenApi grupoCitas() {
        return grupo("citas", "/api/citas/**");
    }

    /** Microservicio lógico de expedientes médicos (información clínica sensible). */
    @Bean
    public GroupedOpenApi grupoExpedientes() {
        return grupo("expedientes", "/api/expedientes/**");
    }

    /** Microservicio lógico de catálogo y ventas: productos, stock y compras. */
    @Bean
    public GroupedOpenApi grupoVentas() {
        return grupo("catalogo-y-ventas", "/api/productos/**", "/api/ventas/**");
    }

    /** Microservicio lógico de fidelización: puntos, canjes y notificaciones. */
    @Bean
    public GroupedOpenApi grupoFidelizacion() {
        return grupo("recompensas-y-notificaciones", "/api/recompensas/**", "/api/notificaciones/**");
    }

    private static GroupedOpenApi grupo(String nombre, String... rutas) {
        return GroupedOpenApi.builder().group(nombre).pathsToMatch(rutas).build();
    }
}
