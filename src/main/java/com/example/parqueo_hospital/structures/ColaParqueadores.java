package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.ParqueadorServicios;

import java.util.ArrayList;
import java.util.List;

/**
 * Cola de prioridad implementada con nodos propios. Al insertar, cada parqueador queda ubicado
 * según la cantidad de servicios: la cabeza siempre es quien más servicios brindó.
 * Ante cantidades iguales se conserva el orden en que llegaron los elementos.
 */
public final class ColaParqueadores {
    private NodoParqueador cabeza;
    private int tamanio;

    public void insertar(ParqueadorServicios parqueador) {
        if (parqueador == null) throw new IllegalArgumentException("El parqueador no puede ser nulo.");
        NodoParqueador nuevo = new NodoParqueador(parqueador, null);
        if (cabeza == null || parqueador.servicios() > cabeza.parqueador().servicios()) {
            nuevo.establecerSiguiente(cabeza);
            cabeza = nuevo;
        } else {
            NodoParqueador anterior = cabeza;
            while (anterior.siguiente() != null
                    && anterior.siguiente().parqueador().servicios() >= parqueador.servicios()) {
                anterior = anterior.siguiente();
            }
            nuevo.establecerSiguiente(anterior.siguiente());
            anterior.establecerSiguiente(nuevo);
        }
        tamanio++;
    }

    /** Copia los parqueadores en el orden de la cola, sin modificarla. */
    public List<ParqueadorServicios> aLista() {
        List<ParqueadorServicios> lista = new ArrayList<>(tamanio);
        for (NodoParqueador actual = cabeza; actual != null; actual = actual.siguiente()) {
            lista.add(actual.parqueador());
        }
        return lista;
    }

    public boolean estaVacia() {
        return cabeza == null;
    }

    public int tamanio() {
        return tamanio;
    }

    public NodoParqueador cabeza() {
        return cabeza;
    }
}
