package com.example.parqueo_hospital.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Turno(long id, LocalDate fecha, String nombreParqueador,
                    LocalDateTime iniciadoEn, LocalDateTime finalizadoEn, double total) {
}
