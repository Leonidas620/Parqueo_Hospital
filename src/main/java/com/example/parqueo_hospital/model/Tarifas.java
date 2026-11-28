package com.example.parqueo_hospital.model;

public record Tarifas(double tarifaAutoHora, double tarifaMotoHora, double tarifaNocturnaHora) {
    public double porHoraPara(TipoVehiculo tipo) {
        return tipo == TipoVehiculo.MOTO ? tarifaMotoHora : tarifaAutoHora;
    }
}
