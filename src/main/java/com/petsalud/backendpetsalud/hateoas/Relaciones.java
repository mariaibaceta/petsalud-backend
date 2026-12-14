package com.petsalud.backendpetsalud.hateoas;

/**
 * Glosario de relaciones de enlace: en español, minúsculas y kebab-case. Un mismo nombre significa siempre lo mismo
 * ("citas" es la colección completa; "citas-mascota", las de una mascota). self, first, prev, next y last son de IANA.
 */
public final class Relaciones {

    // Navegación (GET)
    public static final String API = "api";
    public static final String USUARIOS = "usuarios";
    public static final String USUARIO = "usuario";
    public static final String PROPIETARIO = "propietario";
    public static final String VETERINARIO = "veterinario";
    public static final String CLIENTE = "cliente";
    public static final String MASCOTA = "mascota";
    public static final String MASCOTAS_PROPIETARIO = "mascotas-propietario";
    public static final String CITAS = "citas";
    public static final String CITAS_MASCOTA = "citas-mascota";
    public static final String EXPEDIENTES = "expedientes";
    public static final String EXPEDIENTES_MASCOTA = "expedientes-mascota";
    public static final String PRODUCTO = "producto";
    public static final String PRODUCTOS = "productos";
    public static final String CATEGORIA = "categoria";
    public static final String STOCK_BAJO = "stock-bajo";
    public static final String VENTAS = "ventas";
    public static final String VENTAS_CLIENTE = "ventas-cliente";
    public static final String RECOMPENSAS_USUARIO = "recompensas-usuario";
    public static final String SALDO = "saldo";
    public static final String NOTIFICACIONES_USUARIO = "notificaciones-usuario";
    public static final String NO_LEIDAS = "no-leidas";

    // Acciones (el título del enlace indica el método HTTP)
    public static final String LOGIN = "login";
    public static final String CREAR = "crear";
    public static final String ACTUALIZAR = "actualizar";
    public static final String ELIMINAR = "eliminar";
    public static final String AGENDAR_CITA = "agendar-cita";
    public static final String COMPLETAR = "completar";
    public static final String CANCELAR = "cancelar";
    public static final String CANJEAR = "canjear";
    public static final String MARCAR_LEIDA = "marcar-leida";
    public static final String CAMBIAR_ROL = "cambiar-rol";

    private Relaciones() {
    }
}
