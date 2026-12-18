package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implementación de {@link ExpedienteMedicoService}: decide quién figura como veterinario
 * responsable (D4) y fija la fecha del registro en el servidor.
 */
@Service
public class ExpedienteMedicoServiceImpl implements ExpedienteMedicoService {

    private final ExpedienteMedicoRepository expedienteMedicoRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    /** Crea el servicio con sus dependencias, inyectadas por Spring. */
    public ExpedienteMedicoServiceImpl(ExpedienteMedicoRepository expedienteMedicoRepository, MascotaRepository mascotaRepository, UsuarioRepository usuarioRepository) {
        this.expedienteMedicoRepository = expedienteMedicoRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public ExpedienteMedico agregarRegistro(Long mascotaId, Long veterinarioId, ExpedienteMedico registro, Long idSolicitante) {
        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));

        Usuario veterinario = veterinarioResponsable(veterinarioId, idSolicitante);

        registro.setMascota(mascota);
        registro.setVeterinario(veterinario);
        registro.setFecha(LocalDateTime.now());

        return expedienteMedicoRepository.save(registro);
    }

    /**
     * D4: el veterinario del expediente no se acepta a ciegas desde la solicitud.
     * Un VETERINARIO solo registra a su propio nombre; un ADMIN debe indicar un usuario con rol VETERINARIO (B16).
     */
    private Usuario veterinarioResponsable(Long veterinarioId, Long idSolicitante) {
        Usuario solicitante = usuarioRepository.findById(idSolicitante)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        if (solicitante.getRol() == Rol.VETERINARIO) {
            if (veterinarioId != null && !veterinarioId.equals(solicitante.getId())) {
                throw new ReglaNegocioException("Un veterinario solo puede registrar expedientes a su propio nombre");
            }
            return solicitante;
        }
        if (veterinarioId == null) {
            throw new ReglaNegocioException("Debe indicar el veterinario responsable del registro");
        }
        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Veterinario no encontrado"));
        // B16: el registro clínico solo puede asociarse a un usuario con rol VETERINARIO
        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new ReglaNegocioException("El usuario indicado no es un veterinario de la clínica");
        }
        return veterinario;
    }

    @Override
    public Optional<ExpedienteMedico> obtenerRegistroPorId(Long id) {
        return expedienteMedicoRepository.findById(id);
    }

    @Override
    public Page<ExpedienteMedico> listarRegistros(Pageable pagina) {
        return expedienteMedicoRepository.findAll(pagina);
    }

    @Override
    public List<ExpedienteMedico> listarRegistrosPorMascota(Long mascotaId) {
        return expedienteMedicoRepository.findByMascotaId(mascotaId);
    }

    @Override
    public void eliminarRegistro(Long id) {
        if (!expedienteMedicoRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Registro médico no encontrado");
        }
        expedienteMedicoRepository.deleteById(id);
    }
}
