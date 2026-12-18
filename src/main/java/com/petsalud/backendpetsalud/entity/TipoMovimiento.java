package com.petsalud.backendpetsalud.entity;

/** Tipo de un movimiento de puntos: ACUMULACION suma al saldo y CANJE lo descuenta. */
public enum TipoMovimiento {
    /** Suma puntos al saldo. */
    ACUMULACION,
    /** Descuenta puntos del saldo; no puede superar el saldo disponible. */
    CANJE
}
