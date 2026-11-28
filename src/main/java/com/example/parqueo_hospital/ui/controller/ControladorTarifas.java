package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Tarifas;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.fxml.FXML;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;

public class ControladorTarifas {
    @FXML private Spinner<Double> spnAuto;
    @FXML private Spinner<Double> spnMoto;
    @FXML private Spinner<Double> spnNocturna;

    @FXML
    private void initialize() {
        Dialogos.ejecutar(() -> {
            Tarifas tarifas = Sesion.parqueo().tarifas();
            configurar(spnAuto, tarifas.tarifaAutoHora());
            configurar(spnMoto, tarifas.tarifaMotoHora());
            configurar(spnNocturna, tarifas.tarifaNocturnaHora());
        });
    }

    @FXML
    private void guardar() {
        Dialogos.ejecutar(() -> {
            spnAuto.commitValue();
            spnMoto.commitValue();
            spnNocturna.commitValue();
            Sesion.parqueo().actualizarTarifas(spnAuto.getValue(), spnMoto.getValue(), spnNocturna.getValue());
            Dialogos.informar("Las tarifas se actualizaron correctamente.");
        });
    }

    private void configurar(Spinner<Double> spinner, double valor) {
        spinner.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(0, 100000, valor, 5));
    }
}
