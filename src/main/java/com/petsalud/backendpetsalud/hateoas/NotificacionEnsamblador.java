package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.ELIMINAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.MARCAR_LEIDA;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.NOTIFICACIONES_USUARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.NO_LEIDAS;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.USUARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.VETERINARIO;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.NotificacionDtos.NotificacionResponse;
import com.petsalud.backendpetsalud.entity.Notificacion;

/** Notificación con enlaces al destinatario y a las acciones que puede usar quien la consulta. */
@Component
public class NotificacionEnsamblador implements RepresentationModelAssembler<Notificacion, EntityModel<NotificacionResponse>> {

    private final SesionActual sesion;

    /** Crea el ensamblador con el acceso a la sesión actual, que decide qué enlaces mostrar. */
    public NotificacionEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Convierte la notificación en un modelo HAL. Marcar como leída solo se ofrece si aún no lo está.
     *
     * @param notificacion entidad que se representa
     * @return modelo con los enlaces que corresponden
     */
    @Override
    public EntityModel<NotificacionResponse> toModel(Notificacion notificacion) {
        Long id = notificacion.getId();
        EntityModel<NotificacionResponse> modelo = EntityModel.of(NotificacionResponse.de(notificacion),
                linkTo(methodOn(NotificacionController.class).obtenerNotificacionPorId(id)).withSelfRel());
        if (notificacion.getUsuario() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            modelo.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel(USUARIO),
                    linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId))
                            .withRel(NOTIFICACIONES_USUARIO),
                    linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId))
                            .withRel(NO_LEIDAS));
        }
        // Un VETERINARIO puede leerla, pero solo el destinatario o un ADMIN la modifican
        if (sesion.esAdmin() || sesion.es(notificacion.getUsuario())) {
            if (!Boolean.TRUE.equals(notificacion.getLeida())) {
                modelo.add(linkTo(methodOn(NotificacionController.class).marcarComoLeida(id)).withRel(MARCAR_LEIDA)
                        .withTitle("PUT: marcar como leída"));
            }
            modelo.add(linkTo(methodOn(NotificacionController.class).eliminarNotificacion(id)).withRel(ELIMINAR)
                    .withTitle("DELETE: eliminar la notificación"));
        }
        return modelo;
    }
}
