package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.model.Capacidad;
import com.example.parqueo_hospital.model.Turno;
import com.example.parqueo_hospital.model.ResumenTurno;
import com.example.parqueo_hospital.service.ServicioParqueo;
import com.example.parqueo_hospital.ui.Dialogos;
import com.example.parqueo_hospital.ui.Formatos;
import com.example.parqueo_hospital.ui.Navegador;
import com.example.parqueo_hospital.ui.Pantalla;
import com.example.parqueo_hospital.ui.Sesion;
import com.example.parqueo_hospital.ui.component.DiagramaParqueo;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;

/** Pantalla principal del parqueador: lista enlazada dibujada, ocupación y acciones del turno. */
public class ControladorPresentes {
    @FXML private ProgressBar barraAutos;
    @FXML private ProgressBar barraMotos;
    @FXML private Label lblAutos;
    @FXML private Label lblMotos;
    @FXML private TextField txtBuscar;
    @FXML private Label lblConsulta;
    @FXML private DiagramaParqueo diagrama;
    @FXML private Button btnEntrada;
    @FXML private Button btnSalida;
    @FXML private Button btnMasDe24;
    @FXML private Button btnCuadrarTurno;

    private final ServicioParqueo parqueo = Sesion.parqueo();

    @FXML
    private void initialize() {
        diagrama.establecerOrigen(parqueo::presentes);
        diagrama.establecerAlRedibujar(this::actualizarOcupacion);
        txtBuscar.textProperty().addListener((obs, anterior, texto) -> diagrama.establecerFiltro(texto));

        if (!Sesion.turnoAbierto()) {
            // Turno ya cuadrado: solo se pueden consultar los vehículos con más de 24 horas.
            btnEntrada.setDisable(true);
            btnSalida.setDisable(true);
            btnCuadrarTurno.setDisable(true);
            btnMasDe24.setDisable(true);
            lblConsulta.setVisible(true);
            lblConsulta.setManaged(true);
            diagrama.establecerMostrarMasDe24(true);
        }
        Platform.runLater(diagrama::redibujar);
    }

    @FXML
    private void registrarEntrada() {
        Dialogos.mostrarFormulario("Registrar Entrada", "DialogoEntrada.fxml", diagrama::redibujar);
    }

    @FXML
    private void registrarSalida() {
        Dialogos.mostrarFormulario("Registrar Salida", "DialogoSalida.fxml", diagrama::redibujar);
    }

    @FXML
    private void alternarMasDe24() {
        boolean mostrar = !diagrama.esMostrarMasDe24();
        diagrama.establecerMostrarMasDe24(mostrar);
        btnMasDe24.setText(mostrar ? "Mostrar Todos los Vehículos" : "Mostrar Vehículos +24h");
    }

    @FXML
    private void cuadrarTurno() {
        if (!Dialogos.confirmar("Cuadrar turno",
                "Se cerrará su turno y ya no podrá registrar entradas ni salidas.", "Cuadrar turno", "Cancelar")) {
            return;
        }
        Dialogos.ejecutar(() -> {
            ResumenTurno resumen = parqueo.cerrarTurno(Sesion.turno());
            Turno turno = resumen.turno();
            Sesion.establecerTurno(turno);
            String texto = "Servicios realizados: " + resumen.servicios()
                    + "\nHorario trabajado: " + Formatos.hora(turno.iniciadoEn()) + " a " + Formatos.hora(turno.finalizadoEn())
                    + "\nTotal recaudado: " + Formatos.dinero(turno.total());
            boolean salir = Dialogos.confirmar("Turno cuadrado", texto + "\n\n¿Desea cerrar sesión ahora?",
                    "Cerrar sesión", "Seguir en la aplicación");
            if (salir) {
                Navegador.cerrarSesion();
            } else {
                Navegador.mostrar(Pantalla.PRESENTES);
            }
        });
    }

    private void actualizarOcupacion() {
        Capacidad capacidad = parqueo.capacidad();
        actualizar(barraAutos, lblAutos, "Autos", parqueo.ocupacionAutosActual(), capacidad.autos());
        actualizar(barraMotos, lblMotos, "Motos", parqueo.ocupacionMotosActual(), capacidad.motos());
    }

    private void actualizar(ProgressBar barra, Label etiqueta, String nombre, int usados, int capacidad) {
        barra.setProgress(capacidad == 0 ? 1 : Math.min(1.0, (double) usados / capacidad));
        etiqueta.setText(nombre + ": " + usados + " de " + capacidad + " ocupados");
    }
}
