package com.example.parqueo_hospital.model;

public record Cuenta(long id, String nombreParqueador, String usuario, String hashContrasena, Rol rol) {
    @Override
    public String toString() {
        return nombreParqueador + " (" + usuario + ")";
    }
}
