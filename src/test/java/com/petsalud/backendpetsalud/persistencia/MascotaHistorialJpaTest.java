package com.petsalud.backendpetsalud.persistencia;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.ReglaNegocioException;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.service.MascotaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Prueba de persistencia (JPA sobre H2, sin capa web): el historial clínico de una mascota no puede perderse
 * al eliminarla. Un mock no ve este defecto porque está en el mapeo JPA ({@code cascade}), por eso se usa
 * {@code @DataJpaTest}. Se hace {@code flush()} para que la base de datos revise de verdad las restricciones.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(MascotaServiceImpl.class)
@DisplayName("Mascota: eliminación y consistencia con citas y expedientes (JPA)")
class MascotaHistorialJpaTest {

    @Autowired
    private TestEntityManager em;
    @Autowired
    private MascotaServiceImpl servicio;
    @Autowired
    private MascotaRepository mascotas;
    @Autowired
    private CitaRepository citas;
    @Autowired
    private ExpedienteMedicoRepository expedientes;

    private Long conHistorial;
    private Long sinHistorial;

    @BeforeEach
    void datos() {
        Usuario dueno = em.persist(Usuario.builder().email("duena@cliente.cl").password("x").nombre("Duena")
                .rol(Rol.CLIENTE).build());
        Usuario vet = em.persist(Usuario.builder().email("vet@petsalud.cl").password("x").nombre("Vet")
                .rol(Rol.VETERINARIO).build());
        Mascota luna = em.persist(Mascota.builder().nombre("Luna").especie("Perro").propietario(dueno).build());
        Mascota toby = em.persist(Mascota.builder().nombre("Toby").especie("Perro").propietario(dueno).build());
        em.persist(Cita.builder().mascota(luna).veterinario(vet).fechaHora(LocalDateTime.now().plusDays(1))
                .estado("Agendada").motivo("Control").build());
        em.persist(ExpedienteMedico.builder().mascota(luna).veterinario(vet).fecha(LocalDateTime.now())
                .descripcion("Vacunación").diagnostico("Sano").build());
        em.flush();
        em.clear();
        conHistorial = luna.getId();
        sinHistorial = toby.getId();
    }

    @Test
    @DisplayName("Límite: eliminar una mascota con historial se rechaza y su cita y expediente se conservan")
    void eliminarConHistorialSeRechaza() {
        assertThatThrownBy(() -> {
            servicio.eliminarMascota(conHistorial);
            em.flush();
        }).as("eliminar una mascota con historial clínico debe rechazarse").isInstanceOf(ReglaNegocioException.class);

        em.clear();
        assertThat(mascotas.existsById(conHistorial)).as("la mascota sigue registrada").isTrue();
        assertThat(citas.findByMascotaId(conHistorial)).as("citas de la mascota").hasSize(1);
        assertThat(expedientes.findByMascotaId(conHistorial)).as("expedientes de la mascota").hasSize(1);
    }

    @Test
    @DisplayName("Límite: aun sin pasar por el servicio, borrar la mascota no arrastra su historial (sin cascada)")
    void elMapeoNoBorraElHistorialEnCascada() {
        Mascota luna = em.find(Mascota.class, conHistorial);

        assertThatThrownBy(() -> {
            mascotas.delete(luna);
            em.flush();
        }).as("la base de datos debe impedir borrar una mascota que tiene historial (FK)")
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("Éxito: una mascota sin historial se elimina")
    void eliminarSinHistorial() {
        servicio.eliminarMascota(sinHistorial);
        em.flush();
        em.clear();

        assertThat(mascotas.existsById(sinHistorial)).isFalse();
    }
}
