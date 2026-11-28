package com.example.parqueo_hospital.ui;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.ui.controller.ControladorDialogo;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Optional;
import java.util.function.Consumer;

/** Alertas y formularios modales con el estilo de la aplicación. */
public final class Dialogos {
    private Dialogos() { }

    public static void informar(String mensaje) {
        alerta(Alert.AlertType.INFORMATION, "Información", mensaje).showAndWait();
    }

    public static void avisar(String mensaje) {
        alerta(Alert.AlertType.WARNING, "Atención", mensaje).showAndWait();
    }

    /** Pregunta con dos botones nombrados por la acción; devuelve true si se elige el primero. */
    public static boolean confirmar(String titulo, String mensaje, String textoSi, String textoNo) {
        ButtonType si = new ButtonType(textoSi, ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType(textoNo, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = alerta(Alert.AlertType.CONFIRMATION, titulo, mensaje);
        alerta.getButtonTypes().setAll(si, no);
        Optional<ButtonType> resultado = alerta.showAndWait();
        return resultado.isPresent() && resultado.get() == si;
    }

    /**
     * Ejecuta una acción y convierte sus errores en un mensaje claro para el usuario.
     * Los errores inesperados se registran en consola y no se muestran en crudo.
     */
    public static void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (ExcepcionParqueo | IllegalArgumentException e) {
            avisar(e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            avisar("Ocurrió un error inesperado. Intente de nuevo.");
        }
    }

    public static <T extends ControladorDialogo> T mostrarFormulario(String titulo, String fxml, Runnable alGuardar) {
        return mostrarFormulario(titulo, fxml, controlador -> { }, alGuardar);
    }

    /** Abre un formulario modal definido en FXML y espera a que se cierre. */
    public static <T extends ControladorDialogo> T mostrarFormulario(String titulo, String fxml,
                                                          Consumer<T> iniciar, Runnable alGuardar) {
        FXMLLoader cargador = Navegador.cargador(fxml);
        Parent raiz;
        try {
            raiz = cargador.load();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar el formulario " + fxml, e);
        }
        T controlador = cargador.getController();
        Stage dialogo = new Stage();
        dialogo.initOwner(Navegador.escenario());
        dialogo.initModality(Modality.WINDOW_MODAL);
        dialogo.setTitle(titulo);
        dialogo.setResizable(false);
        Scene escena = new Scene(raiz);
        Navegador.aplicarEstilos(escena);
        dialogo.setScene(escena);
        controlador.adjuntar(dialogo, alGuardar);
        iniciar.accept(controlador);
        dialogo.showAndWait();
        return controlador;
    }

    private static Alert alerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.initOwner(Navegador.escenario());
        alerta.setTitle("Parqueo Hospital Provincial");
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensaje);
        alerta.getDialogPane().getStylesheets().setAll(Navegador.hojaEstilos().toExternalForm());
        return alerta;
    }
}
