package com.example.acceso.util;

import java.text.Normalizer;
import java.util.Locale;

public final class IdentidadUbicacion {
    private IdentidadUbicacion() {}

    public static String nombre(String valor) {
        if (valor == null) return "";
        String normalizado = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", " ").trim();
        return normalizado.replaceAll("^STAND 0+([0-9]+)$", "STAND $1");
    }

    public static boolean mismoNombre(String primero, String segundo) {
        String clave = nombre(primero);
        return !clave.isEmpty() && clave.equals(nombre(segundo));
    }
}
