package com.petsalud.backendpetsalud.hateoas;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.UsuarioDetails;

/**
 * Datos del usuario autenticado para decidir qué enlaces mostrar. No autoriza nada: la seguridad sigue en
 * SecurityConfig y {@code @PreAuthorize}; aquí solo se evita ofrecer enlaces que responderían 403.
 */
@Component
public class SesionActual {

    /**
     * Indica si el usuario autenticado es ADMIN.
     *
     * @return true si tiene rol ADMIN
     */
    public boolean esAdmin() {
        return rol() == Rol.ADMIN;
    }

    /** Personal de la clínica: VETERINARIO o ADMIN. */
    public boolean esPersonal() {
        return rol() == Rol.ADMIN || rol() == Rol.VETERINARIO;
    }

    /**
     * Indica si el usuario dado es el autenticado; sirve para ofrecer acciones al dueño de un recurso.
     *
     * @param usuario usuario que se compara; puede ser null
     * @return true si es el mismo usuario
     */
    public boolean es(Usuario usuario) {
        return usuario != null && es(usuario.getId());
    }

    /**
     * Indica si el identificador corresponde al usuario autenticado.
     *
     * @param usuarioId identificador que se compara
     * @return true si es el mismo usuario
     */
    public boolean es(Long usuarioId) {
        UsuarioDetails actual = usuario();
        return actual != null && actual.getId().equals(usuarioId);
    }

    /**
     * Indica si hay un usuario autenticado; es falso, por ejemplo, en el registro público.
     *
     * @return true si la solicitud trae un JWT válido
     */
    public boolean autenticado() {
        return usuario() != null;
    }

    private Rol rol() {
        UsuarioDetails actual = usuario();
        return actual == null ? null : actual.getRol();
    }

    private static UsuarioDetails usuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UsuarioDetails u ? u : null;
    }
}
