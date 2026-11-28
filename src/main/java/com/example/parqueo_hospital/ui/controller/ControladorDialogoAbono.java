package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

import java.time.LocalDate;
import java.util.Locale;

/** Cualquier chapa válida puede abonarse: no necesita haber entrado antes al parqueo. */
public class ControladorDialogoAbono extends ControladorDialogo {
    @FXML private TextField txtChapa;
    @FXML private ComboBox<String> cmbMes;
    @FXML private Spinner<Integer> spnAnio;
    @FXML private TextField txtImporte;

    @FXML
    private void initialize() {
        LocalDate hoy = LocalDate.now();
        for (int mes = 1; mes <= 12; mes++) cmbMes.getItems().add(ControladorAbonos.nombreMes(mes));
        cmbMes.getSelectionModel().select(hoy.getMonthValue() - 1);
        spnAnio.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                hoy.getYear(), hoy.getYear() + 5, hoy.getYear()));
        txtChapa.setTextFormatter(new TextFormatter<String>(cambio -> {
            cambio.setText(cambio.getText().toUpperCase(Locale.ROOT));
            return cambio.getControlNewText().length() <= 7 ? cambio : null;
        }));
        Platform.runLater(txtChapa::requestFocus);
    }

    @FXML
    private void confirmar() {
        Dialogos.ejecutar(() -> {
            spnAnio.commitValue();
            double importe;
            try {
                importe = Double.parseDouble(txtImporte.getText().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("El importe debe ser un número (por ejemplo 500 o 500.50).");
            }
            if (importe < 0) throw new IllegalArgumentException("El importe no puede ser negativo.");
            Sesion.parqueo().crearAbono(txtChapa.getText(), cmbMes.getSelectionModel().getSelectedIndex() + 1,
                    spnAnio.getValue(), importe);
            completar("Abono registrado con éxito.");
        });
    }
}
