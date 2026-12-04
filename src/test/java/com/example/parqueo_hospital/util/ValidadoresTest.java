package com.example.parqueo_hospital.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadoresTest {
    @Test
    void elPropietarioSoloAdmiteLetrasYEspacios() {
        assertEquals("José Pérez", Validadores.propietario("  José   Pérez "));
        assertEquals("Ana", Validadores.propietario("Ana"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.propietario("José Pérez 2"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.propietario("Ana-10"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.propietario(""));
    }

    @Test
    void elTelefonoSoloAdmiteDigitos() {
        assertEquals("55550001", Validadores.telefono("55550001"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.telefono("5555-0001"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.telefono("+55550001"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.telefono("5555 0001"));
        assertThrows(IllegalArgumentException.class, () -> Validadores.telefono("abc12345"));
    }
}
