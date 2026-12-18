package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Mascota;

import java.util.List;
import java.util.Optional;

/** Casos de uso de las mascotas: registro con su propietario, actualización y eliminación sin perder el historial. */
public interface MascotaService {
    /**
     * Registra una mascota y la asigna a su propietario.
     *
     * @param mascota datos de la mascota
     * @param propietarioId usuario dueño
     * @return la mascota guardada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si el propietario no existe
     */
    Mascota registrarMascota(Mascota mascota, Long propietarioId);

    /**
     * Busca una mascota.
     *
     * @param id identificador de la mascota
     * @return la mascota, o vacío si no existe
     */
    Optional<Mascota> obtenerMascotaPorId(Long id);

    /**
     * Reemplaza nombre, especie, raza, fecha de nacimiento y sexo; el propietario no cambia.
     *
     * @param id identificador de la mascota
     * @param mascotaActualizada nuevos datos
     * @return la mascota actualizada
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la mascota no existe
     */
    Mascota actualizarMascota(Long id, Mascota mascotaActualizada);

    /**
     * Elimina una mascota sin historial clínico (D5).
     *
     * @param id identificador de la mascota
     * @throws com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException si la mascota no existe
     * @throws com.petsalud.backendpetsalud.exception.ReglaNegocioException si la mascota tiene citas o expedientes
     */
    void eliminarMascota(Long id);

    /**
     * Lista las mascotas de un usuario.
     *
     * @param propietarioId usuario dueño
     * @return mascotas del usuario
     */
    List<Mascota> listarMascotasPorPropietario(Long propietarioId);
}
