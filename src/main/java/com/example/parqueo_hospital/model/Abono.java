package com.example.parqueo_hospital.model;

public record Abono(long id, String chapa, int mes, int anio, double importe) {
    public String nombreMes() {
        return java.time.Month.of(mes).getDisplayName(
                java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("es"));
    }
}
