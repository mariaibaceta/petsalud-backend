package com.petsalud.backendpetsalud.exception;

/** El recurso solicitado no existe (respuesta 404). */
public class RecursoNoEncontradoException extends RuntimeException {
    /**
     * Crea la excepción con un mensaje para el cliente, sin datos internos.
     *
     * @param mensaje texto de la respuesta 404
     */
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
