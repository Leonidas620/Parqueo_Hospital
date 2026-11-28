package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.model.Abono;

import java.sql.*;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

public class AbonoDAO {
    public List<Abono> buscarVigentes(String filtro) {
        String patron = "%" + (filtro == null ? "" : filtro.trim().toLowerCase()) + "%";
        List<Abono> filas = new ArrayList<>();
        String sql = "SELECT id, chapa, mes, anio, importe FROM abonos " +
                "WHERE make_date(anio, mes, 1) >= date_trunc('mes', CURRENT_DATE)::fecha " +
                "AND (lower(chapa) LIKE ? OR CAST(mes AS texto) LIKE ? OR CAST(anio AS texto) LIKE ?) ORDER BY anio, mes, chapa";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) filas.add(new Abono(rs.getLong("id"), rs.getString("chapa"),
                        rs.getInt("mes"), rs.getInt("anio"), rs.getDouble("importe")));
            }
            return filas;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron cargar los abonos.", e);
        }
    }

    public void crear(String chapa, int mes, int anio, double importe) {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("INSERT INTO abonos(chapa, mes, anio, importe) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, chapa.trim().toUpperCase());
            ps.setInt(2, mes);
            ps.setInt(3, anio);
            ps.setDouble(4, importe);
            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new ExcepcionParqueo("El vehículo ya tiene abono para ese mes.");
            throw new ExcepcionParqueo("No se pudo registrar el abono.", e);
        }
    }

    public void eliminar(long id) {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("DELETE FROM abonos WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() != 1) throw new ExcepcionParqueo("No se encontró el abono seleccionado.");
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo eliminar el abono.", e);
        }
    }

    public Set<YearMonth> mesesCubiertos(String chapa, YearMonth inicio, YearMonth fin) {
        Set<YearMonth> meses = new HashSet<>();
        String sql = "SELECT mes, anio FROM abonos WHERE chapa=? AND make_date(anio, mes, 1) <= ? AND make_date(anio, mes, 1) >= ?";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, chapa);
            ps.setDate(2, Date.valueOf(fin.atDay(1)));
            ps.setDate(3, Date.valueOf(inicio.atDay(1)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) meses.add(YearMonth.of(rs.getInt("anio"), rs.getInt("mes")));
            }
            return meses;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo comprobar la vigencia de los abonos.", e);
        }
    }
}
