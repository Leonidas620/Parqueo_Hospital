package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.structures.ColaParqueadores;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;

import java.time.LocalDate;

/** Pide el mes y el año para consultar los parqueadores con más servicios. */
public class ControladorDialogoMejoresParqueadores extends ControladorDialogo {
    @FXML private ComboBox<String> cmbMes;
    @FXML private Spinner<Integer> spnAnio;

    @FXML
    private void initialize() {
        LocalDate hoy = LocalDate.now();
        for (int mes = 1; mes <= 12; mes++) cmbMes.getItems().add(Formatos.nombreMes(mes));
        cmbMes.getSelectionModel().select(hoy.getMonthValue() - 1);
        spnAnio.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                2000, hoy.getYear(), hoy.getYear()));
    }

    @FXML
    private void confirmar() {
        Dialogos.ejecutar(() -> {
            spnAnio.commitValue();
            int mes = cmbMes.getSelectionModel().getSelectedIndex() + 1;
            int anio = spnAnio.getValue();
            ColaParqueadores ranking = Sesion.parqueo().mejoresParqueadores(mes, anio);
            // Cierra este formulario y muestra la ventana con el resultado.
            cancelar();
            Dialogos.mostrarFormulario("Mejores Parqueadores - " + Formatos.nombreMes(mes) + " " + anio,
                    "DialogoRankingParqueadores.fxml",
                    (ControladorDialogoRankingParqueadores controlador) ->
                            controlador.establecerResultados(ranking, mes, anio),
                    () -> { });
        });
    }
}
