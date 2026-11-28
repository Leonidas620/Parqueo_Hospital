package com.example.parqueo_hospital.util;

import com.example.parqueo_hospital.model.ExcepcionParqueo;
import com.example.parqueo_hospital.model.RegistroServicioParqueo;
import com.example.parqueo_hospital.model.Turno;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class EscritorReportes {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private EscritorReportes() { }

    public static Path servicio(RegistroServicioParqueo servicio) {
        Path carpeta = Path.of("reportes", "servicios");
        String texto = "Servicios de Parking del Hospital Provincial\n\n"
                + "No Servicio: " + servicio.id() + "\n"
                + "Chapa: " + servicio.vehiculo().chapa() + "\n"
                + "Fecha Entrada: " + servicio.entradaEn().format(FECHA) + "\n"
                + "Hora Entrada: " + servicio.entradaEn().format(HORA) + "\n"
                + "Fecha Salida: " + servicio.salidaEn().format(FECHA) + "\n"
                + "Hora Salida: " + servicio.salidaEn().format(HORA) + "\n\n"
                + String.format(Locale.US, "Tarifa: $%.2f\n", servicio.tarifaHora())
                + String.format(Locale.US, "Importe: $%.2f\n", servicio.importe())
                + "Usted fue atendido por: " + servicio.nombreParqueador() + "\n\n"
                + "Gracias por contar con nuestros servicios\n";
        return escribir(carpeta.resolve(servicio.id() + ".txt"), texto);
    }

    /** Cuadre del día: solo los turnos cerrados suman al total; los abiertos se listan como "En curso". */
    public static Path diario(LocalDate fecha, List<Turno> turnos, double total, int cantidadServicios) {
        StringBuilder texto = new StringBuilder("Cuadre del Dia ").append(fecha.format(FECHA)).append("\n\n")
                .append("Cantidad de turnos trabajados: ").append(turnos.size()).append("\n")
                .append("Parqueadores que trabajaron ese dia:\n");
        for (Turno turno : turnos) {
            texto.append(turno.nombreParqueador()).append(" desde ")
                    .append(turno.iniciadoEn().format(HORA)).append(" hasta ")
                    .append(turno.finalizadoEn() == null ? "En curso (no incluido en el total)" : turno.finalizadoEn().format(HORA))
                    .append('\n');
        }
        texto.append("\nServicios cobrados: ").append(cantidadServicios).append("\n")
                .append(String.format(Locale.US, "Importe Total del Dia: $%.2f\n", total));
        return escribir(Path.of("reportes", "cuadres_dias",
                "Cuadre del Dia " + fecha.format(FECHA).replace('/', '-') + ".txt"), texto.toString());
    }

    public static Path tarifas(double auto, double moto, double nocturna) {
        String texto = String.format(Locale.US,
                "Tarifa autos por hora: $%.2f\nTarifa motos por hora: $%.2f\nTarifa nocturna por hora: $%.2f\n",
                auto, moto, nocturna);
        return escribir(Path.of("tarifas", "tarifas.txt"), texto);
    }

    private static Path escribir(Path archivo, String texto) {
        try {
            Files.createDirectories(archivo.getParent());
            return Files.writeString(archivo, texto, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExcepcionParqueo("No se pudo guardar el archivo " + archivo + ".", e);
        }
    }
}
