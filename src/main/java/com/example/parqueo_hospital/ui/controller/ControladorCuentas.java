package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Cuenta;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class ControladorCuentas {
    @FXML private TableView<Cuenta> tabla;
    @FXML private TableColumn<Cuenta, String> colNombre;
    @FXML private TableColumn<Cuenta, String> colUsuario;

    private final ObservableList<Cuenta> datos = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        Columnas.texto(colNombre, Cuenta::nombreParqueador);
        Columnas.texto(colUsuario, Cuenta::usuario);
        tabla.setPlaceholder(new Label("No hay otras cuentas registradas"));
        tabla.setItems(datos);
        recargar();
    }

    @FXML
    private void crearCuenta() {
        Dialogos.mostrarFormulario("Crear Cuenta", "DialogoCuenta.fxml", this::recargar);
    }

    @FXML
    private void eliminarCuenta() {
        Cuenta seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Dialogos.avisar("Seleccione en la tabla la cuenta que desea eliminar.");
            return;
        }
        if (!Dialogos.confirmar("Eliminar cuenta", "¿Eliminar la cuenta de " + seleccionado.nombreParqueador()
                + " (usuario " + seleccionado.usuario() + ")?", "Eliminar", "Cancelar")) {
            return;
        }
        Dialogos.ejecutar(() -> {
            Sesion.parqueo().eliminarCuenta(seleccionado);
            recargar();
        });
    }

    /** La cuenta con la sesión iniciada no aparece en la tabla, así que no puede eliminarse a sí misma. */
    private void recargar() {
        Dialogos.ejecutar(() -> {
            long propioId = Sesion.cuenta().id();
            datos.setAll(Sesion.parqueo().cuentas().stream().filter(a -> a.id() != propioId).toList());
        });
    }
}
