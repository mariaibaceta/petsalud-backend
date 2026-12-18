package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.dto.UsuarioDtos.ActualizarUsuarioRequest;
import com.petsalud.backendpetsalud.dto.UsuarioDtos.RegistroRequest;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;

import java.util.List;
import java.util.Optional;

/** Casos de uso de los usuarios: registro público, perfil, asignación de roles y eliminación. */
public interface UsuarioService {
    /**
     * Registra un cliente con la contraseña en BCrypt y el rol forzado a CLIENTE.
     *
     * @param solicitud datos del registro
     * @return el usuario guardado
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si el correo ya está registrado
     */
    Usuario registrarUsuario(RegistroRequest solicitud);

    /**
     * Busca un usuario.
     *
     * @param id identificador del usuario
     * @return el usuario, o vacío si no existe
     */
    Optional<Usuario> obtenerUsuarioPorId(Long id);

    /**
     * Busca un usuario por correo, sin distinguir mayúsculas.
     *
     * @param email correo del usuario
     * @return el usuario, o vacío si no existe
     */
    Optional<Usuario> obtenerUsuarioPorEmail(String email);

    /**
     * Actualiza los datos personales; el correo, la contraseña y el rol no cambian.
     *
     * @param id identificador del usuario
     * @param solicitud nuevos datos personales
     * @return el usuario actualizado
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario no existe
     */
    Usuario actualizarUsuario(Long id, ActualizarUsuarioRequest solicitud);

    /**
     * Asigna un rol a un usuario.
     *
     * @param id identificador del usuario
     * @param nuevoRol rol que se asigna
     * @param idSolicitante administrador que hace el cambio
     * @return el usuario actualizado
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si el administrador intenta cambiar su propio rol
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario no existe
     */
    Usuario cambiarRol(Long id, Rol nuevoRol, Long idSolicitante);

    /**
     * Elimina un usuario.
     *
     * @param id identificador del usuario
     * @param idSolicitante administrador que lo elimina
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si el administrador intenta eliminar su propia cuenta
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario no existe
     */
    void eliminarUsuario(Long id, Long idSolicitante);

    /**
     * Lista todos los usuarios.
     *
     * @return usuarios registrados
     */
    List<Usuario> listarUsuarios();
}
