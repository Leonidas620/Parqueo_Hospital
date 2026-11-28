package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;

public class ControladorDialogoEliminarAbono extends ControladorDialogo {
    @FXML private TextField txtCodigo;

    @FXML
    private void initialize() {
        Platform.runLater(txtCodigo::requestFocus);
    }

    /** Si había un abono seleccionado en la tabla, su código llega ya escrito. */
    public void establecerCodigo(long codigo) {
        txtCodigo.setText(String.valueOf(codigo));
    }

    @FXML
    private void confirmar() {
        Dialogos.ejecutar(() -> {
            long codigo;
            try {
                codigo = Long.parseLong(txtCodigo.getText().trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Escriba el código del abono (solo números).");
            }
            Sesion.parqueo().eliminarAbono(codigo);
            completar("Abono eliminado.");
        });
    }
}
