package com.example.parqueo_hospital.ui.component;

import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.structures.ListaEnlazadaVehiculos;
import com.example.parqueo_hospital.structures.NodoVehiculo;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Dibuja la lista enlazada de vehículos presentes leyéndola directamente: no guarda copia.
 * La búsqueda por chapa resalta los nodos que coinciden sin quitar los demás, para que las
 * flechas siempre muestren los enlaces reales de la lista.
 */
public class DiagramaParqueo extends Region {
    private static final double ANCHO_NODO = 116;
    private static final double ALTO_NODO = 48;
    private static final double PASO_COLUMNA = 205;
    private static final double PASO_FILA = 115;

    private final Canvas lienzo = new Canvas();
    private Supplier<ListaEnlazadaVehiculos> origen = ListaEnlazadaVehiculos::new;
    private Runnable alRedibujar = () -> { };
    private String filtro = "";
    private boolean mostrarMasDe24;

    public DiagramaParqueo() {
        getChildren().add(lienzo);
        getStyleClass().add("diagrama-lienzo");
        setPrefHeight(320);
        widthProperty().addListener((o, anterior, valor) -> redibujar());
        heightProperty().addListener((o, anterior, valor) -> redibujar());
    }

    public void establecerOrigen(Supplier<ListaEnlazadaVehiculos> origen) {
        this.origen = origen;
    }

    /** Se ejecuta después de cada redibujado (se usa para actualizar las barras de ocupación). */
    public void establecerAlRedibujar(Runnable alRedibujar) {
        this.alRedibujar = alRedibujar;
    }

    public void establecerFiltro(String texto) {
        this.filtro = texto == null ? "" : texto.trim();
        redibujar();
    }

    public boolean esMostrarMasDe24() {
        return mostrarMasDe24;
    }

    public void establecerMostrarMasDe24(boolean mostrarMasDe24) {
        this.mostrarMasDe24 = mostrarMasDe24;
        redibujar();
    }

    @Override
    protected void layoutChildren() {
        lienzo.setWidth(getWidth());
        lienzo.setHeight(getHeight());
        redibujar();
    }

    public void redibujar() {
        double ancho = lienzo.getWidth();
        double alto = lienzo.getHeight();
        if (ancho <= 0 || alto <= 0) return;

        GraphicsContext g = lienzo.getGraphicsContext2D();
        g.setFill(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);

        ListaEnlazadaVehiculos lista = mostrarMasDe24 ? origen.get().masDe24Horas(LocalDateTime.now()) : origen.get();
        String busqueda = filtro.toLowerCase(Locale.ROOT);
        int porFila = Math.max(1, (int) Math.floor((ancho - 80) / PASO_COLUMNA));
        double anchoTotal = porFila * PASO_COLUMNA - (PASO_COLUMNA - ANCHO_NODO);
        double inicioX = Math.max(50, (ancho - anchoTotal) / 2);

        int indice = 0;
        double anteriorX = 0;
        double anteriorY = 0;
        int anteriorFila = -1;
        double ultimoX = 0;
        double ultimoY = 0;

        for (NodoVehiculo nodo = lista.cabeza(); nodo != null; nodo = nodo.siguiente()) {
            RegistroServicioParqueo servicio = nodo.servicio();
            boolean coincide = !busqueda.isEmpty()
                    && servicio.vehiculo().chapa().toLowerCase(Locale.ROOT).contains(busqueda);

            int fila = indice / porFila;
            int columna = indice % porFila;
            if (fila % 2 == 1) columna = porFila - 1 - columna;
            double x = inicioX + columna * PASO_COLUMNA;
            double y = 55 + fila * PASO_FILA;

            g.setStroke(Color.BLACK);
            g.setLineWidth(1.4);

            if (indice > 0) {
                if (fila == anteriorFila) {
                    boolean hacia = x > anteriorX;
                    double desdeX = hacia ? anteriorX + ANCHO_NODO : anteriorX;
                    double hastaX = hacia ? x : x + ANCHO_NODO;
                    g.strokeLine(desdeX, anteriorY + 24, hastaX, y + 24);
                    g.strokeLine(hastaX + (hacia ? -8 : 8), y + 18, hastaX, y + 24);
                    g.strokeLine(hastaX + (hacia ? -8 : 8), y + 30, hastaX, y + 24);
                } else {
                    g.strokeLine(anteriorX + 58, anteriorY + ALTO_NODO, x + 58, y);
                    g.strokeLine(x + 52, y + 8, x + 58, y);
                    g.strokeLine(x + 64, y + 8, x + 58, y);
                }
            }

            g.setFill(coincide ? Color.web("#ffe98a") : Color.WHITE);
            g.fillRect(x, y, ANCHO_NODO, ALTO_NODO);
            if (coincide) g.setLineWidth(2.6);
            g.strokeRect(x, y, ANCHO_NODO, ALTO_NODO);
            g.setLineWidth(1.4);
            g.strokeLine(x + 85, y, x + 85, y + ALTO_NODO);

            g.setFill(Color.BLACK);
            g.fillOval(x + 97, y + 17, 14, 14);
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(servicio.vehiculo().chapa(), x + 42, y + 29);
            g.setTextAlign(TextAlignment.LEFT);

            if (indice == 0) g.fillText("Cabeza", x + 35, y + 64);

            anteriorX = x;
            anteriorY = y;
            anteriorFila = fila;
            ultimoX = x;
            ultimoY = y;
            indice++;
        }

        if (indice == 0) {
            g.setFill(Color.GRAY);
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(mostrarMasDe24 ? "No hay vehículos con más de 24 horas" : "No hay vehículos presentes",
                    ancho / 2, Math.max(60, alto / 2));
            g.setTextAlign(TextAlignment.LEFT);
        } else {
            g.setFill(Color.BLACK);
            g.fillText("Cola", ultimoX + 35, ultimoY + 64);
            double colaX = ultimoX + ANCHO_NODO;
            g.strokeLine(colaX, ultimoY + 24, colaX + 28, ultimoY + 24);
            g.strokeLine(colaX + 28, ultimoY + 14, colaX + 28, ultimoY + 34);
            g.strokeLine(colaX + 34, ultimoY + 18, colaX + 34, ultimoY + 30);
        }

        double necesario = Math.max(320, ((indice + porFila - 1) / porFila) * PASO_FILA + 110);
        if (Math.abs(getMinHeight() - necesario) > 0.5) setMinHeight(necesario);
        alRedibujar.run();
    }
}
