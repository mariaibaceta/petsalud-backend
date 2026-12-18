package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.RecompensaDtos.SaldoResponse;
import com.petsalud.backendpetsalud.entity.Recompensa;

import java.util.List;
import java.util.Optional;

/** Casos de uso de los puntos de fidelización: acumulación, canje y saldo. */
public interface RecompensaService {
    /**
     * Registra una acumulación de puntos con la fecha actual.
     *
     * @param usuarioId cliente que recibe los puntos
     * @param recompensa puntos y motivo
     * @return el movimiento guardado
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario no existe
     */
    Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa);

    /**
     * Busca un movimiento de puntos.
     *
     * @param id identificador del movimiento
     * @return el movimiento, o vacío si no existe
     */
    Optional<Recompensa> obtenerRecompensaPorId(Long id);

    /** Registra un canje de puntos; falla con ReglaNegocioException si supera el saldo. */
    Recompensa canjearPuntos(Long usuarioId, Recompensa canje);

    /**
     * Calcula el saldo: acumulaciones menos canjes.
     *
     * @param usuarioId cliente dueño de los puntos
     * @return puntos acumulados, canjeados y disponibles
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario no existe
     */
    SaldoResponse obtenerSaldo(Long usuarioId);

    /**
     * Lista los movimientos de puntos de un cliente.
     *
     * @param usuarioId cliente dueño de los puntos
     * @return acumulaciones y canjes
     */
    List<Recompensa> listarRecompensasPorUsuario(Long usuarioId);

    /**
     * Elimina un movimiento de puntos; el saldo se recalcula en la siguiente consulta.
     *
     * @param id identificador del movimiento
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el movimiento no existe
     */
    void eliminarRecompensa(Long id);
}
