package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.model.TipoVehiculo;

import java.time.LocalDateTime;

public final class ListaEnlazadaVehiculos {
    private NodoVehiculo cabeza;
    private int tamanio;

    public void agregarPrimero(RegistroServicioParqueo servicio) {
        if (buscar(servicio.vehiculo().chapa()) != null) {
            throw new IllegalArgumentException("La chapa ya está en la lista de vehículos presentes.");
        }
        cabeza = new NodoVehiculo(servicio, cabeza);
        tamanio++;
    }

    public RegistroServicioParqueo quitar(String chapa) {
        NodoVehiculo anterior = null;
        NodoVehiculo actual = cabeza;
        while (actual != null) {
            if (actual.servicio().vehiculo().chapa().equalsIgnoreCase(chapa)) {
                if (anterior == null) cabeza = actual.siguiente();
                else anterior.establecerSiguiente(actual.siguiente());
                tamanio--;
                return actual.servicio();
            }
            anterior = actual;
            actual = actual.siguiente();
        }
        return null;
    }

    public RegistroServicioParqueo buscar(String chapa) {
        return buscarRecursivo(cabeza, chapa);
    }

    private RegistroServicioParqueo buscarRecursivo(NodoVehiculo actual, String chapa) {
        if (actual == null) {
            return null;
        }

        if (actual.servicio().vehiculo().chapa().equalsIgnoreCase(chapa)) {
            return actual.servicio();
        }

        return buscarRecursivo(actual.siguiente(), chapa);
    }

    public int contar(TipoVehiculo tipo) {
        int contar = 0;
        NodoVehiculo actual = cabeza;
        while (actual != null) {
            if (actual.servicio().vehiculo().tipo() == tipo) contar++;
            actual = actual.siguiente();
        }
        return contar;
    }

    public int tamanio() {
        return tamanio;
    }

    public NodoVehiculo cabeza() {
        return cabeza;
    }

    public ListaEnlazadaVehiculos masDe24Horas(LocalDateTime ahora) {
        int coincidencias = 0;
        NodoVehiculo actual = cabeza;
        while (actual != null) {
            if (actual.servicio().superaLas24Horas(ahora)) coincidencias++;
            actual = actual.siguiente();
        }
        RegistroServicioParqueo[] seleccionados = new RegistroServicioParqueo[coincidencias];
        int indice = 0;
        actual = cabeza;
        while (actual != null) {
            if (actual.servicio().superaLas24Horas(ahora)) {
                seleccionados[indice++] = actual.servicio();
            }
            actual = actual.siguiente();
        }
        ListaEnlazadaVehiculos resultado = new ListaEnlazadaVehiculos();
        for (int i = seleccionados.length - 1; i >= 0; i--) {
            resultado.agregarPrimero(seleccionados[i]);
        }
        return resultado;
    }
}
