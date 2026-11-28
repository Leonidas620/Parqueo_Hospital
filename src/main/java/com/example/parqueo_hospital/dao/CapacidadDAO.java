package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.Capacidad;
import com.example.parqueo_hospital.model.ExcepcionParqueo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CapacidadDAO {
    public Capacidad obtener() {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT capacidad_autos, capacidad_motos FROM capacidad WHERE id=1");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new ExcepcionParqueo("No existe una capacidad configurada en la base de datos.");
            return new Capacidad(rs.getInt(1), rs.getInt(2));
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo consultar la capacidad. Verifique que la base de datos esté actualizada.", e);
        }
    }

    public void guardar(Capacidad capacidad) {
        String sql = "INSERT INTO capacidad(id, capacidad_autos, capacidad_motos) VALUES (1, ?, ?) "
                + "ON CONFLICT(id) DO UPDATE SET capacidad_autos=EXCLUDED.capacidad_autos, capacidad_motos=EXCLUDED.capacidad_motos";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, capacidad.autos());
            ps.setInt(2, capacidad.motos());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo guardar la capacidad.", e);
        }
    }
}
