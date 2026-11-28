package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.Cuenta;
import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.model.Rol;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CuentaDAO {
    public Optional<Cuenta> buscarPorUsuario(String usuario) {
        String sql = "SELECT id, nombre, usuario, password_hash, rol FROM cuentas WHERE lower(usuario) = ?";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, usuario.trim().toLowerCase(java.util.Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo consultar la cuenta.", e);
        }
    }

    public List<Cuenta> buscarTodos() {
        List<Cuenta> cuentas = new ArrayList<>();
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT id, nombre, usuario, password_hash, rol FROM cuentas ORDER BY nombre");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) cuentas.add(mapear(rs));
            return cuentas;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron cargar las cuentas.", e);
        }
    }

    public void crear(String nombre, String usuario, String hashContrasena, Rol rol) {
        String sql = "INSERT INTO cuentas(nombre, usuario, password_hash, rol) VALUES (?, ?, ?, ?)";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombre.trim());
            ps.setString(2, usuario.trim().toLowerCase(java.util.Locale.ROOT));
            ps.setString(3, hashContrasena);
            ps.setString(4, rol.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new ExcepcionParqueo("Ese nombre de usuario ya existe.");
            throw new ExcepcionParqueo("No se pudo crear la cuenta.", e);
        }
    }

    public void cambiarContrasena(long id, String hash) {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("UPDATE cuentas SET password_hash=? WHERE id=?")) {
            ps.setString(1, hash);
            ps.setLong(2, id);
            if (ps.executeUpdate() != 1) throw new ExcepcionParqueo("La cuenta ya no existe.");
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo cambiar la contraseña.", e);
        }
    }

    public void eliminar(long id) {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("DELETE FROM cuentas WHERE id=?")) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) throw new ExcepcionParqueo("La cuenta seleccionada ya no existe.");
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new ExcepcionParqueo("No se puede eliminar la cuenta porque tiene turnos registrados.");
            }
            throw new ExcepcionParqueo("No se pudo eliminar la cuenta.", e);
        }
    }

    private Cuenta mapear(ResultSet rs) throws SQLException {
        return new Cuenta(rs.getLong("id"), rs.getString("nombre"), rs.getString("usuario"),
                rs.getString("password_hash"), Rol.valueOf(rs.getString("rol")));
    }
}
