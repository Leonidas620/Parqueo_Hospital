package com.example.parqueo_hospital.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculadoraParqueoTest {
    private final Tarifas tarifas = new Tarifas(10, 5, 3);

    @Test
    void redondeaCadaCategoriaDiurnaYNocturnaAHorasCompletas() {
        double importe = CalculadoraParqueo.calcular(
                LocalDateTime.of(2026, 1, 5, 19, 30),
                LocalDateTime.of(2026, 1, 5, 20, 30),
                tarifas, TipoVehiculo.AUTO, Set.of());
        assertEquals(13, importe);
    }

    @Test
    void elAbonoCubreTodoElMesCalendarioQueCoincide() {
        double importe = CalculadoraParqueo.calcular(
                LocalDateTime.of(2026, 1, 31, 23, 0),
                LocalDateTime.of(2026, 2, 1, 1, 0),
                tarifas, TipoVehiculo.AUTO, Set.of(YearMonth.of(2026, 1)));
        assertEquals(3, importe);
    }

    @Test
    void cobraHorasCompletasPorElRestoDiurno() {
        double importe = CalculadoraParqueo.calcular(
                LocalDateTime.of(2026, 1, 5, 9, 40),
                LocalDateTime.of(2026, 1, 5, 12, 5),
                tarifas, TipoVehiculo.AUTO, Set.of());
        assertEquals(30, importe);
    }

    @Test
    void elCobroInformaHorasDiurnasYNocturnasPorSeparado() {
        // 08:00 a 21:30 del mismo día: 12 h diurnas y 2 h nocturnas (20:00 a 21:30 redondeado).
        Cobro cobro = CalculadoraParqueo.cobro(
                LocalDateTime.of(2026, 1, 5, 8, 0),
                LocalDateTime.of(2026, 1, 5, 21, 30),
                tarifas, TipoVehiculo.AUTO, Set.of());
        assertEquals(12, cobro.horasDiurnas());
        assertEquals(2, cobro.horasNocturnas());
        assertEquals(14, cobro.totalHoras());
        assertEquals(12 * 10 + 2 * 3, cobro.importe());
    }

    @Test
    void lasMotosUsanSuPropiaTarifaPorHora() {
        double importe = CalculadoraParqueo.calcular(
                LocalDateTime.of(2026, 1, 5, 9, 0),
                LocalDateTime.of(2026, 1, 5, 11, 0),
                tarifas, TipoVehiculo.MOTO, Set.of());
        assertEquals(10, importe);
    }

    @Test
    void losTriciclosPaganLaTarifaDeAuto() {
        double importe = CalculadoraParqueo.calcular(
                LocalDateTime.of(2026, 1, 5, 9, 0),
                LocalDateTime.of(2026, 1, 5, 11, 0),
                tarifas, TipoVehiculo.TRICICLO, Set.of());
        assertEquals(20, importe);
    }

    @Test
    void unaEstanciaAbonadaNoGeneraCobro() {
        Cobro cobro = CalculadoraParqueo.cobro(
                LocalDateTime.of(2026, 1, 5, 9, 0),
                LocalDateTime.of(2026, 1, 5, 18, 0),
                tarifas, TipoVehiculo.AUTO, Set.of(YearMonth.of(2026, 1)));
        assertEquals(0, cobro.totalHoras());
        assertEquals(0, cobro.importe());
    }

    @Test
    void elMesSiguienteSinAbonoSeCobraDesdeMedianoche() {
        // Abonado en enero: de 00:00 a 01:00 de febrero son 1 h nocturna.
        Cobro cobro = CalculadoraParqueo.cobro(
                LocalDateTime.of(2026, 1, 31, 23, 0),
                LocalDateTime.of(2026, 2, 1, 1, 0),
                tarifas, TipoVehiculo.AUTO, Set.of(YearMonth.of(2026, 1)));
        assertEquals(1, cobro.horasNocturnas());
        assertEquals(0, cobro.horasDiurnas());
    }
}
