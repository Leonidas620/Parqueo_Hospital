package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.ParqueadorServicios;

public final class NodoParqueador {
    private final ParqueadorServicios parqueador;
    private NodoParqueador siguiente;
    private NodoParqueador anterior;

    NodoParqueador(ParqueadorServicios parqueador, NodoParqueador siguiente, NodoParqueador anterior) {
        this.parqueador = parqueador;
        this.siguiente = siguiente;
        this.anterior = anterior;
    }

    public ParqueadorServicios parqueador() {
        return parqueador;
    }

    public NodoParqueador siguiente() {
        return siguiente;
    }

    public NodoParqueador anterior() {
        return anterior;
    }

    void establecerSiguiente(NodoParqueador siguiente) {
        this.siguiente = siguiente;
    }

    void establecerAnterior(NodoParqueador anterior) {
        this.anterior = anterior;
    }
}
