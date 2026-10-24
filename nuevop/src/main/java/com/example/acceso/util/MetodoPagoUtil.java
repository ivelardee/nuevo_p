package com.example.acceso.util;

import java.util.Set;

public final class MetodoPagoUtil {

    private static final Set<String> METODOS_PERMITIDOS =
            Set.of("EFECTIVO", "TRANSFERENCIA", "TARJETA", "YAPE", "PLIN");

    private MetodoPagoUtil() {
    }

    public static String validar(String metodoPago) {
        String metodoNormalizado = metodoPago == null ? "" : metodoPago.trim().toUpperCase();
        if (!METODOS_PERMITIDOS.contains(metodoNormalizado)) {
            throw new IllegalArgumentException(
                    "Metodo de pago invalido. Use EFECTIVO, TRANSFERENCIA, TARJETA, YAPE o PLIN");
        }
        return metodoNormalizado;
    }
}
