package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Abono;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.Locale;

public class ControladorAbonos {
    private static final String TODOS_LOS_MESES = "Todos los meses";

    @FXML private TextField txtChapa;
    @FXML private ComboBox<String> cmbMes;
    @FXML private TextField txtAnio;
    @FXML private TableView<Abono> tabla;
    @FXML private TableColumn<Abono, String> colId;
    @FXML private TableColumn<Abono, String> colChapa;
    @FXML private TableColumn<Abono, String> colMes;
    @FXML private TableColumn<Abono, String> colAnio;
    @FXML private TableColumn<Abono, String> colImporte;

    private final ObservableList<Abono> datos = FXCollections.observableArrayList();
    private final FilteredList<Abono> filtrados = new FilteredList<>(datos, fila -> true);

    @FXML
    private void initialize() {
        Columnas.texto(colId, s -> String.valueOf(s.id()));
        Columnas.texto(colChapa, Abono::chapa);
        Columnas.texto(colMes, Abono::nombreMes);
        Columnas.texto(colAnio, s -> String.valueOf(s.anio()));
        Columnas.texto(colImporte, s -> Formatos.dinero(s.importe()));
        cmbMes.getItems().add(TODOS_LOS_MESES);
        for (int mes = 1; mes <= 12; mes++) cmbMes.getItems().add(nombreMes(mes));
        cmbMes.setValue(TODOS_LOS_MESES);
        tabla.setPlaceholder(new Label("No hay abonos vigentes"));
        tabla.setItems(filtrados);
        txtChapa.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        txtAnio.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        cmbMes.valueProperty().addListener((obs, anterior, valor) -> aplicarFiltro());
        recargar();
    }

    @FXML
    private void agregarAbono() {
        Dialogos.mostrarFormulario("Agregar Abono", "DialogoAbono.fxml", this::recargar);
    }

    @FXML
    private void eliminarAbono() {
        Abono seleccionado = tabla.getSelectionModel().getSelectedItem();
        Dialogos.mostrarFormulario("Eliminar Abono", "DialogoEliminarAbono.fxml",
                (ControladorDialogoEliminarAbono controlador) -> {
                    if (seleccionado != null) controlador.establecerCodigo(seleccionado.id());
                }, this::recargar);
    }

    private void recargar() {
        Dialogos.ejecutar(() -> datos.setAll(Sesion.parqueo().abonos("")));
    }

    private void aplicarFiltro() {
        String chapa = txtChapa.getText().trim().toLowerCase(Locale.ROOT);
        String anio = txtAnio.getText().trim();
        String mes = cmbMes.getValue();
        filtrados.setPredicate(s -> s.chapa().toLowerCase(Locale.ROOT).contains(chapa)
                && String.valueOf(s.anio()).contains(anio)
                && (mes == null || TODOS_LOS_MESES.equals(mes) || s.nombreMes().equalsIgnoreCase(mes)));
    }

    static String nombreMes(int mes) {
        String nombre = java.time.Month.of(mes).getDisplayName(java.time.format.TextStyle.FULL,
                Locale.forLanguageTag("es"));
        return nombre.substring(0, 1).toUpperCase(Locale.ROOT) + nombre.substring(1);
    }
}
