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
        assertEquals(0, cola.tamanio());
        assertNull(cola.cabeza());
        assertTrue(cola.aLista().isEmpty());
    }

    @Test
    void insertaCadaParqueadorEnSuPosicionSegunLosServicios() {
        ColaParqueadores cola = new ColaParqueadores();
        cola.insertar(new ParqueadorServicios("Ana", 4));
        cola.insertar(new ParqueadorServicios("Luis", 9));
        cola.insertar(new ParqueadorServicios("Marta", 1));
        cola.insertar(new ParqueadorServicios("Pedro", 6));

        List<ParqueadorServicios> ordenados = cola.aLista();
        assertEquals(List.of("Luis", "Pedro", "Ana", "Marta"),
                ordenados.stream().map(ParqueadorServicios::nombre).toList());
        assertEquals(9, cola.cabeza().parqueador().servicios());
        assertEquals(4, cola.tamanio());
    }

    @Test
    void losEmpatesConservanElOrdenEnQueLlegaron() {
        ColaParqueadores cola = new ColaParqueadores();
        cola.insertar(new ParqueadorServicios("Primero", 5));
        cola.insertar(new ParqueadorServicios("Segundo", 5));
        cola.insertar(new ParqueadorServicios("Tercero", 5));

        assertEquals(List.of("Primero", "Segundo", "Tercero"),
                cola.aLista().stream().map(ParqueadorServicios::nombre).toList());
    }

    @Test
    void losNodosQuedanEnlazadosEnElMismoOrdenQueLaLista() {
        ColaParqueadores cola = new ColaParqueadores();
        cola.insertar(new ParqueadorServicios("Ana", 2));
        cola.insertar(new ParqueadorServicios("Luis", 7));

        assertEquals("Luis", cola.cabeza().parqueador().nombre());
        assertEquals("Ana", cola.cabeza().siguiente().parqueador().nombre());
        assertNull(cola.cabeza().siguiente().siguiente());
    }

    @Test
    void noAceptaParqueadoresNulos() {
        ColaParqueadores cola = new ColaParqueadores();
        assertThrows(IllegalArgumentException.class, () -> cola.insertar(null));
        assertEquals(0, cola.tamanio());
    }
}
