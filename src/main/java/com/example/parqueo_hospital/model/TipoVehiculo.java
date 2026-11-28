package com.example.parqueo_hospital.model;

public enum TipoVehiculo {
    AUTO("Auto", true),
    TRICICLO("Triciclo", true),
    MOTO("Moto", false);

    private final String etiqueta;
    private final boolean espacioAuto;

    TipoVehiculo(String etiqueta, boolean espacioAuto) {
        this.etiqueta = etiqueta;
        this.espacioAuto = espacioAuto;
    }

    public boolean usaEspacioAuto() {
        return espacioAuto;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
