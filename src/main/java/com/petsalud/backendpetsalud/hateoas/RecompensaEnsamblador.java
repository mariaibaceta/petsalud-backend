package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.ELIMINAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.RECOMPENSAS_USUARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.SALDO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.USUARIO;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.RecompensaDtos.RecompensaResponse;
import com.petsalud.backendpetsalud.entity.Recompensa;

/** Movimiento de puntos con enlaces al saldo y al historial del cliente. */
@Component
public class RecompensaEnsamblador implements RepresentationModelAssembler<Recompensa, EntityModel<RecompensaResponse>> {

    private final SesionActual sesion;

    public RecompensaEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    @Override
    public EntityModel<RecompensaResponse> toModel(Recompensa recompensa) {
        Long id = recompensa.getId();
        EntityModel<RecompensaResponse> modelo = EntityModel.of(RecompensaResponse.de(recompensa),
                linkTo(methodOn(RecompensaController.class).obtenerRecompensaPorId(id)).withSelfRel());
        if (recompensa.getUsuario() != null) {
            Long usuarioId = recompensa.getUsuario().getId();
            modelo.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel(USUARIO),
                    linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                            .withRel(RECOMPENSAS_USUARIO),
                    linkTo(methodOn(RecompensaController.class).obtenerSaldo(usuarioId)).withRel(SALDO));
        }
        if (sesion.esAdmin()) {
            modelo.add(linkTo(methodOn(RecompensaController.class).eliminarRecompensa(id)).withRel(ELIMINAR)
                    .withTitle("DELETE: eliminar el movimiento"));
        }
        return modelo;
    }
}
