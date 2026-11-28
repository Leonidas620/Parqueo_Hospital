package com.example.parqueo_hospital.ui;

import com.example.parqueo_hospital.ui.controller.ControladorPrincipal;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/** Carga las vistas FXML y cambia entre el iniciarSesion y la ventana principal. */
public final class Navegador {
    private static final String RUTA_BASE = "/com/example/parqueo_hospital/ui/";
    private static Stage escenario;
    private static ControladorPrincipal principal;

    private Navegador() { }

    public static void iniciar(Stage escenarioPrincipal) {
        escenario = escenarioPrincipal;
    }

    public static Stage escenario() {
        return escenario;
    }

    public static URL hojaEstilos() {
        return Navegador.class.getResource(RUTA_BASE + "css/app.css");
    }

    public static void aplicarEstilos(Scene escena) {
        escena.getStylesheets().setAll(hojaEstilos().toExternalForm());
    }

    public static FXMLLoader cargador(String fxml) {
        URL url = Navegador.class.getResource(RUTA_BASE + "view/" + fxml);
        if (url == null) throw new IllegalStateException("No se encontró la vista " + fxml);
        return new FXMLLoader(url);
    }

    public static void mostrarInicioSesion() {
        principal = null;
        Parent raiz = cargar("InicioSesion.fxml");
        reemplazarEscena(new Scene(raiz, 560, 430), 520, 400);
    }

    /** Abre la ventana principal y muestra la pantalla de inicio del rol actual. */
    public static void mostrarPrincipal() {
        Parent raiz = cargar("Principal.fxml");
        reemplazarEscena(new Scene(raiz, 1060, 680), 900, 560);
        mostrar(Pantalla.inicio());
    }

    /** Carga una pantalla en el centro de la ventana principal y devuelve su controlador. */
    public static <T> T mostrar(Pantalla pantalla) {
        FXMLLoader cargador = cargador(pantalla.fxml());
        Parent contenido = cargarDesde(cargador, pantalla.fxml());
        principal.establecerContenido(contenido, pantalla);
        return cargador.getController();
    }

    /** Cierra la sesión sin preguntar: las confirmaciones las hace quien llama. */
    public static void cerrarSesion() {
        Sesion.limpiar();
        mostrarInicioSesion();
    }

    public static void registrarPrincipal(ControladorPrincipal controlador) {
        principal = controlador;
    }

    private static Parent cargar(String fxml) {
        FXMLLoader cargador = cargador(fxml);
        return cargarDesde(cargador, fxml);
    }

    private static Parent cargarDesde(FXMLLoader cargador, String fxml) {
        try {
            return cargador.load();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar la pantalla " + fxml, e);
        }
    }

    private static void reemplazarEscena(Scene escena, double anchoMinimo, double altoMinimo) {
        aplicarEstilos(escena);
        escenario.setScene(escena);
        escenario.setMinWidth(anchoMinimo);
        escenario.setMinHeight(altoMinimo);
        escenario.centerOnScreen();
    }
}
