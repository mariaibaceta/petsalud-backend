package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.CANCELAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.CITAS;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.CITAS_MASCOTA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.COMPLETAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.EXPEDIENTES_MASCOTA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.MASCOTA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.VETERINARIO;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.CitaDtos.CitaResponse;
import com.petsalud.backendpetsalud.entity.Cita;

/** Cita con enlaces a su mascota, a su historial y a las acciones posibles según el rol y el estado. */
@Component
public class CitaEnsamblador implements RepresentationModelAssembler<Cita, EntityModel<CitaResponse>> {

    private final SesionActual sesion;

    /** Crea el ensamblador con el acceso a la sesión actual, que decide qué enlaces mostrar. */
    public CitaEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Convierte la cita en un modelo HAL. Las acciones dependen del estado: solo una cita Agendada ofrece
     * cancelar y, al personal, completar.
     *
     * @param cita entidad que se representa
     * @return modelo con los enlaces que corresponden
     */
    @Override
    public EntityModel<CitaResponse> toModel(Cita cita) {
        Long id = cita.getId();
        EntityModel<CitaResponse> modelo = EntityModel.of(CitaResponse.de(cita),
                linkTo(methodOn(CitaController.class).obtenerCitaPorId(id)).withSelfRel());
        if (cita.getMascota() != null) {
            Long mascotaId = cita.getMascota().getId();
            modelo.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel(MASCOTA),
                    linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel(CITAS_MASCOTA),
                    linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                            .withRel(EXPEDIENTES_MASCOTA));
        }
        if (sesion.esPersonal()) {
            if (cita.getVeterinario() != null) {
                modelo.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(cita.getVeterinario().getId()))
                        .withRel(VETERINARIO));
            }
            modelo.add(linkTo(methodOn(CitaController.class).listarCitas(null)).withRel(CITAS));
        }
        // Solo una cita Agendada cambia de estado: Completada y Cancelada son finales
        if ("Agendada".equals(cita.getEstado())) {
            modelo.add(linkTo(methodOn(CitaController.class).cancelarCita(id)).withRel(CANCELAR)
                    .withTitle("DELETE: cancelar la cita"));
            if (sesion.esPersonal()) {
                modelo.add(linkTo(methodOn(CitaController.class).actualizarEstadoCita(id, "Completada"))
                        .withRel(COMPLETAR).withTitle("PUT: marcar la cita como completada"));
            }
        }
        return modelo;
    }
}
