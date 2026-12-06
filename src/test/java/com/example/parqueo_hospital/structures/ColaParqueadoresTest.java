package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.ParqueadorServicios;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ColaParqueadoresTest {

    @Test
    void unaColaVaciaEsSegura() {
        ColaParqueadores cola = new ColaParqueadores();
        assertTrue(cola.estaVacia());
        assertNull(cola.primero());
        assertNull(cola.obtener());
        assertTrue(cola.aLista().isEmpty());
    }

    @Test
    void noAceptaParqueadoresNulos() {
        ColaParqueadores cola = new ColaParqueadores();
        assertThrows(IllegalArgumentException.class, () -> cola.insertar(null));
        assertTrue(cola.estaVacia());
    }
}