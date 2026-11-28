package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Cuenta;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Navegador;
import com.example.parqueo_hospital.ui.Pantalla;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;

public class ControladorMiCuenta {
    @FXML private Label lblUsuario;
    @FXML private PasswordField txtActual;
    @FXML private PasswordField txtNueva;
    @FXML private PasswordField txtConfirmar;

    @FXML
    private void initialize() {
        lblUsuario.setText("Usuario: " + Sesion.cuenta().usuario());
    }

    @FXML
    private void cambiarContrasena() {
        Dialogos.ejecutar(() -> {
            if (!txtNueva.getText().equals(txtConfirmar.getText())) {
                throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
            }
            Cuenta actualizada = Sesion.parqueo().cambiarContrasena(Sesion.cuenta(), txtActual.getText(), txtNueva.getText());
            Sesion.establecerCuenta(actualizada);
            Dialogos.informar("La contraseña se cambió correctamente.");
            Navegador.mostrar(Pantalla.inicio());
        });
    }
}
