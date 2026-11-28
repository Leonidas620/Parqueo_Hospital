package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.model.Tarifas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TarifasDAO {
    public Tarifas obtener() {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT tarifa_auto, tarifa_moto, tarifa_nocturna FROM tarifas WHERE id=1");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new ExcepcionParqueo("No existen tarifas configuradas en la base de datos.");
            return new Tarifas(rs.getDouble(1), rs.getDouble(2), rs.getDouble(3));
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron consultar las tarifas.", e);
        }
    }

    public void guardar(Tarifas tarifas) {
        String sql = "INSERT INTO tarifas(id, tarifa_auto, tarifa_moto, tarifa_nocturna) VALUES (1, ?, ?, ?) " +
                "ON CONFLICT(id) DO UPDATE SET tarifa_auto=excluded.tarifa_auto, tarifa_moto=excluded.tarifa_moto, tarifa_nocturna=excluded.tarifa_nocturna";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDouble(1, tarifas.tarifaAutoHora());
            ps.setDouble(2, tarifas.tarifaMotoHora());
            ps.setDouble(3, tarifas.tarifaNocturnaHora());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron guardar las tarifas.", e);
        }
    }
}
