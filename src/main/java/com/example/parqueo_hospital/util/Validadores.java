package com.example.parqueo_hospital.util;

import java.util.regex.Pattern;

public final class Validadores {
    private static final Pattern CHAPA = Pattern.compile("^[PBFW]\\d{6}$");
    private static final Pattern PROPIETARIO = Pattern.compile("^[\\p{L}]+(?:\\s+[\\p{L}]+)*$");
    private static final Pattern TELEFONO = Pattern.compile("^\\d{6,20}$");

    private Validadores() { }

    public static String chapa(String valor) {
        String normalizada = valor == null ? "" : valor.trim().toUpperCase();
        if (!CHAPA.matcher(normalizada).matches()) {
            throw new IllegalArgumentException("La chapa debe comenzar con P, B, F o W y continuar con seis números.");
        }
        return normalizada;
    }

    public static String requerido(String valor, String etiqueta) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty()) throw new IllegalArgumentException("El campo «" + etiqueta + "» es obligatorio.");
        return limpio;
    }

    public static String propietario(String valor) {
        String limpio = requerido(valor, "Propietario").replaceAll("\\s+", " ");
        if (!PROPIETARIO.matcher(limpio).matches()) {
            throw new IllegalArgumentException("El nombre del propietario solo puede contener letras y espacios.");
        }
        return limpio;
    }

    public static String telefono(String valor) {
        String limpio = requerido(valor, "Teléfono");
        if (!TELEFONO.matcher(limpio).matches()) {
            throw new IllegalArgumentException("El teléfono solo puede contener dígitos (entre 6 y 20).");
        }
        return limpio;
    }

    public static double montoPositivo(String valor, String etiqueta) {
        try {
            double importe = Double.parseDouble(valor.trim().replace(',', '.'));
            if (!Double.isFinite(importe) || importe < 0) throw new NumberFormatException();
            return importe;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El importe de «" + etiqueta + "» debe ser un número válido mayor o igual que cero.");
        }
    }
}
