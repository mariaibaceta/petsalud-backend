package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Notificacion;

import java.util.List;
import java.util.Optional;

/** Casos de uso de las notificaciones: envío, consulta, lectura y eliminación. */
public interface NotificacionService {
    /**
     * Envía una notificación no leída con la fecha actual.
     *
     * @param usuarioId destinatario
     * @param notificacion mensaje y tipo
     * @return la notificación guardada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el usuario no existe
     */
    Notificacion enviarNotificacion(Long usuarioId, Notificacion notificacion);

    /**
     * Busca una notificación.
     *
     * @param id identificador de la notificación
     * @return la notificación, o vacío si no existe
     */
    Optional<Notificacion> obtenerNotificacionPorId(Long id);

    /**
     * Lista las notificaciones de un usuario.
     *
     * @param usuarioId destinatario
     * @return notificaciones leídas y no leídas
     */
    List<Notificacion> listarNotificacionesPorUsuario(Long usuarioId);

    /**
     * Lista las notificaciones no leídas de un usuario.
     *
     * @param usuarioId destinatario
     * @return notificaciones no leídas
     */
    List<Notificacion> listarNotificacionesNoLeidas(Long usuarioId);

    /**
     * Marca una notificación como leída.
     *
     * @param id identificador de la notificación
     * @return la notificación actualizada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la notificación no existe
     */
    Notificacion marcarComoLeida(Long id);

    /**
     * Elimina una notificación.
     *
     * @param id identificador de la notificación
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la notificación no existe
     */
    void eliminarNotificacion(Long id);
}
