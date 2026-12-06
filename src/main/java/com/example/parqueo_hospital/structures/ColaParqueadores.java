package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.ParqueadorServicios;

import java.util.ArrayList;
import java.util.List;

public final class ColaParqueadores {
    private NodoParqueador cabeza;
    private NodoParqueador cola;

    public void insertar(ParqueadorServicios parqueador) {
        if (parqueador == null) throw new IllegalArgumentException("El parqueador no puede ser nulo.");
        NodoParqueador nuevo = new NodoParqueador(parqueador, null, null);

        if (estaVacia()) {
            cabeza = nuevo;
            cola = nuevo;
            return;
        }

        NodoParqueador siguiente = null;
        NodoParqueador actual = cola;
        while (actual != null && actual.parqueador().servicios() < parqueador.servicios()) {
            siguiente = actual;
            actual = actual.anterior();
        }

        nuevo.establecerSiguiente(siguiente);
        nuevo.establecerAnterior(actual);
        if (siguiente != null) siguiente.establecerAnterior(nuevo);
        if (actual != null)    actual.establecerSiguiente(nuevo);

        if (actual == null) {
            cabeza = nuevo;
        }
        if (siguiente == null) {
            cola = nuevo;
        }
    }

    public ParqueadorServicios obtener() {
        if (estaVacia()) return null;
        ParqueadorServicios parqueador = cabeza.parqueador();
        cabeza = cabeza.siguiente();
        if (cabeza == null) {
            cola = null;
        } else {
            cabeza.establecerAnterior(null);
        }
        return parqueador;
    }

    public List<ParqueadorServicios> aLista() {
        List<ParqueadorServicios> lista = new ArrayList<>();
        while (!estaVacia()) {
            lista.add(obtener());
        }
        return lista;
    }

    public boolean estaVacia() {
        return cabeza == null;
    }

    public NodoParqueador primero() {
        return cabeza;
    }
}