package com.example.parqueo_hospital.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Set;

public final class CalculadoraParqueo {
    private static final LocalTime NIGHT_START = LocalTime.of(20, 0);
    private static final LocalTime NIGHT_END = LocalTime.of(7, 0);

    private CalculadoraParqueo() { }

    public static double calcular(LocalDateTime inicio, LocalDateTime fin, Tarifas tarifas,
                                   TipoVehiculo tipo, Set<YearMonth> mesesCubiertos) {
        return cobro(inicio, fin, tarifas, tipo, mesesCubiertos).importe();
    }

    /**
     * horas_completas_diurnas * tarifa_vehiculo + horas_completas_nocturnas * tarifa_nocturna.
     * Los meses cubiertos por un abono no se cobran; si la estancia continúa en un mes sin abono,
     * ese mes se cobra desde las 00:00 de su primer día.
     */
    public static Cobro cobro(LocalDateTime inicio, LocalDateTime fin, Tarifas tarifas,
                                TipoVehiculo tipo, Set<YearMonth> mesesCubiertos) {
        if (fin.isBefore(inicio)) throw new IllegalArgumentException("La salida no puede ser anterior a la entrada.");
        long segundosDiurnos = 0;
        long segundosNocturnos = 0;
        LocalDateTime cursor = inicio;
        while (cursor.isBefore(fin)) {
            LocalDateTime siguienteMes = YearMonth.from(cursor).plusMonths(1).atDay(1).atStartOfDay();
            LocalDateTime finSegmento = fin.isBefore(siguienteMes) ? fin : siguienteMes;
            if (!mesesCubiertos.contains(YearMonth.from(cursor))) {
                LocalDateTime punto = cursor;
                while (punto.isBefore(finSegmento)) {
                    LocalDateTime siguienteCorte = siguienteCorte(punto, finSegmento);
                    long segundos = Duration.between(punto, siguienteCorte).getSeconds();
                    if (esNocturno(punto.toLocalTime())) segundosNocturnos += segundos;
                    else segundosDiurnos += segundos;
                    punto = siguienteCorte;
                }
            }
            cursor = finSegmento;
        }
        long horasDiurnas = (segundosDiurnos + 3599) / 3600;
        long horasNocturnas = (segundosNocturnos + 3599) / 3600;
        return new Cobro(horasDiurnas, horasNocturnas,
                horasDiurnas * tarifas.porHoraPara(tipo) + horasNocturnas * tarifas.tarifaNocturnaHora());
    }

    private static LocalDateTime siguienteCorte(LocalDateTime valor, LocalDateTime limit) {
        LocalDateTime midnight = valor.toLocalDate().plusDays(1).atStartOfDay();
        LocalDateTime boundary = valor.toLocalTime().isBefore(NIGHT_END)
                ? valor.toLocalDate().atTime(NIGHT_END)
                : valor.toLocalTime().isBefore(NIGHT_START)
                    ? valor.toLocalDate().atTime(NIGHT_START) : midnight;
        if (!boundary.isAfter(valor)) boundary = valor.toLocalDate().atTime(NIGHT_START);
        return boundary.isBefore(limit) ? boundary : limit;
    }

    private static boolean esNocturno(LocalTime hora) {
        return !hora.isBefore(NIGHT_START) || hora.isBefore(NIGHT_END);
    }
}
