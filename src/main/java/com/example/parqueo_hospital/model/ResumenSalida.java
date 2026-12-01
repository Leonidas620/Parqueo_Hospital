package com.example.parqueo_hospital.model;

import java.nio.file.Path;

public record ResumenSalida(RegistroServicioParqueo servicio, Cobro cobro, Path recibo) {
}
