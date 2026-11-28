package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.ExcepcionParqueo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class BaseDatos {
    private static final String URL_POR_DEFECTO = "jdbc:postgresql://localhost:5432/parqueo_hospital";

    private BaseDatos() { }

    public static Connection conectar() throws SQLException {
        String url = System.getenv().getOrDefault("PARKING_DB_URL", URL_POR_DEFECTO);
        String usuario = System.getenv().getOrDefault("PARKING_DB_USER", "postgres");
        String contrasena = System.getenv().getOrDefault("PARKING_DB_PASSWORD", "postgres");
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(url, usuario, contrasena);
    }

    public static void verificarConexion() {
        try (Connection ignorada = conectar()) {
            // Opening the connection verifies the configured JDBC credentials.
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo conectar con PostgreSQL. Revise las variables PARKING_DB_URL, PARKING_DB_USER y PARKING_DB_PASSWORD.", e);
        }
    }
}
