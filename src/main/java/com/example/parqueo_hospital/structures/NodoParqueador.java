package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.ParqueadorServicios;

public final class NodoParqueador {
    private final ParqueadorServicios parqueador;
    private NodoParqueador siguiente;

    NodoParqueador(ParqueadorServicios parqueador, NodoParqueador siguiente) {
        this.parqueador = parqueador;
        this.siguiente = siguiente;
    }

    public ParqueadorServicios parqueador() {
        return parqueador;
    }

    public NodoParqueador siguiente() {
        return siguiente;
    }

    void establecerSiguiente(NodoParqueador siguiente) {
        this.siguiente = siguiente;
    }
}
