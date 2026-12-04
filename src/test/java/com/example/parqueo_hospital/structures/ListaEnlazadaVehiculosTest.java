package com.example.parqueo_hospital.structures;

import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.model.Vehiculo;
import com.example.parqueo_hospital.model.TipoVehiculo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ListaEnlazadaVehiculosTest {
    private RegistroServicioParqueo servicio(String chapa, TipoVehiculo tipo, int horasAtras) {
        return new RegistroServicioParqueo(1, new Vehiculo(chapa, tipo, "Negro", "Marca", "Dueño", "55555555"),
                LocalDateTime.now().minusHours(horasAtras), null, 0, 0, "Parqueador", 1);
    }

    @Test
    void lasOperacionesEnListaVaciaSonSeguras() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        assertEquals(0, lista.tamanio());
        assertNull(lista.cabeza());
        assertNull(lista.buscar("P123456"));
        assertNull(lista.quitar("P123456"));
        assertEquals(0, lista.contar(TipoVehiculo.AUTO));
        assertEquals(0, lista.contar(TipoVehiculo.MOTO));
        assertEquals(0, lista.contar(TipoVehiculo.TRICICLO));
        assertEquals(0, lista.masDe24Horas(LocalDateTime.now()).tamanio());
    }

    @Test
    void agregarElPrimerElementoEnUnaListaVaciaLoConvierteEnLaCabeza() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        RegistroServicioParqueo registro = servicio("P123456", TipoVehiculo.AUTO, 1);

        lista.agregarPrimero(registro);

        assertEquals(1, lista.tamanio());
        assertNotNull(lista.cabeza());
        assertEquals(registro, lista.cabeza().servicio());
        assertNull(lista.cabeza().siguiente());
        assertEquals(registro, lista.buscar("P123456"));
    }

    @Test
    void unUnicoElementoEsLaCabezaYNoTieneSiguiente() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        RegistroServicioParqueo registro = servicio("P123456", TipoVehiculo.MOTO, 1);
        lista.agregarPrimero(registro);

        assertEquals("P123456", lista.cabeza().servicio().vehiculo().chapa());
        assertNull(lista.cabeza().siguiente());
        assertEquals(1, lista.contar(TipoVehiculo.MOTO));
        assertEquals(0, lista.contar(TipoVehiculo.AUTO));
        assertEquals(0, lista.contar(TipoVehiculo.TRICICLO));
    }

    @Test
    void quitarUnaChapaInexistenteNoAlteraLaListaConUnElemento() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        RegistroServicioParqueo registro = servicio("P123456", TipoVehiculo.AUTO, 1);
        lista.agregarPrimero(registro);

        assertNull(lista.quitar("X000000"));

        assertEquals(1, lista.tamanio());
        assertEquals(registro, lista.cabeza().servicio());
        assertNull(lista.cabeza().siguiente());
    }

    @Test
    void quitarElUnicoElementoDejaLaListaVaciaYReutilizable() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P123456", TipoVehiculo.AUTO, 1));

        assertEquals("P123456", lista.quitar("P123456").vehiculo().chapa());

        assertEquals(0, lista.tamanio());
        assertNull(lista.cabeza());
        assertNull(lista.buscar("P123456"));
        assertNull(lista.quitar("P123456"));

        RegistroServicioParqueo nuevo = servicio("B000002", TipoVehiculo.MOTO, 1);
        lista.agregarPrimero(nuevo);
        assertEquals(1, lista.tamanio());
        assertEquals(nuevo, lista.cabeza().servicio());
    }

    @Test
    void rechazaDuplicarElUnicoElementoDeLaLista() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P123456", TipoVehiculo.AUTO, 1));

        assertThrows(IllegalArgumentException.class,
                () -> lista.agregarPrimero(servicio("p123456", TipoVehiculo.AUTO, 1)));

        assertEquals(1, lista.tamanio());
        assertNull(lista.cabeza().siguiente());
    }

    @Test
    void masDe24HorasConUnUnicoElementoRecienteDevuelveUnaListaVacia() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P123456", TipoVehiculo.AUTO, 5));

        ListaEnlazadaVehiculos filtrada = lista.masDe24Horas(LocalDateTime.now());

        assertEquals(0, filtrada.tamanio());
        assertNull(filtrada.cabeza());
        assertEquals(1, lista.tamanio());
    }

    @Test
    void unElementoSePuedeBuscarContarQuitarYFiltrar() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        RegistroServicioParqueo registro = servicio("P123456", TipoVehiculo.AUTO, 25);
        lista.agregarPrimero(registro);
        assertEquals(registro, lista.buscar("p123456"));
        assertEquals(1, lista.contar(TipoVehiculo.AUTO));
        assertEquals(1, lista.masDe24Horas(LocalDateTime.now()).tamanio());
        assertEquals(registro, lista.quitar("P123456"));
        assertEquals(0, lista.tamanio());
        assertNull(lista.cabeza());
    }

    @Test
    void quitaCabezaMedioYColaYRechazaDuplicados() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P000001", TipoVehiculo.AUTO, 1));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.MOTO, 1));
        lista.agregarPrimero(servicio("F000003", TipoVehiculo.TRICICLO, 1));
        assertThrows(IllegalArgumentException.class,
                () -> lista.agregarPrimero(servicio("p000001", TipoVehiculo.AUTO, 1)));
        assertNotNull(lista.quitar("F000003"));
        assertNotNull(lista.quitar("P000001"));
        assertNotNull(lista.quitar("B000002"));
        assertEquals(0, lista.tamanio());
    }

    @Test
    void cuentaTriciclosComoEspacioDeAutoSinContarlosComoAutos() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P000001", TipoVehiculo.AUTO, 1));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.TRICICLO, 1));
        lista.agregarPrimero(servicio("F000003", TipoVehiculo.MOTO, 1));
        assertEquals(1, lista.contar(TipoVehiculo.AUTO));
        assertEquals(1, lista.contar(TipoVehiculo.TRICICLO));
        assertEquals(1, lista.contar(TipoVehiculo.MOTO));
    }

    @Test
    void lasNuevasEntradasVanPrimeroEnOrdenInversoDeLlegada() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P000001", TipoVehiculo.AUTO, 3));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.MOTO, 2));
        lista.agregarPrimero(servicio("F000003", TipoVehiculo.TRICICLO, 1));
        assertEquals("F000003", lista.cabeza().servicio().vehiculo().chapa());
        assertEquals("B000002", lista.cabeza().siguiente().servicio().vehiculo().chapa());
        assertEquals("P000001", lista.cabeza().siguiente().siguiente().servicio().vehiculo().chapa());
        assertNull(lista.cabeza().siguiente().siguiente().siguiente());
    }

    /** Ejemplo de la orden: el nodo de la tercera posición se elimina y el segundo pasa a apuntar al cuarto. */
    @Test
    void quitarElTercerNodoEnlazaElSegundoConElCuarto() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("W000001", TipoVehiculo.AUTO, 4));
        lista.agregarPrimero(servicio("P123456", TipoVehiculo.AUTO, 3));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.MOTO, 2));
        lista.agregarPrimero(servicio("F000003", TipoVehiculo.TRICICLO, 1));
        // Cabeza -> F000003 -> B000002 -> P123456 -> W000001
        NodoVehiculo segundo = lista.cabeza().siguiente();
        assertEquals("P123456", segundo.siguiente().servicio().vehiculo().chapa());

        assertEquals("P123456", lista.quitar("P123456").vehiculo().chapa());

        assertEquals("W000001", segundo.siguiente().servicio().vehiculo().chapa());
        assertEquals(3, lista.tamanio());
        assertNull(lista.buscar("P123456"));
    }

    @Test
    void quitarElUltimoNodoDejaSuPredecesorComoFinal() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P000001", TipoVehiculo.AUTO, 2));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.MOTO, 1));
        assertNotNull(lista.quitar("P000001"));
        assertNull(lista.cabeza().siguiente());
        assertEquals(1, lista.tamanio());
    }

    @Test
    void quitarLaCabezaHaceQueElSiguienteNodoSeaLaNuevaCabeza() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P000001", TipoVehiculo.AUTO, 2));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.MOTO, 1));
        assertNotNull(lista.quitar("B000002"));
        assertEquals("P000001", lista.cabeza().servicio().vehiculo().chapa());
    }

    @Test
    void masDe24HorasConservaSoloEstanciasDeAlMenos24HorasSinModificarLaLista() {
        ListaEnlazadaVehiculos lista = new ListaEnlazadaVehiculos();
        lista.agregarPrimero(servicio("P000001", TipoVehiculo.AUTO, 30));
        lista.agregarPrimero(servicio("B000002", TipoVehiculo.MOTO, 5));
        lista.agregarPrimero(servicio("F000003", TipoVehiculo.TRICICLO, 26));
        ListaEnlazadaVehiculos filtrada = lista.masDe24Horas(LocalDateTime.now());
        assertEquals(2, filtrada.tamanio());
        assertNull(filtrada.buscar("B000002"));
        assertEquals(3, lista.tamanio());
    }
}
