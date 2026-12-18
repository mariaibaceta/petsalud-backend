package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.CitaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementación de {@link CitaService}: control de horario (D1), ciclo de vida (D2) y cancelación
 * sin borrado (D3).
 */
@Service
public class CitaServiceImpl implements CitaService {

    static final String AGENDADA = "Agendada";
    static final String COMPLETADA = "Completada";
    static final String CANCELADA = "Cancelada";

    private final CitaRepository citaRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    /** Duración de una cita (propiedad citas.duracion-minutos, 30 por defecto). */
    private final Duration duracionCita;

    /** Crea el servicio con sus repositorios y la duración de cada cita ({@code citas.duracion-minutos}). */
    public CitaServiceImpl(CitaRepository citaRepository, MascotaRepository mascotaRepository, UsuarioRepository usuarioRepository,
                           @Value("${citas.duracion-minutos:30}") long duracionMinutos) {
        this.citaRepository = citaRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.duracionCita = Duration.ofMinutes(duracionMinutos);
    }

    @Override
    public Cita agendarCita(Long mascotaId, Long veterinarioId, LocalDateTime fechaHora, String motivo) {
        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));

        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Veterinario no encontrado"));
        // B16: solo un usuario con rol VETERINARIO puede figurar como veterinario de una cita
        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new ReglaNegocioException("El usuario indicado no es un veterinario de la clínica");
        }

        // D1: el veterinario no puede tener otra cita activa que se superponga con [fechaHora, fechaHora + duración)
        if (veterinarioOcupado(veterinarioId, fechaHora)) {
            throw new ReglaNegocioException("El veterinario ya tiene una cita en ese horario");
        }

        Cita cita = Cita.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(fechaHora)
                .motivo(motivo)
                .estado(AGENDADA)
                .build();

        return citaRepository.save(cita);
    }

    /**
     * Hay conflicto si alguna cita no cancelada del veterinario se superpone con el tramo de la nueva.
     * Los extremos no se cuentan: una cita que empieza justo cuando termina otra (horario contiguo) se permite.
     */
    private boolean veterinarioOcupado(Long veterinarioId, LocalDateTime inicio) {
        LocalDateTime fin = inicio.plus(duracionCita);
        return citaRepository.findByFechaHoraBetween(inicio.minus(duracionCita), fin).stream()
                .filter(c -> c.getVeterinario() != null && veterinarioId.equals(c.getVeterinario().getId()))
                .filter(c -> !CANCELADA.equals(c.getEstado()))
                .anyMatch(c -> c.getFechaHora().isBefore(fin) && c.getFechaHora().plus(duracionCita).isAfter(inicio));
    }

    @Override
    public Optional<Cita> obtenerCitaPorId(Long id) {
        return citaRepository.findById(id);
    }

    @Override
    public Cita actualizarEstadoCita(Long id, String nuevoEstado) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
        validarTransicion(cita.getEstado(), nuevoEstado);
        cita.setEstado(nuevoEstado);
        return citaRepository.save(cita);
    }

    /**
     * D2: ciclo de vida de una cita. Solo una cita Agendada puede pasar a Completada o Cancelada;
     * Completada y Cancelada son estados finales.
     */
    private static void validarTransicion(String actual, String nuevo) {
        if (!COMPLETADA.equals(nuevo) && !CANCELADA.equals(nuevo)) {
            throw new ReglaNegocioException("Estado no permitido: " + nuevo + " (use Completada o Cancelada)");
        }
        if (!AGENDADA.equals(actual)) {
            throw new ReglaNegocioException("La cita está " + actual + " y ya no puede cambiar de estado");
        }
    }

    @Override
    public Cita cancelarCita(Long id) {
        // D3: cancelar conserva la cita con estado Cancelada (queda en el historial y libera el horario)
        return actualizarEstadoCita(id, CANCELADA);
    }

    @Override
    public Page<Cita> listarCitas(Pageable pagina) {
        return citaRepository.findAll(pagina);
    }

    @Override
    public List<Cita> listarCitasPorMascota(Long mascotaId) {
        return citaRepository.findByMascotaId(mascotaId);
    }

    @Override
    public List<Cita> listarCitasPorVeterinario(Long veterinarioId) {
        return citaRepository.findByVeterinarioId(veterinarioId);
    }

    @Override
    public List<Cita> listarCitasEntreFechas(LocalDateTime inicio, LocalDateTime fin) {
        return citaRepository.findByFechaHoraBetween(inicio, fin);
    }
}

