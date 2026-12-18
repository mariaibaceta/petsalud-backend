package com.petsalud.backendpetsalud.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.petsalud.backendpetsalud.entity.Cita;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Casos de uso de las citas: agendamiento con control de horario y ciclo de vida de la cita. */
public interface CitaService {
    /**
     * Agenda una cita en estado Agendada.
     *
     * @param mascotaId mascota que se atenderá
     * @param veterinarioId usuario con rol VETERINARIO
     * @param fechaHora inicio de la cita
     * @param motivo motivo de la consulta
     * @return la cita guardada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la mascota o el veterinario no existen
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si el usuario no es veterinario o ya tiene una cita que se superpone (D1)
     */
    Cita agendarCita(Long mascotaId, Long veterinarioId, LocalDateTime fechaHora, String motivo);

    /**
     * Busca una cita.
     *
     * @param id identificador de la cita
     * @return la cita, o vacío si no existe
     */
    Optional<Cita> obtenerCitaPorId(Long id);

    /**
     * Cambia el estado de una cita: solo una cita Agendada pasa a Completada o Cancelada (D2).
     *
     * @param id identificador de la cita
     * @param nuevoEstado Completada o Cancelada
     * @return la cita actualizada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la cita no existe
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si el estado o la transición no están permitidos
     */
    Cita actualizarEstadoCita(Long id, String nuevoEstado);

    /**
     * Cancela una cita sin borrarla, para conservar el historial y liberar el horario (D3).
     *
     * @param id identificador de la cita
     * @return la cita en estado Cancelada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la cita no existe
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si la cita ya no está Agendada
     */
    Cita cancelarCita(Long id);

    /**
     * Lista todas las citas.
     *
     * @param pagina página y orden solicitados
     * @return página de citas
     */
    Page<Cita> listarCitas(Pageable pagina);

    /**
     * Lista las citas de una mascota.
     *
     * @param mascotaId identificador de la mascota
     * @return citas en cualquier estado
     */
    List<Cita> listarCitasPorMascota(Long mascotaId);

    /**
     * Lista la agenda de un veterinario.
     *
     * @param veterinarioId identificador del veterinario
     * @return citas del veterinario
     */
    List<Cita> listarCitasPorVeterinario(Long veterinarioId);

    /**
     * Lista las citas dentro de un rango, ambos extremos incluidos.
     *
     * @param inicio inicio del rango
     * @param fin fin del rango
     * @return citas del rango
     */
    List<Cita> listarCitasEntreFechas(LocalDateTime inicio, LocalDateTime fin);
}
