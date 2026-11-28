package com.petsalud.backendpetsalud.unitarias.cita;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.CitaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de {@link CitaServiceImpl}: agendamiento, control de horarios del veterinario,
 * transiciones de estado (Agendada, Completada, Cancelada) y relación con mascota y veterinario.
 * Los repositorios son mocks de Mockito: no se levanta Spring ni base de datos.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Cita: pruebas unitarias del servicio")
class CitaServiceTest {

    private static final long DURACION_MINUTOS = 30;
    private static final LocalDateTime HORA = LocalDateTime.of(2030, 3, 10, 10, 0);

    @Mock
    private CitaRepository citaRepository;
    @Mock
    private MascotaRepository mascotaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private CitaServiceImpl servicio;

    private final Usuario propietario = usuario(3L, Rol.CLIENTE);
    private final Usuario veterinario = usuario(2L, Rol.VETERINARIO);
    private final Mascota luna = Mascota.builder().id(1L).nombre("Luna").especie("Perro").propietario(propietario).build();

    @BeforeEach
    void crearServicio() {
        servicio = new CitaServiceImpl(citaRepository, mascotaRepository, usuarioRepository, DURACION_MINUTOS);
    }

    private static Usuario usuario(Long id, Rol rol) {
        return Usuario.builder().id(id).email("u" + id + "@petsalud.cl").nombre("Usuario" + id).rol(rol).build();
    }

    private static Cita cita(Long id, Usuario vet, LocalDateTime fechaHora, String estado) {
        return Cita.builder().id(id).veterinario(vet).fechaHora(fechaHora).estado(estado).motivo("Control").build();
    }

    @Nested
    @DisplayName("Agendar")
    class Agendar {

        @Test
        @DisplayName("Éxito: con mascota y veterinario válidos queda 'Agendada' y vinculada a ambos")
        void agendaConDatosValidos() {
            when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
            when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
            when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            Cita resultado = servicio.agendarCita(1L, 2L, HORA, "Control anual");

            assertThat(resultado.getEstado()).as("estado inicial").isEqualTo("Agendada");
            assertThat(resultado.getMascota()).as("mascota vinculada").isSameAs(luna);
            assertThat(resultado.getVeterinario()).as("veterinario vinculado").isSameAs(veterinario);
            assertThat(resultado.getMascota().getPropietario()).as("relación con el usuario dueño").isSameAs(propietario);
            assertThat(resultado.getFechaHora()).isEqualTo(HORA);
            verify(citaRepository).save(any(Cita.class));
        }

        @Test
        @DisplayName("Error: mascota inexistente → RecursoNoEncontradoException y no se guarda nada")
        void mascotaInexistente() {
            when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.agendarCita(99L, 2L, HORA, "Control"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Mascota no encontrada");
            verify(citaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Error: veterinario inexistente → RecursoNoEncontradoException")
        void veterinarioInexistente() {
            when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
            when(usuarioRepository.findById(77L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.agendarCita(1L, 77L, HORA, "Control"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Veterinario no encontrado");
            verify(citaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Error: el usuario indicado no tiene rol VETERINARIO → ReglaNegocioException")
        void usuarioSinRolVeterinario() {
            when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
            when(usuarioRepository.findById(3L)).thenReturn(Optional.of(propietario));

            assertThatThrownBy(() -> servicio.agendarCita(1L, 3L, HORA, "Control"))
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("no es un veterinario");
            verify(citaRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Control de horarios del veterinario (citas de 30 minutos)")
    class ControlDeHorarios {

        @BeforeEach
        void datosValidos() {
            when(mascotaRepository.findById(1L)).thenReturn(Optional.of(luna));
            when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        }

        @Test
        @DisplayName("Error: el veterinario ya tiene una cita activa que se superpone (10:15 vs 10:00) → conflicto de horario")
        void citaSuperpuesta() {
            Cita existente = cita(10L, veterinario, HORA.plusMinutes(15), "Agendada");
            lenient().when(citaRepository.findByFechaHoraBetween(any(), any())).thenReturn(List.of(existente));

            assertThatThrownBy(() -> servicio.agendarCita(1L, 2L, HORA, "Control"))
                    .as("una cita activa del mismo veterinario a las 10:15 choca con una nueva a las 10:00")
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("horario");
            verify(citaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Límite: una cita CANCELADA en el mismo horario no bloquea el agendamiento")
        void citaCanceladaNoBloquea() {
            Cita cancelada = cita(11L, veterinario, HORA, "Cancelada");
            lenient().when(citaRepository.findByFechaHoraBetween(any(), any())).thenReturn(List.of(cancelada));
            when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            assertThatCode(() -> servicio.agendarCita(1L, 2L, HORA, "Control")).doesNotThrowAnyException();
            verify(citaRepository).save(any(Cita.class));
        }

        @Test
        @DisplayName("Límite: horario contiguo (10:30 tras una cita de 10:00 a 10:30) se permite")
        void horarioContiguoPermitido() {
            Cita anterior = cita(12L, veterinario, HORA, "Agendada");
            lenient().when(citaRepository.findByFechaHoraBetween(any(), any())).thenReturn(List.of(anterior));
            when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            assertThatCode(() -> servicio.agendarCita(1L, 2L, HORA.plusMinutes(DURACION_MINUTOS), "Control"))
                    .as("los extremos del tramo no son superposición")
                    .doesNotThrowAnyException();
            verify(citaRepository).save(any(Cita.class));
        }

        @Test
        @DisplayName("Límite: una cita de OTRO veterinario a la misma hora no bloquea")
        void otroVeterinarioNoBloquea() {
            Cita deOtro = cita(13L, usuario(5L, Rol.VETERINARIO), HORA, "Agendada");
            when(citaRepository.findByFechaHoraBetween(any(), any())).thenReturn(List.of(deOtro));
            when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            assertThatCode(() -> servicio.agendarCita(1L, 2L, HORA, "Control")).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("Cambio de estado")
    class CambioDeEstado {

        @Test
        @DisplayName("Éxito: Agendada → Completada")
        void agendadaACompletada() {
            Cita cita = cita(1L, veterinario, HORA, "Agendada");
            when(citaRepository.findById(1L)).thenReturn(Optional.of(cita));
            when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            Cita resultado = servicio.actualizarEstadoCita(1L, "Completada");

            assertThat(resultado.getEstado()).isEqualTo("Completada");
        }

        @Test
        @DisplayName("Error: Cancelada → Completada no se permite (estado final)")
        void canceladaACompletada() {
            Cita cita = cita(1L, veterinario, HORA, "Cancelada");
            when(citaRepository.findById(1L)).thenReturn(Optional.of(cita));
            // Si el servicio llegara a guardar, el mock devuelve la misma cita (no null)
            lenient().when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            assertThatThrownBy(() -> servicio.actualizarEstadoCita(1L, "Completada"))
                    .as("una cita cancelada no puede pasar a completada")
                    .isInstanceOf(ReglaNegocioException.class);
            assertThat(cita.getEstado()).as("el estado no cambia").isEqualTo("Cancelada");
            verify(citaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Éxito: cancelar cambia el estado a 'Cancelada' y NO borra la cita")
        void cancelarNoBorra() {
            Cita cita = cita(1L, veterinario, HORA, "Agendada");
            lenient().when(citaRepository.findById(1L)).thenReturn(Optional.of(cita));
            lenient().when(citaRepository.existsById(1L)).thenReturn(true);
            lenient().when(citaRepository.save(any(Cita.class))).thenAnswer(returnsFirstArg());

            assertThatCode(() -> servicio.cancelarCita(1L)).doesNotThrowAnyException();

            ArgumentCaptor<Cita> guardada = ArgumentCaptor.forClass(Cita.class);
            verify(citaRepository).save(guardada.capture());
            assertThat(guardada.getValue().getEstado()).isEqualTo("Cancelada");
            verify(citaRepository, never()).deleteById(any());
        }

        @Test
        @DisplayName("Error: un estado fuera de Completada/Cancelada (p. ej. 'Confirmada') se rechaza")
        void estadoNoPermitido() {
            when(citaRepository.findById(1L)).thenReturn(Optional.of(cita(1L, veterinario, HORA, "Agendada")));

            assertThatThrownBy(() -> servicio.actualizarEstadoCita(1L, "Confirmada"))
                    .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("Estado no permitido");
            verify(citaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Error: una cita Completada no se puede cancelar (estado final)")
        void completadaNoSeCancela() {
            when(citaRepository.findById(1L)).thenReturn(Optional.of(cita(1L, veterinario, HORA, "Completada")));

            assertThatThrownBy(() -> servicio.cancelarCita(1L)).isInstanceOf(ReglaNegocioException.class);
            verify(citaRepository, never()).save(any());
        }

        @Test
        @DisplayName("Error: cancelar una cita inexistente → RecursoNoEncontradoException")
        void cancelarInexistente() {
            when(citaRepository.findById(404L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.cancelarCita(404L)).isInstanceOf(RecursoNoEncontradoException.class);
        }

        @Test
        @DisplayName("Error: cambiar el estado de una cita inexistente → RecursoNoEncontradoException")
        void citaInexistente() {
            when(citaRepository.findById(404L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio.actualizarEstadoCita(404L, "Completada"))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Cita no encontrada");
        }
    }
}
