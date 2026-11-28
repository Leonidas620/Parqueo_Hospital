package com.example.parqueo_hospital.ui.controller;

import com.example.parqueo_hospital.ui.Dialogos;
import javafx.fxml.FXML;
import javafx.stage.Stage;

/** Base de los formularios modales: cerrar, cancelar y avisar del resultado. */
public abstract class ControladorDialogo {
    private Stage escenario;
    private Runnable alGuardar = () -> { };

    public void adjuntar(Stage escenario, Runnable alGuardar) {
        this.escenario = escenario;
        this.alGuardar = alGuardar == null ? () -> { } : alGuardar;
    }

    @FXML
    public void cancelar() {
        escenario.close();
    }

    /** Cierra el formulario, refresca la pantalla de origen y después muestra el mensaje de éxito. */
    protected void completar(String mensaje) {
        escenario.close();
        alGuardar.run();
        if (mensaje != null) Dialogos.informar(mensaje);
    }
}
