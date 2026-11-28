package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Capacidad;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.fxml.FXML;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;

public class ControladorCapacidad {
    @FXML private Spinner<Integer> spnAutos;
    @FXML private Spinner<Integer> spnMotos;

    @FXML
    private void initialize() {
        Capacidad capacidad = Sesion.parqueo().capacidad();
        configurar(spnAutos, capacidad.autos());
        configurar(spnMotos, capacidad.motos());
    }

    @FXML
    private void guardar() {
        Dialogos.ejecutar(() -> {
            spnAutos.commitValue();
            spnMotos.commitValue();
            Sesion.parqueo().actualizarCapacidad(spnAutos.getValue(), spnMotos.getValue());
            Dialogos.informar("La capacidad se actualizó correctamente.");
        });
    }

    private void configurar(Spinner<Integer> spinner, int valor) {
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 1000, valor, 1));
    }
}
