package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.ACTUALIZAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.AGENDAR_CITA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.CITAS_MASCOTA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.ELIMINAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.EXPEDIENTES_MASCOTA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.MASCOTAS_PROPIETARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.PROPIETARIO;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.MascotaDtos.MascotaResponse;
import com.petsalud.backendpetsalud.entity.Mascota;

/** Mascota con enlaces a su dueño, a sus citas y a sus expedientes. */
@Component
public class MascotaEnsamblador implements RepresentationModelAssembler<Mascota, EntityModel<MascotaResponse>> {

    private final SesionActual sesion;

    /** Crea el ensamblador con el acceso a la sesión actual, que decide qué enlaces mostrar. */
    public MascotaEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Convierte la mascota en un modelo HAL. Eliminar solo aparece para el ADMIN o el dueño, igual que la regla de
     * {@code @PreAuthorize}.
     *
     * @param mascota entidad que se representa
     * @return modelo con los enlaces que corresponden
     */
    @Override
    public EntityModel<MascotaResponse> toModel(Mascota mascota) {
        Long id = mascota.getId();
        EntityModel<MascotaResponse> modelo = EntityModel.of(MascotaResponse.de(mascota),
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(id)).withSelfRel(),
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(id)).withRel(CITAS_MASCOTA),
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(id))
                        .withRel(EXPEDIENTES_MASCOTA));
        if (mascota.getPropietario() != null) {
            Long propietarioId = mascota.getPropietario().getId();
            modelo.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(propietarioId)).withRel(PROPIETARIO),
                    linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId))
                            .withRel(MASCOTAS_PROPIETARIO));
        }
        modelo.add(linkTo(methodOn(CitaController.class).agendarCita(null)).withRel(AGENDAR_CITA)
                        .withTitle("POST: agendar una cita para la mascota"),
                linkTo(methodOn(MascotaController.class).actualizarMascota(id, null)).withRel(ACTUALIZAR)
                        .withTitle("PUT: actualizar los datos de la mascota"));
        if (sesion.esAdmin() || sesion.es(mascota.getPropietario())) {
            modelo.add(linkTo(methodOn(MascotaController.class).eliminarMascota(id)).withRel(ELIMINAR)
                    .withTitle("DELETE: eliminar la mascota (solo si no tiene historial clínico)"));
        }
        return modelo;
    }
}
