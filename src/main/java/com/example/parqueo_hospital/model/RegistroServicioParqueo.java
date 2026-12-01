package com.example.parqueo_hospital.model;

import java.time.LocalDateTime;

public record RegistroServicioParqueo(long id, Vehiculo vehiculo, LocalDateTime entradaEn,
                                  LocalDateTime salidaEn, double tarifaHora, double importe,
                                  String nombreParqueador, long turnoId) {

    public boolean superaLas24Horas(LocalDateTime ahora) {
        return !entradaEn.plusHours(24).isAfter(ahora);
    }
}
