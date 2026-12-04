package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.CuadreDia;
import com.example.parqueo_hospital.model.Turno;
import com.example.parqueo_hospital.ui.Columnas;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Sesion;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.Locale;

public class ControladorTurnos {
    @FXML private DatePicker filtroFecha;
    @FXML private TextField txtParqueador;
    @FXML private TableView<Turno> tabla;
    @FXML private TableColumn<Turno, String> colId;
    @FXML private TableColumn<Turno, String> colFecha;
    @FXML private TableColumn<Turno, String> colParqueador;
    @FXML private TableColumn<Turno, String> colInicio;
    @FXML private TableColumn<Turno, String> colFin;
    @FXML private TableColumn<Turno, String> colTotal;

    private final ObservableList<Turno> datos = FXCollections.observableArrayList();
    private final FilteredList<Turno> filtrados = new FilteredList<>(datos, fila -> true);

    @FXML
    private void initialize() {
        Columnas.texto(colId, s -> String.valueOf(s.id()));
        Columnas.texto(colFecha, s -> Formatos.fecha(s.fecha()));
        Columnas.texto(colParqueador, Turno::nombreParqueador);
        Columnas.texto(colInicio, s -> Formatos.hora(s.iniciadoEn()));
        Columnas.texto(colFin, s -> s.finalizadoEn() == null ? "En curso" : Formatos.hora(s.finalizadoEn()));
        Columnas.texto(colTotal, s -> s.finalizadoEn() == null ? "" : Formatos.dinero(s.total()));
        tabla.setPlaceholder(new Label("No hay turnos registrados"));
        tabla.setItems(filtrados);
        filtroFecha.valueProperty().addListener((obs, anterior, valor) -> aplicarFiltro());
        txtParqueador.textProperty().addListener((obs, anterior, texto) -> aplicarFiltro());
        recargar();
    }

    /** Botón de la lupa: vuelve a leer los turnos de la base de datos y aplica los filtros. */
    @FXML
    private void buscarTurnos() {
        recargar();
    }

    /** Abre el formulario para elegir el mes y el año del ranking de parqueadores. */
    @FXML
    private void verMejoresParqueadores() {
        Dialogos.mostrarFormulario("Mejores Parqueadores del Mes", "DialogoMejoresParqueadores.fxml", () -> { });
    }

    @FXML
    private void cuadrarDia() {
        Dialogos.ejecutar(() -> {
            CuadreDia cuadre = Sesion.parqueo().cuadrarDia();
            StringBuilder texto = new StringBuilder("Turnos del día: " + cuadre.turnos())
                    .append("\nServicios cobrados: ").append(cuadre.servicios())
                    .append("\nImporte total del día: ").append(Formatos.dinero(cuadre.total()))
                    .append("\n\nArchivo guardado en:\n").append(cuadre.archivo());
            if (cuadre.turnosAbiertos() > 0) {
                texto.append("\n\nAtención: ").append(cuadre.turnosAbiertos())
                        .append(cuadre.turnosAbiertos() == 1 ? " turno sigue abierto y no está incluido en el total."
                                : " turnos siguen abiertos y no están incluidos en el total.");
            }
            Dialogos.informar(texto.toString());
            recargar();
        });
    }

    private void recargar() {
        Dialogos.ejecutar(() -> datos.setAll(Sesion.parqueo().registrosTurno("")));
    }

    private void aplicarFiltro() {
        LocalDate fecha = filtroFecha.getValue();
        String parqueador = txtParqueador.getText().trim().toLowerCase(Locale.ROOT);
        filtrados.setPredicate(s -> (fecha == null || s.fecha().equals(fecha))
                && s.nombreParqueador().toLowerCase(Locale.ROOT).contains(parqueador));
    }
}
