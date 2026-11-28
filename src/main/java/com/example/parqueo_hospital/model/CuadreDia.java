package com.example.parqueo_hospital.model;

import java.nio.file.Path;

/**
 * Resultado de cuadrar el día. El total solo suma turnos ya cerrados;
 * {@codigo turnosAbiertos} indica cuántos turnos del día seguían abiertos.
 */
public record CuadreDia(Path archivo, int turnos, int turnosAbiertos, int servicios, double total) {
}
