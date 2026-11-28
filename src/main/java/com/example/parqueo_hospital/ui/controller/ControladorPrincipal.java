package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Navegador;
import com.example.parqueo_hospital.ui.Pantalla;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.BorderPane;

/** Ventana principal: menú de navegación según el rol y área central intercambiable. */
public class ControladorPrincipal {
    @FXML private BorderPane raiz;
    @FXML private Label lblTitulo;
    @FXML private Label lblUsuario;
    @FXML private MenuItem miPresentes;
    @FXML private MenuItem miServicios;
    @FXML private MenuItem miTurnos;
    @FXML private MenuItem miVehiculos;
    @FXML private MenuItem miAbonos;
    @FXML private MenuItem miTarifas;
    @FXML private MenuItem miCapacidad;
    @FXML private MenuItem miCuentas;

    @FXML
    private void initialize() {
        Navegador.registrarPrincipal(this);
        boolean administrador = Sesion.esAdministrador();
        // Cada rol ve solo lo que puede usar.
        miPresentes.setVisible(!administrador);
        miServicios.setVisible(administrador);
        miTurnos.setVisible(administrador);
        miVehiculos.setVisible(administrador);
        miAbonos.setVisible(administrador);
        miTarifas.setVisible(administrador);
        miCapacidad.setVisible(administrador);
        miCuentas.setVisible(administrador);
        lblUsuario.setText(Sesion.cuenta().nombreParqueador() + (administrador ? " · Administrador" : " · Parqueador"));
    }

    public void establecerContenido(Node contenido, Pantalla pantalla) {
        raiz.setCenter(contenido);
        lblTitulo.setText(pantalla.titulo());
    }

    @FXML private void mostrarPresentes() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.PRESENTES)); }
    @FXML private void mostrarServicios() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.SERVICIOS)); }
    @FXML private void mostrarTurnos() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.TURNOS)); }
    @FXML private void mostrarVehiculos() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.VEHICULOS)); }
    @FXML private void mostrarAbonos() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.ABONOS)); }
    @FXML private void mostrarTarifas() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.TARIFAS)); }
    @FXML private void mostrarCapacidad() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.CAPACIDAD)); }
    @FXML private void mostrarCuentas() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.CUENTAS)); }
    @FXML private void mostrarMiCuenta() { Dialogos.ejecutar(() -> Navegador.mostrar(Pantalla.MI_CUENTA)); }

    /**
     * El parqueador solo puede cerrar sesión cuadrando su turno; el administrador recibe una
     * advertencia si todavía no cuadró el día.
     */
    @FXML
    private void cerrarSesion() {
        if (Sesion.esAdministrador()) {
            boolean diaCuadrado;
            try {
                diaCuadrado = Sesion.parqueo().estaCerradoHoy();
            } catch (ExcepcionParqueo e) {
                Dialogos.avisar(e.getMessage());
                return;
            }
            if (!diaCuadrado && !Dialogos.confirmar("Cerrar sesión",
                    "¿Está seguro de que quiere cerrar su sesión sin cuadrar el día?", "Cerrar sesión", "Cancelar")) {
                return;
            }
        } else if (Sesion.turnoAbierto()) {
            Dialogos.avisar("Para cerrar sesión debe primero cuadrar su turno.");
            return;
        }
        Navegador.cerrarSesion();
    }
}
