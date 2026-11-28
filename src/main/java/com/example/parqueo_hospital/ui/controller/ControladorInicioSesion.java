package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Cuenta;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Navegador;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class ControladorInicioSesion {
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtContrasena;

    @FXML
    private void initialize() {
        Platform.runLater(txtUsuario::requestFocus);
    }

    @FXML
    private void iniciarSesion() {
        Dialogos.ejecutar(() -> {
            String usuario = txtUsuario.getText().trim();
            if (usuario.isEmpty() || txtContrasena.getText().isEmpty()) {
                throw new IllegalArgumentException("Escriba su usuario y su contraseña.");
            }
            Cuenta cuenta = Sesion.parqueo().iniciarSesion(usuario, txtContrasena.getText().toCharArray())
                    .orElseThrow(() -> new IllegalArgumentException("Usuario o contraseña incorrectos."));
            Sesion.establecerCuenta(cuenta);
            // El administrador no abre turno; el parqueador abre uno (o retoma el que dejó abierto).
            Sesion.establecerTurno(Sesion.esAdministrador() ? null : Sesion.parqueo().abrirTurno(cuenta));
            Navegador.mostrarPrincipal();
        });
    }
}
