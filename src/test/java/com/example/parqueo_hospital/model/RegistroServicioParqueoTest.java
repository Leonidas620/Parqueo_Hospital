package com.example.parqueo_hospital.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistroServicioParqueoTest {
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 28, 12, 0);

    private RegistroServicioParqueo entradoEn(LocalDateTime entrada) {
        return new RegistroServicioParqueo(1, new Vehiculo("P123456", TipoVehiculo.AUTO, "Azul", "Kia", "Dueño", "55550002"),
                entrada, null, 0, 0, "Parqueador", 1);
    }

    @Test
    void conMenosDe24HorasNoSuperaElLimite() {
        assertFalse(entradoEn(AHORA.minusHours(23).minusMinutes(59)).superaLas24Horas(AHORA));
        assertFalse(entradoEn(AHORA).superaLas24Horas(AHORA));
    }

    @Test
    void conExactamente24HorasOMasSuperaElLimite() {
        assertTrue(entradoEn(AHORA.minusHours(24)).superaLas24Horas(AHORA));
        assertTrue(entradoEn(AHORA.minusDays(3)).superaLas24Horas(AHORA));
    }
}
