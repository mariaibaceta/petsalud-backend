package com.petsalud.backendpetsalud.hateoas;

/**
 * Glosario de relaciones de enlace: en español, minúsculas y kebab-case. Un mismo nombre significa siempre lo mismo
 * ("citas" es la colección completa; "citas-mascota", las de una mascota). self, first, prev, next y last son de IANA.
 */
public final class Relaciones {

    // Navegación (GET)
    /** Punto de entrada de la API ({@code GET /api}). */
    public static final String API = "api";

    /** Colección completa de usuarios (solo personal). */
    public static final String USUARIOS = "usuarios";

    /** Usuario relacionado: el autenticado, el destinatario o el dueño de los puntos. */
    public static final String USUARIO = "usuario";

    /** Dueño de una mascota. */
    public static final String PROPIETARIO = "propietario";

    /** Veterinario que atiende una cita o registra un expediente. */
    public static final String VETERINARIO = "veterinario";

    /** Cliente que hizo una compra. */
    public static final String CLIENTE = "cliente";

    /** Mascota relacionada. */
    public static final String MASCOTA = "mascota";

    /** Mascotas de un usuario. */
    public static final String MASCOTAS_PROPIETARIO = "mascotas-propietario";

    /** Colección completa de citas (solo personal). */
    public static final String CITAS = "citas";

    /** Citas de una mascota. */
    public static final String CITAS_MASCOTA = "citas-mascota";

    /** Colección completa de expedientes (solo personal). */
    public static final String EXPEDIENTES = "expedientes";

    /** Historial clínico de una mascota. */
    public static final String EXPEDIENTES_MASCOTA = "expedientes-mascota";

    /** Producto vendido en una línea de venta. */
    public static final String PRODUCTO = "producto";

    /** Catálogo completo de productos. */
    public static final String PRODUCTOS = "productos";

    /** Productos de la misma categoría. */
    public static final String CATEGORIA = "categoria";

    /** Productos con stock bajo (solo personal). */
    public static final String STOCK_BAJO = "stock-bajo";

    /** Reporte de todas las ventas (solo ADMIN). */
    public static final String VENTAS = "ventas";

    /** Compras de un cliente. */
    public static final String VENTAS_CLIENTE = "ventas-cliente";

    /** Movimientos de puntos de un cliente. */
    public static final String RECOMPENSAS_USUARIO = "recompensas-usuario";

    /** Saldo de puntos de un cliente. */
    public static final String SALDO = "saldo";

    /** Notificaciones de un usuario. */
    public static final String NOTIFICACIONES_USUARIO = "notificaciones-usuario";

    /** Notificaciones no leídas de un usuario. */
    public static final String NO_LEIDAS = "no-leidas";

    // Acciones (el título del enlace indica el método HTTP)
    /** Iniciar sesión (POST). */
    public static final String LOGIN = "login";

    /** Crear un elemento de la colección (POST). */
    public static final String CREAR = "crear";

    /** Actualizar el recurso (PUT). */
    public static final String ACTUALIZAR = "actualizar";

    /** Eliminar el recurso (DELETE). */
    public static final String ELIMINAR = "eliminar";

    /** Agendar una cita para la mascota (POST). */
    public static final String AGENDAR_CITA = "agendar-cita";

    /** Marcar la cita como completada (PUT). */
    public static final String COMPLETAR = "completar";

    /** Cancelar la cita sin borrarla (DELETE). */
    public static final String CANCELAR = "cancelar";

    /** Canjear puntos (POST). */
    public static final String CANJEAR = "canjear";

    /** Marcar la notificación como leída (PUT). */
    public static final String MARCAR_LEIDA = "marcar-leida";

    /** Asignar un rol al usuario (PUT, solo ADMIN). */
    public static final String CAMBIAR_ROL = "cambiar-rol";

    private Relaciones() {
    }
}
