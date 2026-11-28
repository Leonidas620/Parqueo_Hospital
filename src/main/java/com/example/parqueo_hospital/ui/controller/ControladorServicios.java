package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.Locale;

public class ControladorServicios {
    @FXML private TextField txtChapa;
    @FXML private TextField txtParqueador;
    @FXML private TableView<RegistroServicioParqueo> tabla;
    @FXML private TableColumn<RegistroServicioParqueo, String> colId;
    @FXML private TableColumn<RegistroServicioParqueo, String> colChapa;
    @FXML private TableColumn<RegistroServicioParqueo, String> colFechaEntrada;
    @FXML private TableColumn<RegistroServicioParqueo, String> colHoraEntrada;
    @FXML private TableColumn<RegistroServicioParqueo, String> colFechaSalida;
    @FXML private TableColumn<RegistroServicioParqueo, String> colHoraSalida;
    @FXML private TableColumn<RegistroServicioParqueo, String> colTarifa;
    @FXML private TableColumn<RegistroServicioParqueo, String> colImporte;
    @FXML private TableColumn<RegistroServicioParqueo, String> colParqueador;

    private final ObservableList<RegistroServicioParqueo> datos = FXCollections.observableArrayList();
    private final FilteredList<RegistroServicioParqueo> filtrados = new FilteredList<>(datos, fila -> true);

    @FXML
    private void initialize() {
        Columnas.texto(colId, s -> String.valueOf(s.id()));
        Columnas.texto(colChapa, s -> s.vehiculo().chapa());
        Columnas.texto(colFechaEntrada, s -> Formatos.fecha(s.entradaEn()));
        Columnas.texto(colHoraEntrada, s -> Formatos.hora(s.entradaEn()));
        Columnas.texto(colFechaSalida, s -> s.salidaEn() == null ? "En el parqueo" : Formatos.fecha(s.salidaEn()));
        Columnas.texto(colHoraSalida, s -> Formatos.hora(s.salidaEn()));
        Columnas.texto(colTarifa, s -> Formatos.dinero(s.tarifaHora()));
        Columnas.texto(colImporte, s -> s.salidaEn() == null ? "" : Formatos.dinero(s.importe()));
        Columnas.texto(colParqueador, RegistroServicioParqueo::nombreParqueador);
        tabla.setPlaceholder(new Label("No hay servicios registrados"));
        tabla.setItems(filtrados);
        txtChapa.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        txtParqueador.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        Dialogos.ejecutar(() -> datos.setAll(Sesion.parqueo().registrosServicio("")));
    }

    private void aplicarFiltro() {
        String chapa = txtChapa.getText().trim().toLowerCase(Locale.ROOT);
        String parqueador = txtParqueador.getText().trim().toLowerCase(Locale.ROOT);
        filtrados.setPredicate(s -> s.vehiculo().chapa().toLowerCase(Locale.ROOT).contains(chapa)
                && s.nombreParqueador().toLowerCase(Locale.ROOT).contains(parqueador));
    }
}
