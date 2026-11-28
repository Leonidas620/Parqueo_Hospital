package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.TipoVehiculo;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

import java.util.Locale;

public class ControladorDialogoEntrada extends ControladorDialogo {
    @FXML private TextField txtChapa;
    @FXML private ComboBox<TipoVehiculo> cmbTipo;
    @FXML private TextField txtColor;
    @FXML private TextField txtMarca;
    @FXML private TextField txtPropietario;
    @FXML private TextField txtTelefono;

    @FXML
    private void initialize() {
        cmbTipo.getItems().setAll(TipoVehiculo.values());
        cmbTipo.setValue(TipoVehiculo.AUTO);
        // La chapa se escribe siempre en mayúsculas y con un máximo de 7 caracteres.
        txtChapa.setTextFormatter(new TextFormatter<String>(cambio -> {
            cambio.setText(cambio.getText().toUpperCase(Locale.ROOT));
            return cambio.getControlNewText().length() <= 7 ? cambio : null;
        }));
        Platform.runLater(txtChapa::requestFocus);
    }

    @FXML
    private void confirmar() {
        Dialogos.ejecutar(() -> {
            Sesion.parqueo().registrarEntrada(txtChapa.getText(), cmbTipo.getValue(), txtColor.getText(),
                    txtMarca.getText(), txtPropietario.getText(), txtTelefono.getText(), Sesion.turno());
            completar("Vehículo agregado con éxito.");
        });
    }
}
