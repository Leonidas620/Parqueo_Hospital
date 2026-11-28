package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Vehiculo;
import com.example.parqueo_hospital.model.TipoVehiculo;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Dialogos;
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

public class ControladorVehiculos {
    private static final String TODOS_LOS_TIPOS = "Todos los tipos";

    @FXML private TextField txtChapa;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtPropietario;
    @FXML private TextField txtMarca;
    @FXML private TableView<Vehiculo> tabla;
    @FXML private TableColumn<Vehiculo, String> colChapa;
    @FXML private TableColumn<Vehiculo, String> colTipo;
    @FXML private TableColumn<Vehiculo, String> colColor;
    @FXML private TableColumn<Vehiculo, String> colMarca;
    @FXML private TableColumn<Vehiculo, String> colPropietario;
    @FXML private TableColumn<Vehiculo, String> colTelefono;

    private final ObservableList<Vehiculo> datos = FXCollections.observableArrayList();
    private final FilteredList<Vehiculo> filtrados = new FilteredList<>(datos, fila -> true);

    @FXML
    private void initialize() {
        Columnas.texto(colChapa, Vehiculo::chapa);
        Columnas.texto(colTipo, v -> v.tipo().toString());
        Columnas.texto(colColor, Vehiculo::color);
        Columnas.texto(colMarca, Vehiculo::marca);
        Columnas.texto(colPropietario, Vehiculo::propietario);
        Columnas.texto(colTelefono, Vehiculo::telefono);
        cmbTipo.getItems().add(TODOS_LOS_TIPOS);
        for (TipoVehiculo tipo : TipoVehiculo.values()) cmbTipo.getItems().add(tipo.toString());
        cmbTipo.setValue(TODOS_LOS_TIPOS);
        tabla.setPlaceholder(new Label("No hay vehículos registrados"));
        tabla.setItems(filtrados);
        txtChapa.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        txtPropietario.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        txtMarca.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        cmbTipo.valueProperty().addListener((obs, anterior, valor) -> aplicarFiltro());
        Dialogos.ejecutar(() -> datos.setAll(Sesion.parqueo().vehiculos("")));
    }

    private void aplicarFiltro() {
        String chapa = txtChapa.getText().trim().toLowerCase(Locale.ROOT);
        String propietario = txtPropietario.getText().trim().toLowerCase(Locale.ROOT);
        String marca = txtMarca.getText().trim().toLowerCase(Locale.ROOT);
        String tipo = cmbTipo.getValue();
        filtrados.setPredicate(v -> v.chapa().toLowerCase(Locale.ROOT).contains(chapa)
                && v.propietario().toLowerCase(Locale.ROOT).contains(propietario)
                && v.marca().toLowerCase(Locale.ROOT).contains(marca)
                && (tipo == null || TODOS_LOS_TIPOS.equals(tipo) || v.tipo().toString().equals(tipo)));
    }
}
