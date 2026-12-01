package com.example.parqueo_hospital.ui.component;

import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.structures.ListaEnlazadaVehiculos;
import com.example.parqueo_hospital.structures.NodoVehiculo;
import com.example.parqueo_hospital.ui.Formatos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Dibuja la lista enlazada de vehículos presentes leyendo la estructura real nodo por nodo
 * (no guarda una copia de los datos).
 *
 * <p>Cada nodo se dibuja como una caja de dos compartimentos, igual que en los apuntes de
 * estructuras de datos: a un lado los datos del servicio y al otro el puntero al siguiente nodo.
 * El puntero sale del círculo del compartimento y termina con la flecha en el nodo siguiente; el
 * último nodo lleva el compartimento tachado (<code>null</code>). La lista se recorre en
 * serpentina para aprovechar el ancho: las filas pares van hacia la derecha y las impares hacia la
 * izquierda, con los nodos reflejados para que el puntero siempre quede del lado de la flecha.</p>
 *
 * <p>La búsqueda por chapa resalta los nodos que coinciden y atenúa el resto, sin quitarlos, para
 * que las flechas sigan mostrando los enlaces reales.</p>
 */
public class DiagramaParqueo extends Region {
    // Geometría del nodo (múltiplos de 4 u 8 siempre que es posible).
    private static final double ANCHO_DATOS = 160;
    private static final double ANCHO_PUNTERO = 36;
    private static final double ANCHO_NODO = ANCHO_DATOS + ANCHO_PUNTERO;
    private static final double ALTO_NODO = 88;
    private static final double RADIO_NODO = 8;
    private static final double SEPARACION_X = 40;
    private static final double SEPARACION_Y = 56;
    private static final double PASO_COLUMNA = ANCHO_NODO + SEPARACION_X;
    private static final double PASO_FILA = ALTO_NODO + SEPARACION_Y;
    private static final double MARGEN_LATERAL = 32;
    private static final double Y_LEYENDA = 28;
    private static final double Y_PRIMERA_FILA = 104;
    private static final double ALTO_MINIMO = 280;
    private static final double TAMANIO_PUNTA = 9;

    // Paleta: grises azulados y un único azul de acento, coherentes con app.css.
    private static final Color FONDO = Color.WHITE;
    private static final Color TINTA = Color.web("#1f2a37");
    private static final Color TINTA_SUAVE = Color.web("#5b6877");
    private static final Color BORDE = Color.web("#9fb0c3");
    private static final Color DIVISOR = Color.web("#d3dbe4");
    private static final Color CELDA_PUNTERO = Color.web("#f1f4f8");
    private static final Color ENLACE = Color.web("#3f4d5f");
    private static final Color AZUL = Color.web("#2f6fb0");
    private static final Color AZUL_CLARO = Color.web("#dcebf9");
    private static final Color NARANJA = Color.web("#e07b1a");
    private static final Color NARANJA_CLARO = Color.web("#ffe8d1");
    private static final Color NARANJA_PASTILLA = Color.web("#c2570a");
    private static final Color NARANJA_TEXTO = Color.web("#8a3f00");
    private static final Color SEPARADOR_LEYENDA = Color.web("#e3e8ee");
    // Sombra hecha con capas translúcidas: no se usa Effect porque en el lienzo interactúa mal con globalAlpha.
    private static final Color SOMBRA_SUAVE = Color.rgb(31, 42, 55, 0.05);
    private static final Color SOMBRA_MEDIA = Color.rgb(31, 42, 55, 0.08);

    // Tipografía: tres tamaños de texto, como el resto de la aplicación.
    private static final String FAMILIA = "Segoe UI";
    private static final Font FUENTE_CHAPA = Font.font(FAMILIA, FontWeight.BOLD, 15);
    private static final Font FUENTE_TEXTO = Font.font(FAMILIA, 12);
    private static final Font FUENTE_NEGRITA = Font.font(FAMILIA, FontWeight.BOLD, 12);
    private static final Font FUENTE_ETIQUETA = Font.font(FAMILIA, FontWeight.BOLD, 10.5);
    private static final Font FUENTE_VACIO = Font.font(FAMILIA, FontWeight.BOLD, 15);

    private final Canvas lienzo = new Canvas();
    private ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
    private LocalDateTime ahora = LocalDateTime.now();
    private boolean soloMasDe24;
    private boolean resaltarMasDe24;
    private String filtro = "";

    public DiagramaParqueo() {
        getChildren().add(lienzo);
        getStyleClass().add("diagram-canvas");
        setAccessibleText("Diagrama de la lista enlazada de vehículos presentes. "
                + "Los mismos datos están disponibles en la vista de tabla.");
        setPrefHeight(ALTO_MINIMO);
        setMinWidth(ANCHO_NODO + 2 * MARGEN_LATERAL);
    }

    /**
     * Indica qué lista dibujar y respecto a qué momento calcular el tiempo estacionado.
     *
     * @param lista        estructura a dibujar (la real, o la derivada de "más de 24 horas")
     * @param ahora        instante usado para el tiempo estacionado y la marca de +24 h
     * @param soloMasDe24  solo cambia el texto que se muestra cuando la lista está vacía
     * @param resaltarMasDe24  si es true, los nodos con 24 h o más se dibujan en naranja; si no, todos igual
     */
    public void mostrar(ListaEnlazadaVehiculos lista, LocalDateTime ahora, boolean soloMasDe24,
                        boolean resaltarMasDe24) {
        this.lista = lista == null ? new ListaEnlazadaVehiculos() : lista;
        this.ahora = ahora == null ? LocalDateTime.now() : ahora;
        this.soloMasDe24 = soloMasDe24;
        this.resaltarMasDe24 = resaltarMasDe24;
        redibujar();
    }

    public void establecerFiltro(String texto) {
        this.filtro = texto == null ? "" : texto.trim();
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
        g.setGlobalAlpha(1);
        g.setFill(FONDO);
        g.fillRect(0, 0, ancho, alto);
        dibujarLeyenda(g, ancho);

        int total = lista.tamanio();
        if (total == 0) {
            dibujarListaVacia(g, ancho);
            ajustarAlto(1);
            return;
        }

        int porFila = Math.max(1, (int) Math.floor((ancho - 2 * MARGEN_LATERAL + SEPARACION_X) / PASO_COLUMNA));
        // Con pocos nodos se centra solo lo que se usa; con varias filas, el bloque completo.
        double anchoBloque = Math.min(total, porFila) * PASO_COLUMNA - SEPARACION_X;
        double inicioX = Math.max(MARGEN_LATERAL, (ancho - anchoBloque) / 2);
        String busqueda = filtro.toLowerCase(Locale.ROOT);

        // Primero los enlaces y después los nodos, para que el círculo del puntero quede encima.
        int indice = 0;
        for (NodoVehiculo nodo = lista.cabeza(); nodo != null && nodo.siguiente() != null; nodo = nodo.siguiente()) {
            dibujarEnlace(g, indice, porFila, inicioX);
            indice++;
        }

        indice = 0;
        for (NodoVehiculo nodo = lista.cabeza(); nodo != null; nodo = nodo.siguiente()) {
            RegistroServicioParqueo servicio = nodo.servicio();
            boolean coincide = !busqueda.isEmpty()
                    && servicio.vehiculo().chapa().toLowerCase(Locale.ROOT).contains(busqueda);
            boolean atenuado = !busqueda.isEmpty() && !coincide;
            double x = posicionX(indice, porFila, inicioX);
            double y = posicionY(indice, porFila);
            dibujarNodo(g, x, y, esInvertida(indice, porFila), servicio, indice + 1,
                    nodo.siguiente() != null, coincide, atenuado);
            if (indice == 0) dibujarEtiquetaCabeza(g, x + ANCHO_DATOS / 2, y);
            if (nodo.siguiente() == null) dibujarEtiquetaCola(g, x, y, esInvertida(indice, porFila));
            indice++;
        }
        ajustarAlto((total + porFila - 1) / porFila);
    }

    // ---------------------------------------------------------------- posiciones

    private static int filaDe(int indice, int porFila) {
        return indice / porFila;
    }

    private static boolean esInvertida(int indice, int porFila) {
        return filaDe(indice, porFila) % 2 == 1;
    }

    private static double posicionX(int indice, int porFila, double inicioX) {
        int columna = indice % porFila;
        if (esInvertida(indice, porFila)) columna = porFila - 1 - columna;
        return inicioX + columna * PASO_COLUMNA;
    }

    private static double posicionY(int indice, int porFila) {
        return Y_PRIMERA_FILA + filaDe(indice, porFila) * PASO_FILA;
    }

    private void ajustarAlto(int filas) {
        double necesario = Math.max(ALTO_MINIMO, Y_PRIMERA_FILA + (filas - 1) * PASO_FILA + ALTO_NODO + 64);
        if (Math.abs(getMinHeight() - necesario) > 0.5) setMinHeight(necesario);
    }

    // ---------------------------------------------------------------- nodos y enlaces

    private void dibujarEnlace(GraphicsContext g, int indice, int porFila, double inicioX) {
        double x = posicionX(indice, porFila, inicioX);
        double y = posicionY(indice, porFila);
        boolean invertida = esInvertida(indice, porFila);
        double centroY = y + ALTO_NODO / 2;
        double origenX = invertida ? x + ANCHO_PUNTERO / 2 : x + ANCHO_DATOS + ANCHO_PUNTERO / 2;

        double xSiguiente = posicionX(indice + 1, porFila, inicioX);
        double ySiguiente = posicionY(indice + 1, porFila);

        g.setStroke(ENLACE);
        g.setFill(ENLACE);
        g.setLineWidth(1.6);
        if (filaDe(indice + 1, porFila) == filaDe(indice, porFila)) {
            int sentido = invertida ? -1 : 1;
            double destino = invertida ? xSiguiente + ANCHO_NODO : xSiguiente;
            g.strokeLine(origenX, centroY, destino - sentido * (TAMANIO_PUNTA - 1), centroY);
            g.fillPolygon(new double[]{destino, destino - sentido * TAMANIO_PUNTA, destino - sentido * TAMANIO_PUNTA},
                    new double[]{centroY, centroY - 5, centroY + 5}, 3);
        } else {
            // Salto de fila: el puntero baja en vertical hasta el nodo que está justo debajo.
            g.strokeLine(origenX, centroY, origenX, ySiguiente - (TAMANIO_PUNTA - 1));
            g.fillPolygon(new double[]{origenX, origenX - 5, origenX + 5},
                    new double[]{ySiguiente, ySiguiente - TAMANIO_PUNTA, ySiguiente - TAMANIO_PUNTA}, 3);
        }
    }

    private void dibujarNodo(GraphicsContext g, double x, double y, boolean invertido,
                             RegistroServicioParqueo servicio, int posicion, boolean tieneSiguiente,
                             boolean coincide, boolean atenuado) {
        boolean masDe24 = resaltarMasDe24 && servicio.superaLas24Horas(ahora);
        double datosX = invertido ? x + ANCHO_PUNTERO : x;
        double punteroX = invertido ? x : x + ANCHO_DATOS;
        double divisorX = invertido ? x + ANCHO_PUNTERO : x + ANCHO_DATOS;

        g.save();
        g.setGlobalAlpha(atenuado ? 0.4 : 1);

        // Cuerpo con sombra suave y compartimento del puntero.
        Color fondo = coincide ? AZUL_CLARO : masDe24 ? NARANJA_CLARO : FONDO;
        trazarRedondeado(g, x + 0.5, y + 3.5, ANCHO_NODO - 1, ALTO_NODO - 1, RADIO_NODO + 1);
        g.setFill(SOMBRA_SUAVE);
        g.fill();
        trazarRedondeado(g, x + 0.5, y + 2, ANCHO_NODO - 1, ALTO_NODO - 1, RADIO_NODO);
        g.setFill(SOMBRA_MEDIA);
        g.fill();
        trazarRedondeado(g, x + 0.5, y + 0.5, ANCHO_NODO - 1, ALTO_NODO - 1, RADIO_NODO);
        g.setFill(fondo);
        g.fill();

        g.save();
        g.clip();
        g.setFill(CELDA_PUNTERO);
        g.fillRect(punteroX, y, ANCHO_PUNTERO, ALTO_NODO);
        g.restore();

        trazarRedondeado(g, x + 0.5, y + 0.5, ANCHO_NODO - 1, ALTO_NODO - 1, RADIO_NODO);
        g.setStroke(coincide ? AZUL : masDe24 ? NARANJA : BORDE);
        g.setLineWidth(coincide ? 2.4 : 1.2);
        g.stroke();

        g.setStroke(DIVISOR);
        g.setLineWidth(1);
        g.strokeLine(Math.floor(divisorX) + 0.5, y + 1, Math.floor(divisorX) + 0.5, y + ALTO_NODO - 1);

        // Contenido del compartimento del puntero: círculo (apunta al siguiente) o barra (null).
        double centroX = punteroX + ANCHO_PUNTERO / 2;
        double centroY = y + ALTO_NODO / 2;
        if (tieneSiguiente) {
            g.setFill(ENLACE);
            g.fillOval(centroX - 4.5, centroY - 4.5, 9, 9);
        } else {
            g.setStroke(TINTA_SUAVE);
            g.setLineWidth(1.6);
            g.strokeLine(centroX - 8, centroY + 9, centroX + 8, centroY - 9);
        }

        // Datos del servicio.
        double texto = datosX + 12;
        double derecha = datosX + ANCHO_DATOS - 10;
        double anchoTexto = ANCHO_DATOS - 22;
        g.setTextAlign(TextAlignment.LEFT);
        g.setFill(TINTA);
        g.setFont(FUENTE_CHAPA);
        g.fillText(servicio.vehiculo().chapa(), texto, y + 25);

        g.setFill(TINTA_SUAVE);
        g.setFont(FUENTE_TEXTO);
        g.setTextAlign(TextAlignment.RIGHT);
        g.fillText("#" + posicion, derecha, y + 25);
        g.setTextAlign(TextAlignment.LEFT);

        String tipoMarca = servicio.vehiculo().tipo() + (servicio.vehiculo().marca().isEmpty()
                ? "" : " · " + servicio.vehiculo().marca());
        g.fillText(ajustar(tipoMarca, FUENTE_TEXTO, anchoTexto), texto, y + 45);
        g.fillText("Entró " + Formatos.fechaHoraCorta(servicio.entradaEn()), texto, y + 63);

        g.setFont(FUENTE_NEGRITA);
        g.setFill(masDe24 ? NARANJA_TEXTO : TINTA);
        String permanencia = Formatos.duracion(Duration.between(servicio.entradaEn(), ahora));
        g.fillText(permanencia, texto, y + 80);
        if (masDe24) {
            dibujarPastilla(g, "+24 h", FUENTE_ETIQUETA, derecha - anchoPastilla("+24 h", FUENTE_ETIQUETA, 14) / 2,
                    y + 80 - 12, 14, NARANJA_PASTILLA, NARANJA_PASTILLA, Color.WHITE);
        }
        g.restore();
    }

    private void dibujarEtiquetaCabeza(GraphicsContext g, double centroX, double yNodo) {
        double yPastilla = yNodo - 44;
        dibujarPastilla(g, "CABEZA", FUENTE_ETIQUETA, centroX, yPastilla, 22, AZUL, AZUL, Color.WHITE);
        g.setStroke(AZUL);
        g.setFill(AZUL);
        g.setLineWidth(1.6);
        g.strokeLine(centroX, yPastilla + 22, centroX, yNodo - (TAMANIO_PUNTA - 1));
        g.fillPolygon(new double[]{centroX, centroX - 5, centroX + 5},
                new double[]{yNodo, yNodo - TAMANIO_PUNTA, yNodo - TAMANIO_PUNTA}, 3);
    }

    private void dibujarEtiquetaCola(GraphicsContext g, double x, double y, boolean invertido) {
        double centroX = (invertido ? x + ANCHO_PUNTERO : x) + ANCHO_DATOS / 2;
        dibujarPastilla(g, "COLA", FUENTE_ETIQUETA, centroX, y + ALTO_NODO + 14, 22, FONDO, BORDE, TINTA_SUAVE);
    }

    // ---------------------------------------------------------------- leyenda y estado vacío

    private void dibujarLeyenda(GraphicsContext g, double ancho) {
        double x = 24;
        double centro = Y_LEYENDA;
        g.setFont(FUENTE_TEXTO);
        g.setTextAlign(TextAlignment.LEFT);

        x = elementoLeyenda(g, ancho, x, centro, "Enlace al siguiente nodo", 0);
        x = elementoLeyenda(g, ancho, x, centro, "Fin de la lista (null)", 1);
        if (resaltarMasDe24) x = elementoLeyenda(g, ancho, x, centro, "24 h o más estacionado", 2);
        if (!filtro.isEmpty()) elementoLeyenda(g, ancho, x, centro, "Coincide con la búsqueda", 3);

        g.setStroke(SEPARADOR_LEYENDA);
        g.setLineWidth(1);
        g.strokeLine(24, 52.5, ancho - 24, 52.5);
    }

    /** Dibuja un icono de 24x16 y su texto; devuelve la X donde continúa la leyenda. */
    private double elementoLeyenda(GraphicsContext g, double ancho, double x, double centro, String texto, int tipo) {
        double anchoTexto = anchoDeTexto(texto, FUENTE_TEXTO);
        if (x + 24 + 8 + anchoTexto > ancho - 24) return x;
        double y = centro - 8;
        trazarRedondeado(g, x + 0.5, y + 0.5, 23, 15, 3);
        g.setFill(tipo == 2 ? NARANJA_CLARO : tipo == 3 ? AZUL_CLARO : CELDA_PUNTERO);
        g.fill();
        g.setStroke(tipo == 2 ? NARANJA : tipo == 3 ? AZUL : BORDE);
        g.setLineWidth(tipo == 3 ? 1.8 : 1.2);
        g.stroke();
        if (tipo == 0) {
            g.setFill(ENLACE);
            g.fillOval(x + 12 - 3, centro - 3, 6, 6);
        } else if (tipo == 1) {
            g.setStroke(TINTA_SUAVE);
            g.setLineWidth(1.4);
            g.strokeLine(x + 8, centro + 4, x + 16, centro - 4);
        }
        g.setFill(TINTA_SUAVE);
        g.setFont(FUENTE_TEXTO);
        g.setTextAlign(TextAlignment.LEFT);
        g.fillText(texto, x + 24 + 8, centro + 4);
        return x + 24 + 8 + anchoTexto + 24;
    }

    private void dibujarListaVacia(GraphicsContext g, double ancho) {
        double centro = ancho / 2;
        double y = Y_PRIMERA_FILA + 20;
        double anchoCabeza = anchoPastilla("CABEZA", FUENTE_ETIQUETA, 22);
        double separacion = 56;
        double anchoNull = 56;
        double inicio = centro - (anchoCabeza + separacion + anchoNull) / 2;

        dibujarPastilla(g, "CABEZA", FUENTE_ETIQUETA, inicio + anchoCabeza / 2, y - 11, 22, AZUL, AZUL, Color.WHITE);

        double desde = inicio + anchoCabeza + 6;
        double hasta = inicio + anchoCabeza + separacion;
        g.setStroke(AZUL);
        g.setFill(AZUL);
        g.setLineWidth(1.6);
        g.strokeLine(desde, y, hasta - (TAMANIO_PUNTA - 1), y);
        g.fillPolygon(new double[]{hasta, hasta - TAMANIO_PUNTA, hasta - TAMANIO_PUNTA},
                new double[]{y, y - 5, y + 5}, 3);

        trazarRedondeado(g, hasta + 0.5, y - 16 + 0.5, anchoNull - 1, 31, 6);
        g.setFill(CELDA_PUNTERO);
        g.fill();
        g.setStroke(BORDE);
        g.setLineWidth(1.2);
        g.stroke();
        g.setFill(TINTA_SUAVE);
        g.setFont(FUENTE_NEGRITA);
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("null", hasta + anchoNull / 2, y + 4);

        g.setFill(TINTA);
        g.setFont(FUENTE_VACIO);
        g.fillText(soloMasDe24 ? "No hay vehículos con más de 24 horas" : "No hay vehículos presentes",
                centro, y + 64);
        g.setFill(TINTA_SUAVE);
        g.setFont(FUENTE_TEXTO);
        g.fillText("La cabeza de la lista apunta a null.", centro, y + 86);
        g.setTextAlign(TextAlignment.LEFT);
    }

    // ---------------------------------------------------------------- utilidades de dibujo

    /** Pastilla centrada en {@code centroX}; con altura 22 es la etiqueta grande, con 12 la marca del nodo. */
    private void dibujarPastilla(GraphicsContext g, String texto, Font fuente, double centroX, double y, double alto,
                                 Color fondo, Color borde, Color colorTexto) {
        double ancho = anchoPastilla(texto, fuente, alto);
        trazarRedondeado(g, centroX - ancho / 2 + 0.5, y + 0.5, ancho - 1, alto - 1, alto / 2);
        g.setFill(fondo);
        g.fill();
        g.setStroke(borde);
        g.setLineWidth(1);
        g.stroke();
        g.setFill(colorTexto);
        g.setFont(fuente);
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText(texto, centroX, y + alto / 2 + (alto > 16 ? 3.8 : 3.4));
        g.setTextAlign(TextAlignment.LEFT);
    }

    private static double anchoPastilla(String texto, Font fuente, double alto) {
        return anchoDeTexto(texto, fuente) + (alto > 16 ? 24 : 12);
    }

    private static void trazarRedondeado(GraphicsContext g, double x, double y, double ancho, double alto, double radio) {
        g.beginPath();
        g.moveTo(x + radio, y);
        g.lineTo(x + ancho - radio, y);
        g.arcTo(x + ancho, y, x + ancho, y + radio, radio);
        g.lineTo(x + ancho, y + alto - radio);
        g.arcTo(x + ancho, y + alto, x + ancho - radio, y + alto, radio);
        g.lineTo(x + radio, y + alto);
        g.arcTo(x, y + alto, x, y + alto - radio, radio);
        g.lineTo(x, y + radio);
        g.arcTo(x, y, x + radio, y, radio);
        g.closePath();
    }

    private static double anchoDeTexto(String texto, Font fuente) {
        Text medidor = new Text(texto);
        medidor.setFont(fuente);
        return medidor.getLayoutBounds().getWidth();
    }

    /** Recorta el texto con puntos suspensivos si no cabe en el ancho dado. */
    private static String ajustar(String texto, Font fuente, double anchoMaximo) {
        if (anchoDeTexto(texto, fuente) <= anchoMaximo) return texto;
        String recortado = texto;
        while (recortado.length() > 1 && anchoDeTexto(recortado + "…", fuente) > anchoMaximo) {
            recortado = recortado.substring(0, recortado.length() - 1);
        }
        return recortado.stripTrailing() + "…";
    }
}
