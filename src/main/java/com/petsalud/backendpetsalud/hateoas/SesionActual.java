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

    public boolean esAdmin() {
        return rol() == Rol.ADMIN;
    }

    /** Personal de la clínica: VETERINARIO o ADMIN. */
    public boolean esPersonal() {
        return rol() == Rol.ADMIN || rol() == Rol.VETERINARIO;
    }

    public boolean es(Usuario usuario) {
        return usuario != null && es(usuario.getId());
    }

    public boolean es(Long usuarioId) {
        UsuarioDetails actual = usuario();
        return actual != null && actual.getId().equals(usuarioId);
    }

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
