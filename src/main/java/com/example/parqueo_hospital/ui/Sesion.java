package com.example.parqueo_hospital.ui;

import com.example.parqueo_hospital.model.Cuenta;
import com.example.parqueo_hospital.model.Rol;
import com.example.parqueo_hospital.model.Turno;
import com.example.parqueo_hospital.service.ServicioParqueo;

/** Estado de la aplicación mientras hay un usuario autenticado. */
public final class Sesion {
    private static ServicioParqueo parqueo;
    private static Cuenta cuenta;
    private static Turno turno;

    private Sesion() { }

    public static void iniciar(ServicioParqueo servicio) {
        parqueo = servicio;
    }

    public static ServicioParqueo parqueo() {
        return parqueo;
    }

    public static Cuenta cuenta() {
        return cuenta;
    }

    public static void establecerCuenta(Cuenta valor) {
        cuenta = valor;
    }

    /** Turno del parqueador; null para el administrador. Puede estar cerrado (modo consulta). */
    public static Turno turno() {
        return turno;
    }

    public static void establecerTurno(Turno valor) {
        turno = valor;
    }

    public static boolean esAdministrador() {
        return cuenta != null && cuenta.rol() == Rol.ADMIN;
    }

    public static boolean turnoAbierto() {
        return turno != null && turno.finalizadoEn() == null;
    }

    public static void limpiar() {
        cuenta = null;
        turno = null;
    }
}
