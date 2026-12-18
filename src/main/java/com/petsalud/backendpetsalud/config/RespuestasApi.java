package com.petsalud.backendpetsalud.config;

/** Referencias a las respuestas de error reutilizables de OpenAPI, definidas en {@link OpenApiConfig}. */
public final class RespuestasApi {

    private static final String BASE = "#/components/responses/";

    /** 400: datos de entrada inválidos o regla de negocio incumplida. */
    public static final String DATOS_INVALIDOS = BASE + "DatosInvalidos";

    /** 401: falta el token, es inválido o expiró. */
    public static final String NO_AUTENTICADO = BASE + "NoAutenticado";

    /** 401 del login: correo o contraseña incorrectos. */
    public static final String CREDENCIALES_INVALIDAS = BASE + "CredencialesInvalidas";

    /** 403: el rol no lo permite, o el recurso no existe o no pertenece al CLIENTE. */
    public static final String ACCESO_DENEGADO = BASE + "AccesoDenegado";

    /** 404: el recurso no existe. */
    public static final String NO_ENCONTRADO = BASE + "NoEncontrado";

    /** 409: el recurso tiene datos relacionados y no se puede eliminar. */
    public static final String CONFLICTO = BASE + "Conflicto";

    /** 415: el cuerpo no es application/json. */
    public static final String TIPO_NO_SOPORTADO = BASE + "TipoNoSoportado";

    /** 429: bloqueo temporal por intentos fallidos de login. */
    public static final String DEMASIADOS_INTENTOS = BASE + "DemasiadosIntentos";

    /** 500: error inesperado, sin detalles internos. */
    public static final String ERROR_INTERNO = BASE + "ErrorInterno";

    private RespuestasApi() {
    }
}
