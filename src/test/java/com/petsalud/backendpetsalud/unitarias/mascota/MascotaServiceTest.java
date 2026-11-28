package com.petsalud.backendpetsalud.unitarias.mascota;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.MascotaServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de {@link MascotaServiceImpl}: asignación al propietario y actualización consistente. */
@ExtendWith(MockitoExtension.class)
@DisplayName("Mascota: pruebas unitarias del servicio")
class MascotaServiceTest {

    @Mock
    private MascotaRepository mascotaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private CitaRepository citaRepository;
    @Mock
    private ExpedienteMedicoRepository expedienteRepository;

    @InjectMocks
    private MascotaServiceImpl servicio;

    private final Usuario ana = Usuario.builder().id(3L).email("ana@cliente.cl").nombre("Ana").rol(Rol.CLIENTE).build();

    private static Mascota nueva(String nombre) {
        return Mascota.builder().nombre(nombre).especie("Perro").raza("Quiltro")
                .fechaNacimiento(LocalDate.of(2021, 3, 14)).sexo("H").build();
    }

    @Test
    @DisplayName("Éxito: registrar asigna la mascota al propietario indicado")
    void registrarAsignaPropietario() {
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(ana));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(returnsFirstArg());

        Mascota guardada = servicio.registrarMascota(nueva("Luna"), 3L);

        assertThat(guardada.getPropietario()).as("propietario asignado").isSameAs(ana);
        assertThat(guardada.getNombre()).isEqualTo("Luna");
        verify(mascotaRepository).save(guardada);
    }

    @Test
    @DisplayName("Error: propietario inexistente → RecursoNoEncontradoException y no se guarda")
    void propietarioInexistente() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrarMascota(nueva("Luna"), 99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Propietario no encontrado");
        verify(mascotaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Límite: actualizar cambia los datos pero conserva el propietario original")
    void actualizarConservaPropietario() {
        Mascota existente = nueva("Luna");
        existente.setId(1L);
        existente.setPropietario(ana);
        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(returnsFirstArg());
        Usuario intruso = Usuario.builder().id(4L).rol(Rol.CLIENTE).build();
        Mascota cambios = Mascota.builder().nombre("Luna Mía").especie("Perro").raza("Beagle")
                .fechaNacimiento(LocalDate.of(2021, 3, 15)).sexo("H").propietario(intruso).build();

        Mascota actualizada = servicio.actualizarMascota(1L, cambios);

        assertThat(actualizada.getNombre()).isEqualTo("Luna Mía");
        assertThat(actualizada.getRaza()).isEqualTo("Beagle");
        assertThat(actualizada.getPropietario()).as("el propietario no se reasigna al actualizar").isSameAs(ana);
    }

    @Test
    @DisplayName("Error: actualizar una mascota inexistente → RecursoNoEncontradoException")
    void actualizarInexistente() {
        when(mascotaRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.actualizarMascota(404L, nueva("X")))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(mascotaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Éxito: eliminar una mascota sin historial clínico")
    void eliminarSinHistorial() {
        when(mascotaRepository.existsById(3L)).thenReturn(true);
        when(citaRepository.existsByMascotaId(3L)).thenReturn(false);
        when(expedienteRepository.existsByMascotaId(3L)).thenReturn(false);

        servicio.eliminarMascota(3L);

        verify(mascotaRepository).deleteById(3L);
    }

    @Test
    @DisplayName("Límite: una mascota con citas (aunque no tenga expedientes) no se elimina")
    void eliminarConCitas() {
        when(mascotaRepository.existsById(1L)).thenReturn(true);
        when(citaRepository.existsByMascotaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminarMascota(1L))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("historial clínico");
        verify(mascotaRepository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("Límite: una mascota con expedientes (aunque no tenga citas) no se elimina")
    void eliminarConExpedientes() {
        when(mascotaRepository.existsById(1L)).thenReturn(true);
        when(citaRepository.existsByMascotaId(1L)).thenReturn(false);
        when(expedienteRepository.existsByMascotaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminarMascota(1L)).isInstanceOf(ReglaNegocioException.class);
        verify(mascotaRepository, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("Error: eliminar una mascota inexistente → RecursoNoEncontradoException")
    void eliminarInexistente() {
        when(mascotaRepository.existsById(404L)).thenReturn(false);

        assertThatThrownBy(() -> servicio.eliminarMascota(404L)).isInstanceOf(RecursoNoEncontradoException.class);
        verify(mascotaRepository, never()).deleteById(anyLong());
    }
}
