package com.example.parqueo_hospital.model;

/** Cantidad de espacios del parqueo. Los triciclos usan espacios de autos. */
public record Capacidad(int autos, int motos) {
    public Capacidad {
        if (autos < 0 || motos < 0) {
            throw new IllegalArgumentException("La capacidad no puede ser negativa.");
        }
    }

    public int paraTipo(TipoVehiculo tipo) {
        return tipo.usaEspacioAuto() ? autos : motos;
    }
}
