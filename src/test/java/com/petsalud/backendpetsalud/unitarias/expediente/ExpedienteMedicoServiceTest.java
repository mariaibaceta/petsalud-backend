package com.petsalud.backendpetsalud.unitarias.expediente;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de {@link ExpedienteMedicoServiceImpl}: registro clínico completo y regla de que el
 * expediente queda a nombre del veterinario que lo registra.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Expediente médico: pruebas unitarias del servicio")
class ExpedienteMedicoServiceTest {

    @Mock
    private ExpedienteMedicoRepository expedienteRepository;
    @Mock
    private MascotaRepository mascotaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl servicio;

    private final Usuario admin = usuario(1L, Rol.ADMIN);
    private final Usuario veterinario = usuario(2L, Rol.VETERINARIO);
    private final Usuario cliente = usuario(3L, Rol.CLIENTE);
    private final Usuario otroVeterinario = usuario(5L, Rol.VETERINARIO);
    private final Mascota luna = Mascota.builder().id(1L).nombre("Luna").build();

    private static Usuario usuario(Long id, Rol rol) {
        return Usuario.builder().id(id).email("u" + id + "@petsalud.cl").nombre("Usuario" + id).rol(rol).build();
    }

    private static ExpedienteMedico registro() {
        return ExpedienteMedico.builder().descripcion("Control anual").diagnostico("Sano")
                .tratamiento("Vacuna óctuple").build();
    }

    @Test
    @DisplayName("Éxito: registro completo con fecha del servidor, mascota y veterinario vinculados")
    void registroCompleto() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(expedienteRepository.save(any(ExpedienteMedico.class))).thenAnswer(returnsFirstArg());
        LocalDateTime antes = LocalDateTime.now();

        ExpedienteMedico guardado = servicio.agregarRegistro(1L, 2L, registro(), 2L);

        assertThat(guardado.getMascota()).as("mascota").isSameAs(luna);
        assertThat(guardado.getVeterinario()).as("veterinario").isSameAs(veterinario);
        assertThat(guardado.getFecha()).as("fecha asignada por el servidor").isBetween(antes, LocalDateTime.now());
        assertThat(guardado.getDescripcion()).isEqualTo("Control anual");
        assertThat(guardado.getDiagnostico()).isEqualTo("Sano");
        assertThat(guardado.getTratamiento()).isEqualTo("Vacuna óctuple");
    }

    @Test
    @DisplayName("Error: mascota inexistente → RecursoNoEncontradoException y no se guarda")
    void mascotaInexistente() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.agregarRegistro(99L, 2L, registro(), 2L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Mascota no encontrada");
        verify(expedienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: un veterinario no puede registrar un expediente a nombre de otro veterinario")
    void noRegistraANombreDeOtroVeterinario() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        lenient().when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        lenient().when(usuarioRepository.findById(5L)).thenReturn(Optional.of(otroVeterinario));
        lenient().when(expedienteRepository.save(any(ExpedienteMedico.class))).thenAnswer(returnsFirstArg());

        assertThatThrownBy(() -> servicio.agregarRegistro(1L, 5L, registro(), 2L))
                .as("el veterinario autenticado (id 2) intenta firmar como el veterinario id 5")
                .isInstanceOf(ReglaNegocioException.class);
        verify(expedienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Éxito: si el veterinario omite veterinarioId, el registro queda a su nombre")
    void veterinarioSinIndicarId() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(expedienteRepository.save(any(ExpedienteMedico.class))).thenAnswer(returnsFirstArg());

        assertThat(servicio.agregarRegistro(1L, null, registro(), 2L).getVeterinario()).isSameAs(veterinario);
    }

    @Test
    @DisplayName("Éxito: el ADMIN registra indicando un veterinario válido")
    void adminIndicaVeterinario() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(expedienteRepository.save(any(ExpedienteMedico.class))).thenAnswer(returnsFirstArg());

        assertThat(servicio.agregarRegistro(1L, 2L, registro(), 1L).getVeterinario()).isSameAs(veterinario);
    }

    @Test
    @DisplayName("Error: el ADMIN debe indicar el veterinario responsable")
    void adminSinVeterinario() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> servicio.agregarRegistro(1L, null, registro(), 1L))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("veterinario responsable");
        verify(expedienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: el ADMIN no puede asignar como veterinario a un usuario sin ese rol")
    void adminAsignaUnCliente() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(cliente));

        assertThatThrownBy(() -> servicio.agregarRegistro(1L, 3L, registro(), 1L))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("no es un veterinario");
        verify(expedienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: veterinario indicado inexistente → RecursoNoEncontradoException")
    void adminIndicaVeterinarioInexistente() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioRepository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.agregarRegistro(1L, 77L, registro(), 1L))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Veterinario no encontrado");
    }

    @Test
    @DisplayName("Error: solicitante inexistente → RecursoNoEncontradoException")
    void solicitanteInexistente() {
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.agregarRegistro(1L, 2L, registro(), 99L))
                .isInstanceOf(RecursoNoEncontradoException.class).hasMessage("Usuario no encontrado");
    }

    @Test
    @DisplayName("Éxito y error: eliminar un registro existente lo borra; uno inexistente → RecursoNoEncontradoException")
    void eliminarRegistro() {
        when(expedienteRepository.existsById(10L)).thenReturn(true);
        when(expedienteRepository.existsById(404L)).thenReturn(false);

        servicio.eliminarRegistro(10L);
        verify(expedienteRepository).deleteById(10L);
        assertThatThrownBy(() -> servicio.eliminarRegistro(404L)).isInstanceOf(RecursoNoEncontradoException.class);
        verify(expedienteRepository, never()).deleteById(404L);
    }
}
