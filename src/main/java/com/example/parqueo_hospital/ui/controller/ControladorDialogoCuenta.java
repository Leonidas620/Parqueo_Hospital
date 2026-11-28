package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Rol;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

public class ControladorDialogoCuenta extends ControladorDialogo {
    private static final String CONTRASENA_POR_DEFECTO = "1234";

    @FXML private TextField txtNombre;
    @FXML private TextField txtUsuario;
    @FXML private ComboBox<Rol> cmbRol;

    @FXML
    private void initialize() {
        cmbRol.getItems().setAll(Rol.PARKER, Rol.ADMIN);
        cmbRol.setValue(Rol.PARKER);
        Platform.runLater(txtNombre::requestFocus);
    }

    @FXML
    private void confirmar() {
        Dialogos.ejecutar(() -> {
            Sesion.parqueo().crearCuenta(txtNombre.getText(), txtUsuario.getText(), CONTRASENA_POR_DEFECTO, cmbRol.getValue());
            completar("Cuenta creada. La contraseña inicial es " + CONTRASENA_POR_DEFECTO + ".");
        });
    }
}
