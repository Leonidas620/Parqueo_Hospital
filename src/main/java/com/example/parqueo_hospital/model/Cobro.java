package com.example.parqueo_hospital.model;

/** Desglose de un cobro: horas completas diurnas y nocturnas y el importe resultante. */
public record Cobro(long horasDiurnas, long horasNocturnas, double importe) {
    public long totalHoras() {
        return horasDiurnas + horasNocturnas;
    }
}
