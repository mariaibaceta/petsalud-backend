package com.petsalud.backendpetsalud.hateoas;

import static com.petsalud.backendpetsalud.hateoas.Relaciones.ACTUALIZAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.CAMBIAR_ROL;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.ELIMINAR;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.LOGIN;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.MASCOTAS_PROPIETARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.NOTIFICACIONES_USUARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.RECOMPENSAS_USUARIO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.SALDO;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.USUARIOS;
import static com.petsalud.backendpetsalud.hateoas.Relaciones.VENTAS_CLIENTE;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.controller.AuthController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.dto.UsuarioDtos.UsuarioResponse;
import com.petsalud.backendpetsalud.entity.Usuario;

/** Usuario con enlaces a sus mascotas, ventas, recompensas y notificaciones. */
@Component
public class UsuarioEnsamblador implements RepresentationModelAssembler<Usuario, EntityModel<UsuarioResponse>> {

    private final SesionActual sesion;

    /** Crea el ensamblador con el acceso a la sesión actual, que decide qué enlaces mostrar. */
    public UsuarioEnsamblador(SesionActual sesion) {
        this.sesion = sesion;
    }

    /**
     * Convierte el usuario en un modelo HAL. Sin sesión (recién registrado) solo ofrece el login; con sesión, los
     * enlaces a sus datos y las acciones que el rol permite.
     *
     * @param usuario entidad que se representa
     * @return modelo con los enlaces que corresponden
     */
    @Override
    public EntityModel<UsuarioResponse> toModel(Usuario usuario) {
        Long id = usuario.getId();
        EntityModel<UsuarioResponse> modelo = EntityModel.of(UsuarioResponse.de(usuario),
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(id)).withSelfRel());
        if (!sesion.autenticado()) {
            // Recién registrado y sin token: lo único que puede hacer es iniciar sesión
            return modelo.add(linkTo(methodOn(AuthController.class).login(null, null)).withRel(LOGIN)
                    .withTitle("POST: iniciar sesión"));
        }
        modelo.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id)).withRel(MASCOTAS_PROPIETARIO),
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(id)).withRel(VENTAS_CLIENTE),
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(id)).withRel(RECOMPENSAS_USUARIO),
                linkTo(methodOn(RecompensaController.class).obtenerSaldo(id)).withRel(SALDO),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(id))
                        .withRel(NOTIFICACIONES_USUARIO));
        if (sesion.esPersonal()) {
            modelo.add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel(USUARIOS));
        }
        if (sesion.esAdmin() || sesion.es(id)) {
            modelo.add(linkTo(methodOn(UsuarioController.class).actualizarUsuario(id, null)).withRel(ACTUALIZAR)
                    .withTitle("PUT: actualizar los datos personales"));
        }
        // Un administrador no puede cambiar su propio rol ni eliminarse
        if (sesion.esAdmin() && !sesion.es(id)) {
            modelo.add(linkTo(methodOn(UsuarioController.class).cambiarRol(id, null, null, null)).withRel(CAMBIAR_ROL)
                            .withTitle("PUT: asignar un rol"),
                    linkTo(methodOn(UsuarioController.class).eliminarUsuario(id, null, null)).withRel(ELIMINAR)
                            .withTitle("DELETE: eliminar el usuario (solo si no tiene historial)"));
        }
        return modelo;
    }
}
