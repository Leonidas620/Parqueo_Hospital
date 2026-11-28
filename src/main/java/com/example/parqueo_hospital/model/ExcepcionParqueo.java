package com.example.parqueo_hospital.model;

public class ExcepcionParqueo extends RuntimeException {
    public ExcepcionParqueo(String mensaje) {
        super(mensaje);
    }

    public ExcepcionParqueo(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
