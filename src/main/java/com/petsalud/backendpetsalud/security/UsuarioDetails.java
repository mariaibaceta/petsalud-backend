package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Adaptador entre la entidad {@link Usuario} y Spring Security.
 * Solo conserva los datos necesarios para autenticar y autorizar (id, email, hash y rol):
 * no mantiene referencia a la entidad JPA para no arrastrar relaciones ni datos personales.
 */
public class UsuarioDetails implements UserDetails {

    /** Identificador del usuario, con el que {@code @authz} verifica la propiedad. */
    private final Long id;

    /** Correo, que es el nombre de usuario y el {@code sub} del JWT. */
    private final String email;

    /** Hash BCrypt de la contraseña; nunca la contraseña en claro. */
    private final String passwordHash;

    /** Rol vigente, leído de la base de datos en cada solicitud. */
    private final Rol rol;

    /**
     * Copia de la entidad solo los datos de seguridad.
     *
     * @param usuario entidad cargada desde la base de datos
     */
    public UsuarioDetails(Usuario usuario) {
        this.id = usuario.getId();
        this.email = usuario.getEmail();
        this.passwordHash = usuario.getPassword();
        this.rol = usuario.getRol();
    }

    /**
     * Identificador del usuario autenticado.
     *
     * @return id del usuario
     */
    public Long getId() {
        return id;
    }

    /**
     * Rol del usuario autenticado.
     *
     * @return rol vigente
     */
    public Rol getRol() {
        return rol;
    }

    /** Autoridad con prefijo ROLE_ para que funcionen hasRole('...') y @PreAuthorize("hasRole('...')"). */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    /** Hash BCrypt que usa el login para comparar la contraseña. */
    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** Correo del usuario, que actúa como nombre de usuario. */
    @Override
    public String getUsername() {
        return email;
    }
}
