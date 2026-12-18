package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.exception.ErrorRespuesta;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Escribe respuestas de error JSON desde la cadena de filtros (fuera de los controladores). */
@Component
public class EscritorErrorJson {

    private final JsonMapper jsonMapper;

    /**
     * Crea el escritor con el mapeador JSON de la aplicación, para que los errores de los filtros tengan el mismo
     * formato que los de los controladores.
     *
     * @param jsonMapper mapeador JSON configurado por Spring Boot
     */
    public EscritorErrorJson(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /**
     * Escribe el error como JSON en UTF-8 con su código HTTP.
     *
     * @param response respuesta HTTP
     * @param error error que se envía
     * @throws IOException si no se puede escribir la respuesta
     */
    public void escribir(HttpServletResponse response, ErrorRespuesta error) throws IOException {
        response.setStatus(error.status());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(jsonMapper.writeValueAsString(error));
    }
}
