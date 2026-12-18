package com.petsalud.backendpetsalud.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;

import java.util.List;
import java.util.Optional;

/** Casos de uso del historial clínico: registro, consulta y eliminación de expedientes médicos. */
public interface ExpedienteMedicoService {
    /**
     * Registra un expediente. Si quien lo solicita es VETERINARIO, el registro queda a su nombre
     * (veterinarioId puede omitirse); si es ADMIN, veterinarioId debe indicar un usuario con rol VETERINARIO.
     */
    ExpedienteMedico agregarRegistro(Long mascotaId, Long veterinarioId, ExpedienteMedico registro, Long idSolicitante);

    /**
     * Busca un expediente.
     *
     * @param id identificador del expediente
     * @return el expediente, o vacío si no existe
     */
    Optional<ExpedienteMedico> obtenerRegistroPorId(Long id);

    /**
     * Lista todos los expedientes.
     *
     * @param pagina página y orden solicitados
     * @return página de expedientes
     */
    Page<ExpedienteMedico> listarRegistros(Pageable pagina);

    /**
     * Lista el historial clínico de una mascota.
     *
     * @param mascotaId identificador de la mascota
     * @return expedientes de la mascota
     */
    List<ExpedienteMedico> listarRegistrosPorMascota(Long mascotaId);

    /**
     * Elimina un expediente.
     *
     * @param id identificador del expediente
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el expediente no existe
     */
    void eliminarRegistro(Long id);
}
