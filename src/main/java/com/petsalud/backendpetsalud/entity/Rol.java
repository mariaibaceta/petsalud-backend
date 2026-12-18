package com.petsalud.backendpetsalud.entity;

/**
 * Roles exigidos por el caso Clínica PetSalud.
 * <ul>
 *   <li>CLIENTE: dueño de mascotas; solo accede a sus propios datos.</li>
 *   <li>VETERINARIO: personal clínico; atiende citas, registra expedientes y gestiona la operación diaria.</li>
 *   <li>ADMIN: administración; reportes, eliminaciones y asignación de roles.</li>
 * </ul>
 * Spring Security los expone como autoridades con prefijo {@code ROLE_} (p. ej. {@code ROLE_ADMIN}).
 */
public enum Rol {
    /** Dueño de mascotas; solo accede a sus propios datos. */
    CLIENTE,
    /** Personal clínico; atiende citas y registra expedientes. */
    VETERINARIO,
    /** Administración; reportes, eliminaciones y asignación de roles. */
    ADMIN
}
