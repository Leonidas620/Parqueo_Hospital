package com.example.parqueo_hospital.ui;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormatosTest {
    @Test
    void duracionMenorDeUnaHoraSeMuestraEnMinutos() {
        assertEquals("0 min", Formatos.duracion(Duration.ZERO));
        assertEquals("59 min", Formatos.duracion(Duration.ofMinutes(59)));
    }

    @Test
    void duracionDeUnaHoraOMasSeMuestraEnHorasYMinutos() {
        assertEquals("1 h 00 min", Formatos.duracion(Duration.ofMinutes(60)));
        assertEquals("2 h 25 min", Formatos.duracion(Duration.ofHours(2).plusMinutes(25)));
        assertEquals("26 h 05 min", Formatos.duracion(Duration.ofHours(26).plusMinutes(5)));
    }

    @Test
    void duracionesNegativasONulasSeMuestranComoCero() {
        assertEquals("0 min", Formatos.duracion(Duration.ofMinutes(-5)));
        assertEquals("0 min", Formatos.duracion(null));
    }

    @Test
    void fechaHoraCortaUsaDiaMesYHoraMilitar() {
        assertEquals("27/11 09:40", Formatos.fechaHoraCorta(LocalDateTime.of(2026, 11, 27, 9, 40)));
        assertEquals("", Formatos.fechaHoraCorta(null));
    }
}
