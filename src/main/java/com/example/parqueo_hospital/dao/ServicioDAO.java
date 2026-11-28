package com.example.parqueo_hospital.dao;

import com.example.parqueo_hospital.model.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Un servicio queda sin turno mientras el vehículo está dentro. Al registrar la salida se le asigna
 * el turno de quien cobra, de modo que el importe suma al turno correcto.
 */
public class ServicioDAO {
    private static final String SELECCION_REGISTRO = "SELECT s.id, s.chapa, s.hora_entrada, s.hora_salida, s.tarifa_aplicada, s.importe, "
            + "COALESCE(s.turno_id, 0) AS turno_id, COALESCE(c.nombre, '') AS parqueador, "
            + "v.tipo, v.color, v.marca, v.propietario, v.telefono "
            + "FROM servicios s JOIN vehiculos v ON v.chapa=s.chapa "
            + "LEFT JOIN turnos t ON t.id=s.turno_id LEFT JOIN cuentas c ON c.id=t.parqueador_id ";

    public List<RegistroServicioParqueo> activos() {
        List<RegistroServicioParqueo> filas = new ArrayList<>();
        try (Connection c = BaseDatos.conectar();
             PreparedStatement ps = c.prepareStatement(SELECCION_REGISTRO + "WHERE s.hora_salida IS NULL ORDER BY s.id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) filas.add(mapear(rs));
            return filas;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron reconstruir los vehículos presentes.", e);
        }
    }

    public Optional<RegistroServicioParqueo> activoPorChapa(String chapa) {
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(
                SELECCION_REGISTRO + "WHERE s.hora_salida IS NULL AND s.chapa=?")) {
            ps.setString(1, chapa.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo consultar el servicio activo.", e);
        }
    }

    public RegistroServicioParqueo registrarEntrada(Vehiculo vehiculo, LocalDateTime momento) {
        String insertarVehiculo = "INSERT INTO vehiculos(chapa, tipo, color, marca, propietario, telefono) VALUES (?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(chapa) DO UPDATE SET tipo=EXCLUDED.tipo, color=EXCLUDED.color, marca=EXCLUDED.marca, "
                + "propietario=EXCLUDED.propietario, telefono=EXCLUDED.telefono";
        String insertarServicio = "INSERT INTO servicios(chapa, hora_entrada, tarifa_aplicada, importe) VALUES (?, ?, ?, 0) RETURNING id";
        try (Connection c = BaseDatos.conectar()) {
            c.setAutoCommit(false);
            try {
                int capacidadAutos;
                int capacidadMotos;
                // Bloquear la fila de capacidad serializa las entradas simultáneas.
                try (PreparedStatement bloqueo = c.prepareStatement(
                        "SELECT capacidad_autos, capacidad_motos FROM capacidad WHERE id=1 FOR UPDATE");
                     ResultSet rs = bloqueo.executeQuery()) {
                    if (!rs.next()) throw new ExcepcionParqueo("No existe una capacidad configurada en la base de datos.");
                    capacidadAutos = rs.getInt(1);
                    capacidadMotos = rs.getInt(2);
                }
                try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM servicios WHERE chapa=? AND hora_salida IS NULL")) {
                    ps.setString(1, vehiculo.chapa());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) throw new ExcepcionParqueo("Ese vehículo ya está dentro del parqueo.");
                    }
                }
                if (vehiculo.tipo().usaEspacioAuto() && contarActivos(c, true) >= capacidadAutos) {
                    throw new ExcepcionParqueo("No quedan espacios disponibles para autos o triciclos.");
                }
                if (!vehiculo.tipo().usaEspacioAuto() && contarActivos(c, false) >= capacidadMotos) {
                    throw new ExcepcionParqueo("No quedan espacios disponibles para motos.");
                }
                // Si el vehículo ya figuraba en el registro global, sus datos se actualizan.
                try (PreparedStatement ps = c.prepareStatement(insertarVehiculo)) {
                    ps.setString(1, vehiculo.chapa());
                    ps.setString(2, vehiculo.tipo().name());
                    ps.setString(3, vehiculo.color());
                    ps.setString(4, vehiculo.marca());
                    ps.setString(5, vehiculo.propietario());
                    ps.setString(6, vehiculo.telefono());
                    ps.executeUpdate();
                }
                double tarifaHora = vehiculo.tipo() == TipoVehiculo.MOTO
                        ? escalarDouble(c, "SELECT tarifa_moto FROM tarifas WHERE id=1")
                        : escalarDouble(c, "SELECT tarifa_auto FROM tarifas WHERE id=1");
                long id;
                try (PreparedStatement ps = c.prepareStatement(insertarServicio)) {
                    ps.setString(1, vehiculo.chapa());
                    ps.setTimestamp(2, Timestamp.valueOf(momento));
                    ps.setDouble(3, tarifaHora);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        id = rs.getLong(1);
                    }
                }
                c.commit();
                return new RegistroServicioParqueo(id, vehiculo, momento, null, tarifaHora, 0, "", 0);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                if (e instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                    throw new ExcepcionParqueo("Ese vehículo ya está dentro del parqueo.");
                }
                if (e instanceof SQLException sql) throw new ExcepcionParqueo("No se pudo registrar la entrada.", sql);
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudo acceder a la base de datos al registrar la entrada.", e);
        }
    }

    /** Cierra el servicio activo de la chapa y lo asigna al turno de quien cobra. */
    public RegistroServicioParqueo registrarSalida(String chapa, LocalDateTime momento, double tarifaHora,
                                             double importe, long turnoCobroId) {
        String sql = "UPDATE servicios SET hora_salida=?, tarifa_aplicada=?, importe=?, turno_id=? "
                + "WHERE chapa=? AND hora_salida IS NULL RETURNING id";
        try (Connection c = BaseDatos.conectar()) {
            long id;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(momento));
                ps.setDouble(2, tarifaHora);
                ps.setDouble(3, importe);
                ps.setLong(4, turnoCobroId);
                ps.setString(5, chapa.trim().toUpperCase());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ExcepcionParqueo("No se encontró un vehículo presente con esa chapa.");
                    id = rs.getLong(1);
                }
            }
            try (PreparedStatement ps = c.prepareStatement(SELECCION_REGISTRO + "WHERE s.id=?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return mapear(rs);
                }
            }
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new ExcepcionParqueo("No hay un turno abierto válido para registrar la salida.");
            }
            throw new ExcepcionParqueo("No se pudo registrar la salida.", e);
        }
    }

    public List<RegistroServicioParqueo> buscarTodos(String filtro) {
        String patron = "%" + (filtro == null ? "" : filtro.trim().toLowerCase()) + "%";
        List<RegistroServicioParqueo> filas = new ArrayList<>();
        String sql = SELECCION_REGISTRO + "WHERE lower(s.chapa) LIKE ? OR lower(c.nombre) LIKE ? ORDER BY s.id DESC";
        try (Connection c = BaseDatos.conectar(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) filas.add(mapear(rs));
            }
            return filas;
        } catch (SQLException e) {
            throw new ExcepcionParqueo("No se pudieron cargar los servicios.", e);
        }
    }

    private int contarActivos(Connection c, boolean espacioAuto) throws SQLException {
        String sql = "SELECT COUNT(*) FROM servicios s JOIN vehiculos v ON v.chapa=s.chapa WHERE s.hora_salida IS NULL AND "
                + (espacioAuto ? "v.tipo IN ('AUTO','TRICICLO')" : "v.tipo='MOTO'");
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private double escalarDouble(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new SQLException("No existen tarifas configuradas.");
            return rs.getDouble(1);
        }
    }

    private RegistroServicioParqueo mapear(ResultSet rs) throws SQLException {
        Vehiculo vehiculo = VehiculoDAO.mapear(rs);
        Timestamp salida = rs.getTimestamp("hora_salida");
        return new RegistroServicioParqueo(rs.getLong("id"), vehiculo, rs.getTimestamp("hora_entrada").toLocalDateTime(),
                salida == null ? null : salida.toLocalDateTime(), rs.getDouble("tarifa_aplicada"),
                rs.getDouble("importe"), rs.getString("parqueador"), rs.getLong("turno_id"));
    }
}
