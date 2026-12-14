package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.RecompensaDtos.SaldoResponse;
import com.petsalud.backendpetsalud.entity.Recompensa;

import java.util.List;
import java.util.Optional;

public interface RecompensaService {
    Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa);
    Optional<Recompensa> obtenerRecompensaPorId(Long id);
    /** Registra un canje de puntos; falla con ReglaNegocioException si supera el saldo. */
    Recompensa canjearPuntos(Long usuarioId, Recompensa canje);
    SaldoResponse obtenerSaldo(Long usuarioId);
    List<Recompensa> listarRecompensasPorUsuario(Long usuarioId);
    void eliminarRecompensa(Long id);
}
