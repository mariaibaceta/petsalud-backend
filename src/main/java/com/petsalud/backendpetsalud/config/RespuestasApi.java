package com.petsalud.backendpetsalud.config;

/** Referencias a las respuestas de error reutilizables de OpenAPI, definidas en {@link OpenApiConfig}. */
public final class RespuestasApi {

    private static final String BASE = "#/components/responses/";

    public static final String DATOS_INVALIDOS = BASE + "DatosInvalidos";
    public static final String NO_AUTENTICADO = BASE + "NoAutenticado";
    public static final String CREDENCIALES_INVALIDAS = BASE + "CredencialesInvalidas";
    public static final String ACCESO_DENEGADO = BASE + "AccesoDenegado";
    public static final String NO_ENCONTRADO = BASE + "NoEncontrado";
    public static final String CONFLICTO = BASE + "Conflicto";
    public static final String TIPO_NO_SOPORTADO = BASE + "TipoNoSoportado";
    public static final String DEMASIADOS_INTENTOS = BASE + "DemasiadosIntentos";
    public static final String ERROR_INTERNO = BASE + "ErrorInterno";

    private RespuestasApi() {
    }
}
