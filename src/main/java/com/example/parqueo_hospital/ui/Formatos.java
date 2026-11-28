package com.example.parqueo_hospital.ui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de fecha, hora (24 h) y moneda usados en toda la interfaz. */
public final class Formatos {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private Formatos() { }

    public static String fecha(java.time.LocalDate valor) {
        return valor == null ? "" : valor.format(FECHA);
    }

    public static String fecha(LocalDateTime valor) {
        return valor == null ? "" : valor.format(FECHA);
    }

    public static String hora(LocalDateTime valor) {
        return valor == null ? "" : valor.format(HORA);
    }

    public static String dinero(double valor) {
        return String.format(Locale.US, "$%.2f", valor);
    }
}
