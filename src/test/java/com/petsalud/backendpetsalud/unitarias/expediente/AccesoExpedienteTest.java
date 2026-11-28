package com.petsalud.backendpetsalud.unitarias.expediente;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.security.AutorizacionService;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Acceso a expedientes por propiedad ({@code @authz.esPropietarioExpediente}): el cliente solo ve los
 * expedientes de sus mascotas. Que el VETERINARIO y el ADMIN vean cualquier expediente lo decide la regla de rol
 * de {@code @PreAuthorize} y se verifica en la prueba de integración {@code MatrizAutorizacionTest}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Expediente médico: acceso del cliente solo a los expedientes de sus mascotas")
class AccesoExpedienteTest {

    @Mock
    private MascotaRepository mascotaRepository;
    @Mock
    private CitaRepository citaRepository;
    @Mock
    private ExpedienteMedicoRepository expedienteRepository;
    @Mock
    private VentaRepository ventaRepository;
    @Mock
    private RecompensaRepository recompensaRepository;
    @Mock
    private NotificacionRepository notificacionRepository;

    @InjectMocks
    private AutorizacionService autorizacion;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private static void autenticarComo(Long id, Rol rol) {
        UsuarioDetails usuario = new UsuarioDetails(Usuario.builder().id(id).email("u" + id + "@petsalud.cl")
                .password("x").rol(rol).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
    }

    @Test
    @DisplayName("Éxito: el cliente dueño de la mascota accede a su expediente")
    void duenoAccede() {
        autenticarComo(3L, Rol.CLIENTE);
        when(expedienteRepository.existsByIdAndMascotaPropietarioId(10L, 3L)).thenReturn(true);

        assertThat(autorizacion.esPropietarioExpediente(10L)).isTrue();
    }

    @Test
    @DisplayName("Error: un cliente no accede al expediente de una mascota ajena")
    void ajenoNoAccede() {
        autenticarComo(4L, Rol.CLIENTE);
        when(expedienteRepository.existsByIdAndMascotaPropietarioId(10L, 4L)).thenReturn(false);

        assertThat(autorizacion.esPropietarioExpediente(10L)).isFalse();
    }

    @Test
    @DisplayName("Error: sin usuario autenticado o sin id de expediente no hay acceso y no se consulta la BD")
    void sinAutenticacionOSinId() {
        assertThat(autorizacion.esPropietarioExpediente(10L)).as("sin autenticación").isFalse();
        autenticarComo(3L, Rol.CLIENTE);
        assertThat(autorizacion.esPropietarioExpediente(null)).as("id nulo").isFalse();
        verify(expedienteRepository, never()).existsByIdAndMascotaPropietarioId(anyLong(), anyLong());
    }
}
