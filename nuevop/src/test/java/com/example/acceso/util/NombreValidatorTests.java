package com.example.acceso.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NombreValidatorTests {

    @Test
    void aceptaLetrasUnicodeNumerosYNormalizaEspacios() {
        assertEquals("José Núñez 2", NombreValidator.validarNombre("  José   Núñez 2  ", "nombre"));
    }

    @Test
    void rechazaCaracteresEspecialesEnNombres() {
        assertThrows(IllegalArgumentException.class,
                () -> NombreValidator.validarNombre("Arroz-Extra", "nombre del producto"));
    }

    @Test
    void rechazaEspaciosYSimbolosEnUsuario() {
        assertThrows(IllegalArgumentException.class, () -> NombreValidator.validarUsuario("admin principal"));
        assertThrows(IllegalArgumentException.class, () -> NombreValidator.validarUsuario("admin_1"));
    }

    @Test
    void respetaLongitudMaxima() {
        assertThrows(IllegalArgumentException.class,
                () -> NombreValidator.validarNombre("Categoria Muy Larga", "nombre de la categoria", 10));
    }
}
