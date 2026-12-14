package com.petsalud.backendpetsalud.unitarias.expediente;

import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.AutorizacionService;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.expression.AccessException;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.security.access.expression.ExpressionUtils;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.util.SimpleMethodInvocation;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Acceso por rol a los expedientes médicos, sin Spring ni base de datos.
 * <p>
 * Cada prueba lee la expresión {@code @PreAuthorize} real del método de {@link ExpedienteMedicoController}
 * y la evalúa con el {@link DefaultMethodSecurityExpressionHandler} de Spring Security, con el usuario
 * autenticado como {@link UsuarioDetails}. El bean {@code @authz} (verificación de propiedad) es un mock:
 * así se comprueba la regla de rol de forma aislada y, si alguien cambia la anotación del controlador,
 * la prueba lo detecta.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Expediente médico: acceso por rol (reglas @PreAuthorize del controlador)")
class AccesoExpedientePorRolTest {

    private static final Long EXPEDIENTE = 10L;
    private static final Long MASCOTA = 1L;

    @Mock
    private AutorizacionService authz;
    @Mock
    private ExpedienteMedicoService servicio;

    private DefaultMethodSecurityExpressionHandler handler;
    private ExpedienteMedicoController controlador;

    @BeforeEach
    void preparar() {
        handler = new DefaultMethodSecurityExpressionHandler();
        controlador = new ExpedienteMedicoController(servicio, null, null, null);
    }

    private static Authentication como(Long id, Rol rol) {
        UsuarioDetails usuario = new UsuarioDetails(Usuario.builder().id(id).email("u" + id + "@petsalud.cl")
                .password("x").rol(rol).build());
        return new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
    }

    /** Evalúa la regla {@code @PreAuthorize} del método indicado del controlador con esos argumentos. */
    private boolean permitido(Authentication usuario, String metodo, Object... argumentos) {
        Method m = Arrays.stream(ExpedienteMedicoController.class.getMethods())
                .filter(x -> x.getName().equals(metodo)).findFirst().orElseThrow();
        String regla = m.getAnnotation(PreAuthorize.class).value();
        EvaluationContext contexto = handler.createEvaluationContext(usuario,
                new SimpleMethodInvocation(controlador, m, argumentos));
        // Resuelve @authz al mock (en la aplicación lo resuelve el contexto de Spring).
        ((StandardEvaluationContext) contexto).setBeanResolver((ctx, nombre) -> {
            if ("authz".equals(nombre)) {
                return authz;
            }
            throw new AccessException("Bean no disponible en la prueba: " + nombre);
        });
        return ExpressionUtils.evaluateAsBoolean(handler.getExpressionParser().parseExpression(regla), contexto);
    }

    @Nested
    @DisplayName("Ver un expediente por id (GET /api/expedientes/{id})")
    class VerExpediente {

        @ParameterizedTest(name = "{0} accede a cualquier expediente")
        @EnumSource(value = Rol.class, names = {"VETERINARIO", "ADMIN"})
        @DisplayName("Éxito: el personal accede a cualquier expediente sin verificar la propiedad")
        void personalAccedeACualquiera(Rol rol) {
            assertThat(permitido(como(2L, rol), "obtenerRegistroPorId", EXPEDIENTE)).isTrue();
            verify(authz, never()).esPropietarioExpediente(anyLong());
        }

        @Test
        @DisplayName("Éxito: el cliente accede al expediente de su propia mascota")
        void clienteDuenoAccede() {
            when(authz.esPropietarioExpediente(EXPEDIENTE)).thenReturn(true);

            assertThat(permitido(como(3L, Rol.CLIENTE), "obtenerRegistroPorId", EXPEDIENTE)).isTrue();
            verify(authz).esPropietarioExpediente(EXPEDIENTE);
        }

        @Test
        @DisplayName("Error: el cliente no accede al expediente de una mascota ajena")
        void clienteAjenoNoAccede() {
            when(authz.esPropietarioExpediente(EXPEDIENTE)).thenReturn(false);

            assertThat(permitido(como(4L, Rol.CLIENTE), "obtenerRegistroPorId", EXPEDIENTE)).isFalse();
        }
    }

    @Nested
    @DisplayName("Listar los expedientes de una mascota (GET /api/expedientes/mascota/{mascotaId})")
    class ListarPorMascota {

        @ParameterizedTest(name = "{0} lista los expedientes de cualquier mascota")
        @EnumSource(value = Rol.class, names = {"VETERINARIO", "ADMIN"})
        @DisplayName("Éxito: el personal lista los expedientes de cualquier mascota")
        void personalListaCualquiera(Rol rol) {
            assertThat(permitido(como(2L, rol), "listarRegistrosPorMascota", MASCOTA)).isTrue();
            verify(authz, never()).esPropietarioMascota(anyLong());
        }

        @Test
        @DisplayName("Éxito: el cliente lista los expedientes de su mascota")
        void clienteListaLosSuyos() {
            when(authz.esPropietarioMascota(MASCOTA)).thenReturn(true);

            assertThat(permitido(como(3L, Rol.CLIENTE), "listarRegistrosPorMascota", MASCOTA)).isTrue();
        }

        @Test
        @DisplayName("Error: el cliente no lista los expedientes de una mascota ajena")
        void clienteNoListaAjenos() {
            when(authz.esPropietarioMascota(MASCOTA)).thenReturn(false);

            assertThat(permitido(como(4L, Rol.CLIENTE), "listarRegistrosPorMascota", MASCOTA)).isFalse();
        }
    }

    @Nested
    @DisplayName("Registrar y eliminar expedientes")
    class RegistrarYEliminar {

        @ParameterizedTest(name = "{0}")
        @EnumSource(Rol.class)
        @DisplayName("Solo el personal (VETERINARIO y ADMIN) registra expedientes; el CLIENTE no")
        void registrarSoloPersonal(Rol rol) {
            assertThat(permitido(como(2L, rol), "agregarRegistro", MASCOTA, null, null, null))
                    .isEqualTo(rol != Rol.CLIENTE);
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(Rol.class)
        @DisplayName("Solo el ADMIN elimina expedientes; el VETERINARIO y el CLIENTE no")
        void eliminarSoloAdmin(Rol rol) {
            assertThat(permitido(como(1L, rol), "eliminarRegistro", EXPEDIENTE)).isEqualTo(rol == Rol.ADMIN);
        }
    }
}
