package com.example.parqueo_hospital.model;

/** Turno ya cerrado junto con la cantidad de servicios que cobró. */
public record ResumenTurno(Turno turno, int servicios) {
}
