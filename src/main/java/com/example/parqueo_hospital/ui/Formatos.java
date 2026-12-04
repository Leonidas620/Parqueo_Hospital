package com.example.parqueo_hospital.ui;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de fecha, hora (24 h) y moneda usados en toda la interfaz. */
public final class Formatos {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA_HORA_CORTA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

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

    /** Fecha y hora compactas (dd/MM HH:mm) para espacios reducidos como los nodos del diagrama. */
    public static String fechaHoraCorta(LocalDateTime valor) {
        return valor == null ? "" : valor.format(FECHA_HORA_CORTA);
    }

    /** Nombre del mes en español con mayúscula inicial (por ejemplo, "Marzo"). */
    public static String nombreMes(int mes) {
        String nombre = java.time.Month.of(mes).getDisplayName(java.time.format.TextStyle.FULL,
                Locale.forLanguageTag("es"));
        return nombre.substring(0, 1).toUpperCase(Locale.ROOT) + nombre.substring(1);
    }

    /** Duración legible: "45 min", "2 h 25 min", "26 h 05 min". Los valores negativos se muestran como 0. */
    public static String duracion(Duration valor) {
        long minutos = valor == null ? 0 : Math.max(0, valor.toMinutes());
        if (minutos < 60) return minutos + " min";
        return String.format(Locale.US, "%d h %02d min", minutos / 60, minutos % 60);
    }
}
