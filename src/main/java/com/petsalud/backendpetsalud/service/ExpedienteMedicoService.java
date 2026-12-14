package com.petsalud.backendpetsalud.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;

import java.util.List;
import java.util.Optional;

public interface ExpedienteMedicoService {
    /**
     * Registra un expediente. Si quien lo solicita es VETERINARIO, el registro queda a su nombre
     * (veterinarioId puede omitirse); si es ADMIN, veterinarioId debe indicar un usuario con rol VETERINARIO.
     */
    ExpedienteMedico agregarRegistro(Long mascotaId, Long veterinarioId, ExpedienteMedico registro, Long idSolicitante);
    Optional<ExpedienteMedico> obtenerRegistroPorId(Long id);
    Page<ExpedienteMedico> listarRegistros(Pageable pagina);
    List<ExpedienteMedico> listarRegistrosPorMascota(Long mascotaId);
    void eliminarRegistro(Long id);
}
