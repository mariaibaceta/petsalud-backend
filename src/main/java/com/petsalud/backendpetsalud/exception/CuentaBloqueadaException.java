package com.petsalud.backendpetsalud.exception;

/** Demasiados intentos fallidos de login: bloqueo temporal (respuesta 429). */
public class CuentaBloqueadaException extends RuntimeException {
    /** Segundos que faltan para que termine el bloqueo; se devuelven en la cabecera Retry-After. */
    private final long segundosRestantes;

    /**
     * Crea la excepción con el tiempo de bloqueo restante.
     *
     * @param segundosRestantes segundos hasta poder reintentar
     */
    public CuentaBloqueadaException(long segundosRestantes) {
        super("Demasiados intentos fallidos. Intente nuevamente más tarde.");
        this.segundosRestantes = segundosRestantes;
    }

    /**
     * Segundos que faltan para poder reintentar.
     *
     * @return segundos restantes del bloqueo
     */
    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
