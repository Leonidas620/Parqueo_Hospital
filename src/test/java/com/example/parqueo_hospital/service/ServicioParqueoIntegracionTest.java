package com.example.parqueo_hospital.service;

import com.example.parqueo_hospital.dao.BaseDatos;
import com.example.parqueo_hospital.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas con la base de datos real. Solo se ejecutan si existe la variable de entorno
 * PARKING_DB_URL (la misma que usa la aplicación); apunte a una base de datos de pruebas.
 */
@EnabledIfEnvironmentVariable(named = "PARKING_DB_URL", matches = ".+")
class ServicioParqueoIntegracionTest {
    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static String chapaAleatoria() {
        return "P" + String.format("%06d", (int) (Math.random() * 1_000_000));
    }

    private static void sql(String consulta, Object... argumentos) throws Exception {
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(consulta)) {
            for (int i = 0; i < argumentos.length; i++) ps.setObject(i + 1, argumentos[i]);
            ps.executeUpdate();
        }
    }

    private static double escalar(String consulta, Object... argumentos) throws Exception {
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(consulta)) {
            for (int i = 0; i < argumentos.length; i++) ps.setObject(i + 1, argumentos[i]);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getDouble(1);
            }
        }
    }

    private Cuenta nuevoParqueador(ServicioParqueo servicio, String nombre) {
        String usuario = nombre.toLowerCase() + sufijo();
        servicio.crearCuenta(nombre, usuario, "1234", Rol.PARKER);
        return servicio.iniciarSesion(usuario, "1234".toCharArray()).orElseThrow();
    }

    @Test
    void elImporteVaAlTurnoDeQuienCobraYNoDeQuienRecibioElVehiculo() throws Exception {
        ServicioParqueo servicio = new ServicioParqueo();
        Cuenta receptor = nuevoParqueador(servicio, "Recibe");
        Cuenta cobrador = nuevoParqueador(servicio, "Cobra");
        String chapa = chapaAleatoria();

        Turno turnoReceptor = servicio.abrirTurno(receptor);
        servicio.registrarEntrada(chapa, TipoVehiculo.AUTO, "Rojo", "Lada", "Dueño", "55555555", turnoReceptor);
        sql("UPDATE servicios SET hora_entrada = hora_entrada - interval '3 hours' WHERE chapa=? AND hora_salida IS NULL", chapa);
        servicio = new ServicioParqueo(); // reinicio: la lista se reconstruye con la hora ajustada
        Turno turnoCajero = servicio.abrirTurno(cobrador);
        assertEquals(0, servicio.cerrarTurno(turnoReceptor).turno().total());

        ResumenSalida salida = servicio.registrarSalida(chapa, turnoCajero);
        assertTrue(salida.servicio().importe() > 0);
        assertEquals("Cobra", salida.servicio().nombreParqueador());

        ResumenTurno cerrado = servicio.cerrarTurno(turnoCajero);
        assertEquals(salida.servicio().importe(), cerrado.turno().total());
        assertEquals(1, cerrado.servicios());
    }

    @Test
    void unTurnoCerradoNoPermiteRegistrarEntradasNiSalidas() {
        ServicioParqueo servicio = new ServicioParqueo();
        Cuenta parqueador = nuevoParqueador(servicio, "Cierra");
        Turno turno = servicio.abrirTurno(parqueador);
        servicio.cerrarTurno(turno);
        assertThrows(ExcepcionParqueo.class,
                () -> servicio.registrarEntrada(chapaAleatoria(), TipoVehiculo.AUTO, "c", "m", "o", "55555555", turno));
        assertThrows(ExcepcionParqueo.class, () -> servicio.registrarSalida("P000000", turno));
    }

    @Test
    void unTurnoNocturnoConservaLoDeServiciosQueSalieronAntesDeMedianoche() throws Exception {
        ServicioParqueo servicio = new ServicioParqueo();
        Cuenta parqueador = nuevoParqueador(servicio, "Noche");
        String chapa = chapaAleatoria();
        sql("INSERT INTO vehiculos VALUES (?, 'AUTO', 'Azul', 'Kia', 'Luis', '55555555') ON CONFLICT DO NOTHING", chapa);
        sql("INSERT INTO turnos(fecha, parqueador_id, hora_inicio) VALUES ('2026-03-10', ?, '2026-03-10 20:00')", parqueador.id());
        long turnoId = (long) escalar("SELECT id FROM turnos WHERE parqueador_id=? AND hora_fin IS NULL", parqueador.id());
        sql("INSERT INTO servicios(chapa, hora_entrada, hora_salida, tarifa_aplicada, importe, turno_id) "
                + "VALUES (?, '2026-03-10 20:30', '2026-03-10 23:30', 100, 300, ?)", chapa, turnoId);

        ResumenTurno cerrado = new com.example.parqueo_hospital.dao.TurnoDAO()
                .cerrar(turnoId, LocalDateTime.of(2026, 3, 11, 6, 0));
        assertEquals(300, cerrado.turno().total());
    }

    @Test
    void laCapacidadEsConfigurableYNoPuedeQuedarPorDebajoDeLosVehiculosDentro() {
        ServicioParqueo servicio = new ServicioParqueo();
        Capacidad original = servicio.capacidad();
        try {
            int autos = servicio.ocupacionAutosActual();
            int motos = servicio.ocupacionMotosActual();
            servicio.actualizarCapacidad(autos + 3, motos + 2);
            assertEquals(new Capacidad(autos + 3, motos + 2), servicio.capacidad());
            if (autos > 0) assertThrows(ExcepcionParqueo.class, () -> servicio.actualizarCapacidad(autos - 1, motos + 2));
        } finally {
            servicio.actualizarCapacidad(original.autos(), original.motos());
        }
    }

    @Test
    void cualquierChapaPuedeAbonarseSinRegistroPrevioPeroNoDosVecesEnElMismoMes() {
        ServicioParqueo servicio = new ServicioParqueo();
        String chapa = chapaAleatoria();
        servicio.crearAbono(chapa, 7, 2031, 500);
        assertThrows(ExcepcionParqueo.class, () -> servicio.crearAbono(chapa, 7, 2031, 500));
        assertThrows(IllegalArgumentException.class, () -> servicio.crearAbono("X12", 7, 2031, 500));
    }

    @Test
    void unVehiculoQueRegresaActualizaSusDatosEnElRegistroGlobal() throws Exception {
        ServicioParqueo servicio = new ServicioParqueo();
        Cuenta parqueador = nuevoParqueador(servicio, "Datos");
        Turno turno = servicio.abrirTurno(parqueador);
        String chapa = chapaAleatoria();
        servicio.registrarEntrada(chapa, TipoVehiculo.AUTO, "Rojo", "Lada", "Dueño Uno", "11111111", turno);
        servicio.registrarSalida(chapa, turno);
        servicio.registrarEntrada(chapa, TipoVehiculo.AUTO, "Verde", "Kia", "Dueño Dos", "22222222", turno);
        try (Connection c = BaseDatos.conectar(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT color, marca, propietario, telefono FROM vehiculos WHERE chapa='" + chapa + "'")) {
            assertTrue(rs.next());
            assertEquals("Verde", rs.getString(1));
            assertEquals("Kia", rs.getString(2));
            assertEquals("Dueño Dos", rs.getString(3));
            assertEquals("22222222", rs.getString(4));
        } finally {
            servicio.registrarSalida(chapa, turno);
        }
    }
}
