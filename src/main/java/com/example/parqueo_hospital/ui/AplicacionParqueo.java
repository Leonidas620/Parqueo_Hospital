package com.example.parqueo_hospital.ui;

import com.example.parqueo_hospital.dao.BaseDatos;
import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.service.ServicioParqueo;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class AplicacionParqueo extends Application {
    @Override
    public void start(Stage escenario) {
        Navegador.iniciar(escenario);
        escenario.setTitle("Parqueo Hospital Provincial");
        try {
            Sesion.iniciar(new ServicioParqueo());
        } catch (ExcepcionParqueo e) {
            e.printStackTrace();
            Dialogos.avisar(e.getMessage());
            Platform.exit();
            return;
        }
        Navegador.mostrarInicioSesion();
        escenario.show();
    }

    public static void main(String[] args) {
        try {
            BaseDatos.verificarConexion();
            launch(args);
        } catch (ExcepcionParqueo e) {
            System.err.println(e.getMessage());
            if (e.getCause() != null) e.getCause().printStackTrace();
        }
    }
}
