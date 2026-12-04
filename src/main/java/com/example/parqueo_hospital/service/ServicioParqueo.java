package com.example.parqueo_hospital.service;

import com.example.parqueo_hospital.dao.*;
import com.example.parqueo_hospital.model.*;
import com.example.parqueo_hospital.structures.ColaParqueadores;
import com.example.parqueo_hospital.structures.ListaEnlazadaVehiculos;
import com.example.parqueo_hospital.util.HashContrasenas;
import com.example.parqueo_hospital.util.EscritorReportes;
import com.example.parqueo_hospital.util.Validadores;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ServicioParqueo {
    private final CuentaDAO cuentasDao = new CuentaDAO();
    private final VehiculoDAO vehiculosDao = new VehiculoDAO();
    private final ServicioDAO serviciosDao = new ServicioDAO();
    private final TurnoDAO turnosDao = new TurnoDAO();
    private final TarifasDAO tarifasDao = new TarifasDAO();
    private final CapacidadDAO capacidadesDao = new CapacidadDAO();
    private final AbonoDAO abonosDao = new AbonoDAO();
    private final CuadreDiarioDAO cuadresDao = new CuadreDiarioDAO();
    private final ListaEnlazadaVehiculos listaPresentes = new ListaEnlazadaVehiculos();
    private Capacidad capacidad;

    public ServicioParqueo() {
        reconstruirListaPresentes();
        capacidad = capacidadesDao.obtener();
    }

    public Optional<Cuenta> iniciarSesion(String usuario, char[] contrasena) {
        Optional<Cuenta> cuenta = cuentasDao.buscarPorUsuario(usuario);
        Optional<Cuenta> autenticada = cuenta.filter(valor -> HashContrasenas.verificar(contrasena, valor.hashContrasena()));
        if (autenticada.isPresent() && autenticada.get().hashContrasena().startsWith("sha256$")) {
            Cuenta antigua = autenticada.get();
            String hashActualizado = HashContrasenas.generarHash(contrasena);
            cuentasDao.cambiarContrasena(antigua.id(), hashActualizado);
            return Optional.of(new Cuenta(antigua.id(), antigua.nombreParqueador(), antigua.usuario(), hashActualizado, antigua.rol()));
        }
        return autenticada;
    }

    /** Reconstruye la lista enlazada desde la base de datos: el más reciente queda en la cabeza. */
    public void reconstruirListaPresentes() {
        for (RegistroServicioParqueo registro : serviciosDao.activos()) listaPresentes.agregarPrimero(registro);
    }

    public ListaEnlazadaVehiculos presentes() {
        return listaPresentes;
    }

    public List<Vehiculo> vehiculos(String filtro) {
        return vehiculosDao.buscarTodos(filtro);
    }

    public List<RegistroServicioParqueo> registrosServicio(String filtro) {
        return serviciosDao.buscarTodos(filtro);
    }

    public List<Turno> registrosTurno(String filtro) {
        return turnosDao.buscarTodos(filtro);
    }

    public List<Cuenta> cuentas() {
        return cuentasDao.buscarTodos();
    }

    public List<Abono> abonos(String filtro) {
        return abonosDao.buscarVigentes(filtro);
    }

    public Tarifas tarifas() {
        return tarifasDao.obtener();
    }

    public Capacidad capacidad() {
        return capacidad;
    }

    // ------------------------------------------------------------------
    // Turnos, entradas y salidas
    // ------------------------------------------------------------------

    public Turno abrirTurno(Cuenta cuenta) {
        return turnosDao.buscarAbierto(cuenta.id()).orElseGet(() -> turnosDao.abrir(cuenta.id(), cuenta.nombreParqueador()));
    }

    public RegistroServicioParqueo registrarEntrada(String chapa, TipoVehiculo tipo, String color, String marca,
                                      String propietario, String telefono, Turno turno) {
        exigirTurnoAbierto(turno);
        Vehiculo vehiculo = new Vehiculo(Validadores.chapa(chapa), tipo,
                Validadores.requerido(color, "Color"), Validadores.requerido(marca, "Marca"),
                Validadores.propietario(propietario), Validadores.telefono(telefono));
        RegistroServicioParqueo registro = serviciosDao.registrarEntrada(vehiculo, LocalDateTime.now());
        listaPresentes.agregarPrimero(registro);
        return registro;
    }

    /** Registra la salida; el importe suma al turno de quien cobra ({@codigo turno}). */
    public ResumenSalida registrarSalida(String chapa, Turno turno) {
        exigirTurnoAbierto(turno);
        String normalizada = Validadores.chapa(chapa);
        RegistroServicioParqueo activo = listaPresentes.buscar(normalizada);
        if (activo == null) throw new ExcepcionParqueo("No se encontró un vehículo presente con esa chapa.");
        LocalDateTime ahora = LocalDateTime.now();
        Tarifas tarifasActuales = tarifasDao.obtener();
        Set<YearMonth> cubiertos = abonosDao.mesesCubiertos(normalizada,
                YearMonth.from(activo.entradaEn()), YearMonth.from(ahora));
        Cobro cobro = CalculadoraParqueo.cobro(activo.entradaEn(), ahora, tarifasActuales,
                activo.vehiculo().tipo(), cubiertos);
        double tarifaHora = tarifasActuales.porHoraPara(activo.vehiculo().tipo());
        RegistroServicioParqueo cerrado = serviciosDao.registrarSalida(normalizada, ahora, tarifaHora, cobro.importe(), turno.id());
        listaPresentes.quitar(normalizada);
        Path recibo = null;
        try {
            recibo = EscritorReportes.servicio(cerrado);
        } catch (ExcepcionParqueo e) {
            // La salida ya quedó registrada; solo falló el archivo del recibo.
        }
        return new ResumenSalida(cerrado, cobro, recibo);
    }

    public ResumenTurno cerrarTurno(Turno turno) {
        return turnosDao.cerrar(turno.id(), LocalDateTime.now());
    }

    private void exigirTurnoAbierto(Turno turno) {
        if (turno == null || !turnosDao.estaAbierto(turno.id())) {
            throw new ExcepcionParqueo("Su turno está cerrado: no puede registrar entradas ni salidas.");
        }
    }

    public int ocupacionAutosActual() {
        return listaPresentes.contar(TipoVehiculo.AUTO) + listaPresentes.contar(TipoVehiculo.TRICICLO);
    }

    public int ocupacionMotosActual() {
        return listaPresentes.contar(TipoVehiculo.MOTO);
    }

    // ------------------------------------------------------------------
    // Cuadre del día
    // ------------------------------------------------------------------

    /** Suma los totales de los turnos cerrados de hoy y guarda el archivo del cuadre. */
    public CuadreDia cuadrarDia() {
        LocalDate hoy = LocalDate.now();
        List<Turno> turnosDelDia = turnosDao.buscarDelDia(hoy);
        double total = 0;
        int abiertos = 0;
        for (Turno turno : turnosDelDia) {
            if (turno.finalizadoEn() == null) abiertos++;
            else total += turno.total();
        }
        int cantidadServicios = turnosDao.cantidadServiciosDeTurnosCerradosEn(hoy);
        Path archivo = EscritorReportes.diario(hoy, turnosDelDia, total, cantidadServicios);
        cuadresDao.guardar(hoy, total);
        return new CuadreDia(archivo, turnosDelDia.size(), abiertos, cantidadServicios, total);
    }

    public boolean estaCerradoHoy() {
        return cuadresDao.estaCerrado(LocalDate.now());
    }

    /**
     * Devuelve los parqueadores del mes ordenados de mayor a menor cantidad de servicios.
     * Cada parqueador que llega de la consulta se inserta en la cola en su posición.
     */
    public ColaParqueadores mejoresParqueadores(int mes, int anio) {
        if (mes < 1 || mes > 12) throw new IllegalArgumentException("El mes debe estar entre 1 y 12.");
        if (anio < 2000 || anio > 2200) throw new IllegalArgumentException("El año no es válido.");
        ColaParqueadores ranking = new ColaParqueadores();
        for (ParqueadorServicios parqueador : turnosDao.serviciosPorParqueador(mes, anio)) {
            ranking.insertar(parqueador);
        }
        return ranking;
    }

    // ------------------------------------------------------------------
    // Cuentas, tarifas, capacidad y abonos
    // ------------------------------------------------------------------

    public void crearCuenta(String nombre, String usuario, String contrasena, Rol rol) {
        cuentasDao.crear(Validadores.requerido(nombre, "Nombre del parqueador"),
                Validadores.requerido(usuario, "Nombre de usuario"),
                HashContrasenas.generarHash(Validadores.requerido(contrasena, "Contraseña").toCharArray()), rol);
    }

    public void eliminarCuenta(Cuenta cuenta) {
        cuentasDao.eliminar(cuenta.id());
    }

    public Cuenta cambiarContrasena(Cuenta cuenta, String actual, String siguiente) {
        if (!HashContrasenas.verificar(actual.toCharArray(), cuenta.hashContrasena())) {
            throw new ExcepcionParqueo("La contraseña actual es incorrecta.");
        }
        if (siguiente == null || siguiente.trim().length() < 4) {
            throw new ExcepcionParqueo("La nueva contraseña debe tener al menos cuatro caracteres.");
        }
        String hash = HashContrasenas.generarHash(siguiente.toCharArray());
        cuentasDao.cambiarContrasena(cuenta.id(), hash);
        return new Cuenta(cuenta.id(), cuenta.nombreParqueador(), cuenta.usuario(), hash, cuenta.rol());
    }

    public void actualizarTarifas(double auto, double moto, double nocturna) {
        if (auto < 0 || moto < 0 || nocturna < 0) throw new ExcepcionParqueo("Las tarifas no pueden ser negativas.");
        Tarifas nuevasTarifas = new Tarifas(auto, moto, nocturna);
        tarifasDao.guardar(nuevasTarifas);
        EscritorReportes.tarifas(auto, moto, nocturna);
    }

    /** La capacidad nueva no puede ser menor que los vehículos que ya están dentro. */
    public void actualizarCapacidad(int autos, int motos) {
        if (autos < 0 || motos < 0) throw new ExcepcionParqueo("La capacidad no puede ser negativa.");
        int autosDentro = ocupacionAutosActual();
        int motosDentro = ocupacionMotosActual();
        if (autos < autosDentro) {
            throw new ExcepcionParqueo("La capacidad de autos y triciclos no puede ser menor que los "
                    + autosDentro + " vehículos que están dentro ahora.");
        }
        if (motos < motosDentro) {
            throw new ExcepcionParqueo("La capacidad de motos no puede ser menor que las "
                    + motosDentro + " motos que están dentro ahora.");
        }
        Capacidad nuevaCapacidad = new Capacidad(autos, motos);
        capacidadesDao.guardar(nuevaCapacidad);
        capacidad = nuevaCapacidad;
    }

    public void crearAbono(String chapa, int mes, int anio, double importe) {
        abonosDao.crear(Validadores.chapa(chapa), mes, anio, importe);
    }

    public void eliminarAbono(long id) {
        abonosDao.eliminar(id);
    }
}
