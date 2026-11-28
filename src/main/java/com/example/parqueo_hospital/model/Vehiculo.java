package com.example.parqueo_hospital.model;

public record Vehiculo(String chapa, TipoVehiculo tipo, String color, String marca,
                      String propietario, String telefono) {
    public Vehiculo {
        chapa = chapa == null ? "" : chapa.trim().toUpperCase();
        if (tipo == null) throw new IllegalArgumentException("Seleccione el tipo de vehículo.");
        color = limpiar(color);
        marca = limpiar(marca);
        propietario = limpiar(propietario);
        telefono = limpiar(telefono);
    }

    private static String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
