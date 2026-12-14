package com.petsalud.backendpetsalud.unitarias.recompensa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.petsalud.backendpetsalud.dto.RecompensaDtos.SaldoResponse;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.TipoMovimiento;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.RecompensaServiceImpl;

/** Pruebas unitarias de {@link RecompensaServiceImpl}: acumulación, canje y saldo de puntos. */
@ExtendWith(MockitoExtension.class)
@DisplayName("Recompensa: pruebas unitarias del servicio")
class RecompensaServiceTest {

    @Mock
    private RecompensaRepository recompensaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @InjectMocks
    private RecompensaServiceImpl servicio;

    private final Usuario bruno = Usuario.builder().id(4L).nombre("Bruno").rol(Rol.CLIENTE).build();

    private static Recompensa movimiento(TipoMovimiento tipo, int puntos) {
        return Recompensa.builder().tipo(tipo).puntos(puntos).descripcion("x").build();
    }

    private void conSaldo(Recompensa... movimientos) {
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(recompensaRepository.findByUsuarioId(4L)).thenReturn(List.of(movimientos));
    }

    @Test
    @DisplayName("Éxito: agregar puntos siempre registra una ACUMULACION con fecha y usuario")
    void acumular() {
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(bruno));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(returnsFirstArg());

        Recompensa guardada = servicio.agregarRecompensa(4L, movimiento(TipoMovimiento.CANJE, 100));

        assertThat(guardada.getTipo()).isEqualTo(TipoMovimiento.ACUMULACION);
        assertThat(guardada.getUsuario()).isSameAs(bruno);
        assertThat(guardada.getFecha()).isNotNull();
    }

    @Test
    @DisplayName("Límite: se puede canjear exactamente el saldo disponible")
    void canjeExacto() {
        conSaldo(movimiento(TipoMovimiento.ACUMULACION, 500), movimiento(TipoMovimiento.CANJE, 200));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(returnsFirstArg());

        Recompensa canje = servicio.canjearPuntos(4L, movimiento(null, 300));

        assertThat(canje.getTipo()).isEqualTo(TipoMovimiento.CANJE);
        assertThat(canje.getPuntos()).isEqualTo(300);
        assertThat(canje.getUsuario()).isSameAs(bruno);
    }

    @Test
    @DisplayName("Error: un punto más que el saldo se rechaza y no se guarda nada")
    void canjeInsuficiente() {
        conSaldo(movimiento(TipoMovimiento.ACUMULACION, 500), movimiento(TipoMovimiento.CANJE, 200));

        assertThatThrownBy(() -> servicio.canjearPuntos(4L, movimiento(null, 301)))
                .isInstanceOf(ReglaNegocioException.class).hasMessage("Saldo insuficiente: dispone de 300 puntos");
        verify(recompensaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error: usuario inexistente al acumular, canjear o consultar el saldo")
    void usuarioInexistente() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        when(usuarioRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> servicio.agregarRecompensa(99L, movimiento(null, 1))).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.canjearPuntos(99L, movimiento(null, 1))).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicio.obtenerSaldo(99L)).isInstanceOf(RecursoNoEncontradoException.class);
        verify(recompensaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Límite: un movimiento antiguo sin tipo cuenta como acumulación; sin movimientos el saldo es 0")
    void saldo() {
        when(usuarioRepository.existsById(anyLong())).thenReturn(true);
        when(recompensaRepository.findByUsuarioId(4L)).thenReturn(List.of(movimiento(null, 460), movimiento(TipoMovimiento.CANJE, 60)));
        when(recompensaRepository.findByUsuarioId(3L)).thenReturn(List.of());

        assertThat(servicio.obtenerSaldo(4L)).isEqualTo(new SaldoResponse(4L, 460, 60, 400));
        assertThat(servicio.obtenerSaldo(3L)).isEqualTo(new SaldoResponse(3L, 0, 0, 0));
    }

    @Test
    @DisplayName("Eliminar: borra un movimiento existente; uno inexistente → RecursoNoEncontradoException")
    void eliminar() {
        when(recompensaRepository.existsById(1L)).thenReturn(true);
        when(recompensaRepository.existsById(404L)).thenReturn(false);

        servicio.eliminarRecompensa(1L);
        verify(recompensaRepository).deleteById(1L);
        assertThatThrownBy(() -> servicio.eliminarRecompensa(404L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
