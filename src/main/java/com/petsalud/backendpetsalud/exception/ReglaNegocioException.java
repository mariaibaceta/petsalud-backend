package com.petsalud.backendpetsalud.exception;

/** La solicitud es válida en forma pero viola una regla del negocio (respuesta 400). */
public class ReglaNegocioException extends RuntimeException {
    /**
     * Crea la excepción con la regla incumplida, que se devuelve al cliente.
     *
     * @param mensaje texto de la respuesta 400
     */
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
