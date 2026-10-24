package com.example.acceso.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MetodoPagoUtilTest {

    @Test
    void aceptaYNormalizaMetodosPermitidos() {
        assertEquals("EFECTIVO", MetodoPagoUtil.validar(" efectivo "));
        assertEquals("TRANSFERENCIA", MetodoPagoUtil.validar("TRANSFERENCIA"));
        assertEquals("TARJETA", MetodoPagoUtil.validar("tarjeta"));
        assertEquals("YAPE", MetodoPagoUtil.validar("YAPE"));
        assertEquals("PLIN", MetodoPagoUtil.validar("plin"));
    }

    @Test
    void rechazaMetodosVaciosONoPermitidos() {
        assertThrows(IllegalArgumentException.class, () -> MetodoPagoUtil.validar(null));
        assertThrows(IllegalArgumentException.class, () -> MetodoPagoUtil.validar(""));
        assertThrows(IllegalArgumentException.class, () -> MetodoPagoUtil.validar("CHEQUE"));
    }
}
