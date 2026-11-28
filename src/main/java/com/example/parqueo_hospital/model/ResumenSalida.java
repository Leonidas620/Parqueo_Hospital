package com.example.parqueo_hospital.model;

import java.nio.file.Path;

/** Resultado de registrar una salida. {@codigo recibo} es null si no se pudo guardar el recibo. */
public record ResumenSalida(RegistroServicioParqueo servicio, Cobro cobro, Path recibo) {
}
