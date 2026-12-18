package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.dto.RecompensaDtos.SaldoResponse;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.TipoMovimiento;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.RecompensaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementación de {@link RecompensaService}. El saldo no se guarda: se recalcula desde los
 * movimientos, así que eliminar un movimiento erróneo lo corrige sin pasos extra.
 */
@Service
public class RecompensaServiceImpl implements RecompensaService {

    private final RecompensaRepository recompensaRepository;

    private final UsuarioRepository usuarioRepository;

    /** Crea el servicio con sus dependencias, inyectadas por Spring. */
    public RecompensaServiceImpl(RecompensaRepository recompensaRepository, UsuarioRepository usuarioRepository) {
        this.recompensaRepository = recompensaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Recompensa agregarRecompensa(Long usuarioId, Recompensa recompensa) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        recompensa.setUsuario(usuario);
        recompensa.setTipo(TipoMovimiento.ACUMULACION);
        recompensa.setFecha(LocalDateTime.now());
        return recompensaRepository.save(recompensa);
    }

    /** El canje no puede superar el saldo disponible; si lo supera, no se guarda ningún movimiento. */
    @Override
    @Transactional
    public Recompensa canjearPuntos(Long usuarioId, Recompensa canje) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        int saldo = calcularSaldo(usuarioId).saldo();
        if (canje.getPuntos() > saldo) {
            throw new ReglaNegocioException("Saldo insuficiente: dispone de " + saldo + " puntos");
        }
        canje.setUsuario(usuario);
        canje.setTipo(TipoMovimiento.CANJE);
        canje.setFecha(LocalDateTime.now());
        return recompensaRepository.save(canje);
    }

    @Override
    @Transactional(readOnly = true)
    public SaldoResponse obtenerSaldo(Long usuarioId) {
        if (!usuarioRepository.existsById(usuarioId)) {
            throw new RecursoNoEncontradoException("Usuario no encontrado");
        }
        return calcularSaldo(usuarioId);
    }

    /** Saldo = acumulaciones - canjes. Un movimiento sin tipo (anterior a la semana 8) es una acumulación. */
    private SaldoResponse calcularSaldo(Long usuarioId) {
        int acumulados = 0;
        int canjeados = 0;
        for (Recompensa movimiento : recompensaRepository.findByUsuarioId(usuarioId)) {
            if (movimiento.getTipo() == TipoMovimiento.CANJE) {
                canjeados += movimiento.getPuntos();
            } else {
                acumulados += movimiento.getPuntos();
            }
        }
        return new SaldoResponse(usuarioId, acumulados, canjeados, acumulados - canjeados);
    }
    @Override
    public Optional<Recompensa> obtenerRecompensaPorId(Long id) {
        return recompensaRepository.findById(id);
    }

    @Override
    public List<Recompensa> listarRecompensasPorUsuario(Long usuarioId) {
        return recompensaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public void eliminarRecompensa(Long id) {
        if (!recompensaRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Recompensa no encontrada");
        }
        recompensaRepository.deleteById(id);
    }
}
