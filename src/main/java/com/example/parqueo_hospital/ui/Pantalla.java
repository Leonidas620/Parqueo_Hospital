package com.example.parqueo_hospital.ui;

/** Pantallas que se cargan en el centro de la ventana principal. */
public enum Pantalla {
    PRESENTES("Registro de Vehículos Presentes", "Presentes.fxml"),
    SERVICIOS("Registro de Servicios", "Servicios.fxml"),
    TURNOS("Registro de Turnos", "Turnos.fxml"),
    VEHICULOS("Registro de Vehículos Globales", "Vehiculos.fxml"),
    ABONOS("Gestión de Abonos", "Abonos.fxml"),
    TARIFAS("Gestión de Tarifas", "Tarifas.fxml"),
    CAPACIDAD("Gestión de Capacidad", "Capacidad.fxml"),
    CUENTAS("Gestión de Cuentas", "Cuentas.fxml"),
    MI_CUENTA("Mi Cuenta", "MiCuenta.fxml");

    private final String titulo;
    private final String fxml;

    Pantalla(String titulo, String fxml) {
        this.titulo = titulo;
        this.fxml = fxml;
    }

    public String titulo() {
        return titulo;
    }

    public String fxml() {
        return fxml;
    }

    /** Primera pantalla después de iniciar sesión. */
    public static Pantalla inicio() {
        return Sesion.esAdministrador() ? TURNOS : PRESENTES;
    }
}
