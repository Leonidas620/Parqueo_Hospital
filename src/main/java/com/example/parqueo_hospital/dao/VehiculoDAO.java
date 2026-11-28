package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.model.Vehiculo;
import com.example.parqueo_hospital.model.TipoVehiculo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VehiculoDAO {
    public Optional<Vehiculo> buscarPorChapa(String chapa) {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM vehiculos WHERE chapa=?")) {
            ps.setString(1, chapa.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo buscar el vehículo.", e);
        }
    }

    public List<Vehiculo> buscarTodos(String filtro) {
        String patron = "%" + (filtro == null ? "" : filtro.trim().toLowerCase()) + "%";
        String sql = "SELECT * FROM vehiculos WHERE lower(chapa) LIKE ? OR lower(tipo) LIKE ? " +
                "OR lower(propietario) LIKE ? OR lower(marca) LIKE ? ORDER BY chapa";
        List<Vehiculo> vehiculos = new ArrayList<>();
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) ps.setString(i, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) vehiculos.add(mapear(rs));
            }
            return vehiculos;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo cargar el registro global de vehículos.", e);
        }
    }

    static Vehiculo mapear(ResultSet rs) throws SQLException {
        return new Vehiculo(rs.getString("chapa"), TipoVehiculo.valueOf(rs.getString("tipo")),
                rs.getString("color"), rs.getString("marca"), rs.getString("propietario"), rs.getString("telefono"));
    }
}
