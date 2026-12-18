package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.CITAS_MASCOTA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.ELIMINAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.EXPEDIENTES;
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
import com.petsalud.backendpetsalud.dto.ExpedienteDtos.ExpedienteResponse;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;

/** Expediente con enlaces a la mascota, a su historial y al veterinario (solo personal). */
@Component
public class ExpedienteMedicoEnsamblador implements RepresentationModelAssembler<ExpedienteMedico, EntityModel<ExpedienteResponse>> {

    private final SesionActual sesion;

    /** Crea el ensamblador con el acceso a la sesión actual, que decide qué enlaces mostrar. */
    public ExpedienteMedicoEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Convierte el expediente en un modelo HAL. El veterinario y el listado global se muestran solo al personal, y
     * eliminar, solo al ADMIN.
     *
     * @param expedienteMedico entidad que se representa
     * @return modelo con los enlaces que corresponden
     */
    @Override
    public EntityModel<ExpedienteResponse> toModel(ExpedienteMedico expedienteMedico) {
        Long id = expedienteMedico.getId();
        EntityModel<ExpedienteResponse> modelo = EntityModel.of(ExpedienteResponse.de(expedienteMedico),
                linkTo(methodOn(ExpedienteMedicoController.class).obtenerRegistroPorId(id)).withSelfRel());
        if (expedienteMedico.getMascota() != null) {
            Long mascotaId = expedienteMedico.getMascota().getId();
            modelo.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel(MASCOTA),
                    linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                            .withRel(EXPEDIENTES_MASCOTA),
                    linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel(CITAS_MASCOTA));
        }
        if (sesion.esPersonal()) {
            if (expedienteMedico.getVeterinario() != null) {
                modelo.add(linkTo(methodOn(UsuarioController.class)
                        .obtenerUsuarioPorId(expedienteMedico.getVeterinario().getId())).withRel(VETERINARIO));
            }
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistros(null)).withRel(EXPEDIENTES));
        }
        if (sesion.esAdmin()) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).eliminarRegistro(id)).withRel(ELIMINAR)
                    .withTitle("DELETE: eliminar el expediente"));
        }
        return modelo;
    }
}
