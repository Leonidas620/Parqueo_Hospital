package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.RegistroServicioParqueo;

public final class NodoVehiculo {
    private final RegistroServicioParqueo servicio;
    private NodoVehiculo siguiente;

    NodoVehiculo(RegistroServicioParqueo servicio, NodoVehiculo siguiente) {
        this.servicio = servicio;
        this.siguiente = siguiente;
    }

    public RegistroServicioParqueo servicio() {
        return servicio;
    }

    public NodoVehiculo siguiente() {
        return siguiente;
    }

    void establecerSiguiente(NodoVehiculo siguiente) {
        this.siguiente = siguiente;
    }
}
