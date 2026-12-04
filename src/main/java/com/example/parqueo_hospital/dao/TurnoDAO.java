package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.model.ParqueadorServicios;
import com.example.parqueo_hospital.model.Turno;
import com.example.parqueo_hospital.model.ResumenTurno;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TurnoDAO {
    public Turno abrir(long parqueadorId, String nombreParqueador) {
        LocalDateTime ahora = LocalDateTime.now();
        String sql = "INSERT INTO turnos(fecha, parqueador_id, hora_inicio) VALUES (?, ?, ?) RETURNING id";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(ahora.toLocalDate()));
            ps.setLong(2, parqueadorId);
            ps.setTimestamp(3, Timestamp.valueOf(ahora));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Turno(rs.getLong("id"), ahora.toLocalDate(), nombreParqueador, ahora, null, 0);
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new ExcepcionParqueo("Ya existe un turno abierto para este usuario.");
            throw new ExcepcionParqueo("No se pudo abrir el turno.", e);
        }
    }

    public Optional<Turno> buscarAbierto(long parqueadorId) {
        String sql = "SELECT t.id, t.fecha, t.hora_inicio, c.nombre FROM turnos t JOIN cuentas c ON c.id=t.parqueador_id WHERE t.parqueador_id=? AND t.hora_fin IS NULL";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, parqueadorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new Turno(rs.getLong("id"), rs.getDate("fecha").toLocalDate(),
                        rs.getString("nombre"), rs.getTimestamp("hora_inicio").toLocalDateTime(), null, 0));
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo consultar el turno abierto.", e);
        }
    }

    public boolean estaAbierto(long turnoId) {
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM turnos WHERE id=? AND hora_fin IS NULL")) {
            ps.setLong(1, turnoId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo comprobar el estado del turno.", e);
        }
    }

    /**
     * Cierra el turno. El total es la suma de los importes de los servicios que se cobraron en él
     * (cada servicio queda asignado al turno de quien registró su salida).
     */
    public ResumenTurno cerrar(long turnoId, LocalDateTime finalizadoEn) {
        String sql = "UPDATE turnos t SET hora_fin=?, total=COALESCE((SELECT SUM(s.importe) FROM servicios s WHERE s.turno_id=t.id), 0) "
                + "WHERE t.id=? AND t.hora_fin IS NULL RETURNING t.fecha, t.hora_inicio, t.hora_fin, t.total, "
                + "(SELECT c.nombre FROM cuentas c WHERE c.id=t.parqueador_id) AS parqueador, "
                + "(SELECT COUNT(*) FROM servicios s WHERE s.turno_id=t.id) AS servicios";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(finalizadoEn));
            ps.setLong(2, turnoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ExcepcionParqueo("No existe un turno abierto para cuadrar.");
                Turno turno = new Turno(turnoId, rs.getDate("fecha").toLocalDate(), rs.getString("parqueador"),
                        rs.getTimestamp("hora_inicio").toLocalDateTime(), rs.getTimestamp("hora_fin").toLocalDateTime(),
                        rs.getDouble("total"));
                return new ResumenTurno(turno, rs.getInt("servicios"));
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo cerrar el turno.", e);
        }
    }

    public List<Turno> buscarTodos(String filtro) {
        String patron = "%" + (filtro == null ? "" : filtro.trim().toLowerCase()) + "%";
        String sql = "SELECT t.id, t.fecha, t.hora_inicio, t.hora_fin, t.total, c.nombre AS parqueador FROM turnos t "
                + "JOIN cuentas c ON c.id=t.parqueador_id WHERE CAST(t.fecha AS text) LIKE ? OR lower(c.nombre) LIKE ? ORDER BY t.id DESC";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            return leerTurnos(ps);
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron cargar los turnos.", e);
        }
    }

    public List<Turno> buscarDelDia(LocalDate fecha) {
        String sql = "SELECT t.id, t.fecha, t.hora_inicio, t.hora_fin, t.total, c.nombre AS parqueador FROM turnos t "
                + "JOIN cuentas c ON c.id=t.parqueador_id WHERE t.fecha=? ORDER BY t.hora_inicio";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            return leerTurnos(ps);
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron consultar los turnos del día.", e);
        }
    }

    /** Cantidad de servicios cobrados por cada parqueador durante el mes indicado. */
    public List<ParqueadorServicios> serviciosPorParqueador(int mes, int anio) {
        LocalDate desde = LocalDate.of(anio, mes, 1);
        LocalDate hasta = desde.plusMonths(1);
        String sql = "SELECT c.nombre AS parqueador, COUNT(s.id) AS servicios "
                + "FROM servicios s JOIN turnos t ON t.id=s.turno_id JOIN cuentas c ON c.id=t.parqueador_id "
                + "WHERE s.hora_salida >= ? AND s.hora_salida < ? "
                + "GROUP BY c.id, c.nombre ORDER BY c.nombre";
        List<ParqueadorServicios> filas = new ArrayList<>();
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(desde.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(hasta.atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new ParqueadorServicios(rs.getString("parqueador"), rs.getInt("servicios")));
                }
            }
            return filas;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron contar los servicios por parqueador.", e);
        }
    }

    /** Servicios cobrados en los turnos cerrados de una fecha. */
    public int cantidadServiciosDeTurnosCerradosEn(LocalDate fecha) {
        String sql = "SELECT COUNT(*) FROM servicios s JOIN turnos t ON t.id=s.turno_id WHERE t.fecha=? AND t.hora_fin IS NOT NULL";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron contar los servicios del día.", e);
        }
    }

    private List<Turno> leerTurnos(PreparedStatement ps) throws SQLException {
        List<Turno> filas = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp fin = rs.getTimestamp("hora_fin");
                filas.add(new Turno(rs.getLong("id"), rs.getDate("fecha").toLocalDate(), rs.getString("parqueador"),
                        rs.getTimestamp("hora_inicio").toLocalDateTime(), fin == null ? null : fin.toLocalDateTime(),
                        rs.getDouble("total")));
            }
        }
        return filas;
    }
}
