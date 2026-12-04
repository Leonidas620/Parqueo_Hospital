package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.ParqueadorServicios;
import com.example.parqueo_hospital.structures.ColaParqueadores;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Formatos;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.List;

/** Ventana con los parqueadores del mes ordenados por cantidad de servicios. */
public class ControladorDialogoRankingParqueadores extends ControladorDialogo {
    private record FilaRanking(int posicion, String parqueador, int servicios) { }

    @FXML private Label lblPeriodo;
    @FXML private TableView<FilaRanking> tabla;
    @FXML private TableColumn<FilaRanking, String> colPosicion;
    @FXML private TableColumn<FilaRanking, String> colParqueador;
    @FXML private TableColumn<FilaRanking, String> colServicios;

    @FXML
    private void initialize() {
        Columnas.texto(colPosicion, fila -> String.valueOf(fila.posicion()));
        Columnas.texto(colParqueador, FilaRanking::parqueador);
        Columnas.texto(colServicios, fila -> String.valueOf(fila.servicios()));
        tabla.setPlaceholder(new Label("No hay servicios registrados en ese mes"));
    }

    public void establecerResultados(ColaParqueadores ranking, int mes, int anio) {
        lblPeriodo.setText("Mejores parqueadores de " + Formatos.nombreMes(mes) + " " + anio);
        List<ParqueadorServicios> parqueadores = ranking.aLista();
        List<FilaRanking> filas = new ArrayList<>(parqueadores.size());
        for (int i = 0; i < parqueadores.size(); i++) {
            ParqueadorServicios parqueador = parqueadores.get(i);
            filas.add(new FilaRanking(i + 1, parqueador.nombre(), parqueador.servicios()));
        }
        tabla.setItems(FXCollections.observableArrayList(filas));
    }
}
